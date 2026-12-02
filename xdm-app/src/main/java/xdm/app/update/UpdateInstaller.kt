package xdm.app.update

import xdm.core.util.Logger
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Downloads a release installer, checks its SHA-256 against the digest GitHub publishes for the
 * asset, and runs it silently. The installer keeps the same Inno Setup AppId, so it replaces the
 * installed copy in place and keeps the user's data folder.
 */
object UpdateInstaller {
    /**
     * Inno Setup switches: no wizard, no message boxes, no reboot, close a copy still running;
     * /RELAUNCH=1 makes the setup start the app again when it is done.
     */
    val SILENT_ARGS = listOf("/VERYSILENT", "/SUPPRESSMSGBOXES", "/NORESTART", "/SP-", "/CLOSEAPPLICATIONS", "/RELAUNCH=1")

    /**
     * True when this copy was installed by the setup program (it can be updated in place). The
     * portable zip has no uninstaller next to the program, so it only gets the release page.
     */
    fun canInstallInPlace(): Boolean {
        val exe = System.getProperty("jpackage.app-path")?.takeIf { it.isNotBlank() } ?: return false
        val dir = File(exe).parentFile ?: return false
        return dir.listFiles()?.any { it.name.matches(Regex("unins\\d{3}\\.exe", RegexOption.IGNORE_CASE)) } == true
    }

    /** Lowercase hex SHA-256 of [file]. */
    fun sha256(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    /** True when [file] has exactly [expectedSize] bytes (when known) and the [expectedSha256]. */
    fun verify(file: File, expectedSha256: String, expectedSize: Long = 0): Boolean {
        if (!file.isFile) return false
        if (expectedSize > 0 && file.length() != expectedSize) return false
        return sha256(file).equals(expectedSha256, ignoreCase = true)
    }

    /**
     * Downloads [asset] into [dir] and returns the verified file. [progress] gets bytes so far and
     * the total; [cancelled] is polled between chunks. A file that fails the checksum is deleted
     * and an [IOException] is thrown, so nothing unverified is ever run.
     */
    fun download(
        asset: InstallerAsset,
        dir: File = File(System.getProperty("java.io.tmpdir"), "NakhlaGet-update"),
        progress: (Long, Long) -> Unit = { _, _ -> },
        cancelled: () -> Boolean = { false },
    ): File {
        dir.mkdirs()
        val target = File(dir, asset.name.replace(Regex("[^A-Za-z0-9._-]"), "_"))
        if (verify(target, asset.sha256, asset.size)) return target
        val part = File(dir, target.name + ".part")
        val conn = (URL(asset.url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Nakhla-Get-Updater")
        }
        try {
            if (conn.responseCode !in 200..299) throw IOException("HTTP ${conn.responseCode}")
            val total = conn.contentLengthLong.takeIf { it > 0 } ?: asset.size
            var done = 0L
            conn.inputStream.use { input ->
                part.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        if (cancelled()) throw IOException("cancelled")
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        done += n
                        progress(done, total)
                    }
                }
            }
        } catch (e: Exception) {
            part.delete()
            throw e
        } finally {
            conn.disconnect()
        }
        if (!verify(part, asset.sha256, asset.size)) {
            part.delete()
            throw IOException("checksum mismatch for ${asset.name}")
        }
        target.delete()
        if (!part.renameTo(target)) throw IOException("cannot rename ${part.name}")
        Logger.info("UPDATE", "Downloaded and verified ${target.absolutePath}")
        return target
    }

    /** Starts the verified installer silently, detached from this process. */
    fun runSilently(installer: File) {
        Logger.info("UPDATE", "Starting ${installer.name} ${SILENT_ARGS.joinToString(" ")}")
        ProcessBuilder(listOf(installer.absolutePath) + SILENT_ARGS)
            .directory(installer.parentFile)
            .redirectOutput(ProcessBuilder.Redirect.DISCARD)
            .redirectError(ProcessBuilder.Redirect.DISCARD)
            .start()
    }
}
