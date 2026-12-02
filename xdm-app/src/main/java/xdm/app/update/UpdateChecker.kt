package xdm.app.update

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import xdm.core.util.Logger
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Bundled update configuration, read from `/app-version.json` on the classpath.
 *
 * - [currentVersion]  the version this build identifies itself as.
 * - [updateCheckUrl]  endpoint that returns the latest release info (GitHub
 *                     releases API by default).
 * - [downloadUrl]     release page, opened when the update cannot be installed in place.
 */
@Serializable
data class AppVersionConfig(
    val currentVersion: String,
    val updateCheckUrl: String,
    val downloadUrl: String
)

/** A file attached to a GitHub release; [digest] is "sha256:<hex>" (GitHub computes it). */
@Serializable
data class GithubAsset(
    val name: String = "",
    val browser_download_url: String = "",
    val size: Long = 0,
    val digest: String? = null
)

/** Subset of the GitHub "latest release" response we care about. */
@Serializable
internal data class GithubRelease(
    val tag_name: String = "",
    val name: String = "",
    val html_url: String = "",
    val assets: List<GithubAsset> = emptyList()
)

/** The installer of a release: where to get it, its size and its SHA-256 (lowercase hex). */
data class InstallerAsset(val name: String, val url: String, val size: Long, val sha256: String)

/**
 * Result handed to the UI when a newer release is found. [installer] is null when the release
 * has no installer with a digest, and then only the release page can be opened.
 */
data class UpdateInfo(val latestVersion: String, val downloadUrl: String, val installer: InstallerAsset? = null)

object UpdateChecker {

    private val json = Json { ignoreUnknownKeys = true }

    /** Loads the bundled [AppVersionConfig], or null if it is missing/invalid. */
    fun loadConfig(): AppVersionConfig? {
        return try {
            val stream: InputStream? = UpdateChecker::class.java.getResourceAsStream("/app-version.json")
            if (stream == null) {
                Logger.info("UPDATE", "app-version.json not found on classpath")
                return null
            }
            stream.use { json.decodeFromString<AppVersionConfig>(it.readBytes().decodeToString()) }
        } catch (e: Exception) {
            Logger.error("UPDATE", "Failed to read app-version.json", e)
            null
        }
    }

    /**
     * Checks for a newer release on a background thread. [callback] is invoked
     * with an [UpdateInfo] when a newer version exists, or with null otherwise
     * (no update / network failure / config missing). The callback runs on the
     * background thread; marshal to the EDT in the UI layer.
     */
    fun checkForUpdate(callback: (UpdateInfo?) -> Unit) {
        Thread {
            callback(runCatching { check() }.getOrElse {
                Logger.error("UPDATE", "Update check failed", it)
                null
            })
        }.apply {
            isDaemon = true
            name = "xdm-update-checker"
        }.start()
    }

    private fun check(): UpdateInfo? {
        val config = loadConfig() ?: return null
        val release = fetchLatestRelease(config.updateCheckUrl) ?: return null
        val latest = release.tag_name.ifBlank { release.name }.ifBlank { return null }
        return if (compareVersions(latest, config.currentVersion) > 0) {
            Logger.info("UPDATE", "Newer version available: $latest (current ${config.currentVersion})")
            UpdateInfo(
                latestVersion = latest.removePrefix("v").removePrefix("V"),
                downloadUrl = release.html_url.ifBlank { config.downloadUrl },
                installer = pickInstaller(release.assets)
            )
        } else {
            Logger.info("UPDATE", "Already up to date (current ${config.currentVersion}, latest $latest)")
            null
        }
    }

    /** The release body parsed, for tests and the checker. */
    internal fun parseRelease(body: String): GithubRelease = json.decodeFromString<GithubRelease>(body)

    /**
     * The Windows installer among [assets] (`NakhlaGet-Setup-<v>.exe`), or null when there is
     * none or GitHub gave no SHA-256 for it: an update is never run without a checksum.
     */
    fun pickInstaller(assets: List<GithubAsset>): InstallerAsset? {
        val asset = assets.firstOrNull { INSTALLER_NAME.matches(it.name) } ?: return null
        val sha = parseSha256(asset.digest) ?: return null
        if (!asset.browser_download_url.startsWith("https://")) return null
        return InstallerAsset(asset.name, asset.browser_download_url, asset.size, sha)
    }

    /** The hex part of a "sha256:<64 hex>" digest, lowercased, or null for anything else. */
    fun parseSha256(digest: String?): String? {
        val d = digest?.trim() ?: return null
        if (!d.startsWith("sha256:", ignoreCase = true)) return null
        val hex = d.substring(7).lowercase()
        return hex.takeIf { it.length == 64 && it.all { c -> c in '0'..'9' || c in 'a'..'f' } }
    }

    private val INSTALLER_NAME = Regex("""NakhlaGet-Setup-[0-9][0-9A-Za-z.\-]*\.exe""")

    private fun fetchLatestRelease(url: String): GithubRelease? {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 10_000
            instanceFollowRedirects = true
            // GitHub's API rejects requests without a User-Agent.
            setRequestProperty("User-Agent", "Nakhla-Get-Updater")
            setRequestProperty("Accept", "application/vnd.github+json")
        }
        try {
            if (conn.responseCode !in 200..299) {
                Logger.info("UPDATE", "Update check HTTP ${conn.responseCode}")
                return null
            }
            val body = conn.inputStream.use { it.readBytes().decodeToString() }
            return parseRelease(body)
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Compares two dotted version strings (an optional leading `v` is ignored).
     * Returns > 0 if [v1] is newer than [v2], < 0 if older, 0 if equal.
     */
    fun compareVersions(v1: String, v2: String): Int {
        val a = normalize(v1)
        val b = normalize(v2)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x.compareTo(y)
        }
        return 0
    }

    private fun normalize(v: String): List<Int> =
        v.trim().removePrefix("v").removePrefix("V")
            .split('.', '-', '_')
            .mapNotNull { part -> part.takeWhile { it.isDigit() }.toIntOrNull() }
}
