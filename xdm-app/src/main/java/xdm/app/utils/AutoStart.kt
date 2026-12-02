package xdm.app.utils

import xdm.core.util.Logger
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Start on login through a value under HKCU\Software\Microsoft\Windows\CurrentVersion\Run (no
 * elevation needed). Writing goes through a generated .reg file and `reg import`, which keeps the
 * quoting of a path with spaces exact; reading and removing use plain `reg query` / `reg delete`.
 *
 * Releases before 1.4.0 (named Blazma Get) used the value `BlazmaGet`; it is removed whenever the
 * current value is written or autostart is turned off, so the app never starts twice.
 */
object AutoStart {
    private const val WIN_RUN_KEY = "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Run"
    private const val WIN_RUN_KEY_FULL = "HKEY_CURRENT_USER\\Software\\Microsoft\\Windows\\CurrentVersion\\Run"
    const val WIN_VALUE_NAME = "NakhlaGet"
    const val LEGACY_VALUE_NAME = "BlazmaGet"

    fun isEnabled(): Boolean = runCatching {
        valueExists(WIN_VALUE_NAME) || valueExists(LEGACY_VALUE_NAME)
    }.getOrDefault(false)

    /** Enable or disable autostart. Safe to call repeatedly. Returns true on success. */
    fun setEnabled(enabled: Boolean): Boolean = runCatching {
        if (enabled) enable() else disable()
        true
    }.getOrElse {
        Logger.error("AutoStart: failed to set autostart=$enabled", it)
        false
    }

    /**
     * Rewrites the Run value with the current executable when autostart is on. Called at every
     * start: an update from Nakhla Get renames the program file, so the old value would point at
     * a file that is gone.
     */
    fun refresh() {
        if (isEnabled()) setEnabled(true)
    }

    private fun enable() {
        val cmd = launchCommand() ?: run {
            Logger.error("AutoStart: could not resolve the app executable; autostart not enabled")
            return
        }
        writeRunValue(cmd)
        deleteValue(LEGACY_VALUE_NAME)
        Logger.info("AutoStart: enabled -> ${cmd.joinToString(" ")}")
    }

    private fun disable() {
        deleteValue(WIN_VALUE_NAME)
        deleteValue(LEGACY_VALUE_NAME)
        Logger.info("AutoStart: disabled")
    }

    /**
     * The command that starts the app: the jpackage launcher when installed, `java -jar <jar>`
     * when run from a plain JVM during development.
     */
    private fun launchCommand(): List<String>? {
        System.getProperty("jpackage.app-path")?.takeIf { it.isNotBlank() }?.let { return listOf(it) }
        val processCmd = ProcessHandle.current().info().command().orElse(null) ?: return null
        if (!File(processCmd).name.lowercase().startsWith("java")) return listOf(processCmd)
        val jar = runCatching {
            File(AutoStart::class.java.protectionDomain.codeSource.location.toURI())
        }.getOrNull()
        return if (jar != null && jar.isFile) listOf(processCmd, "-jar", jar.absolutePath) else null
    }

    /** Joins a launch command into one Windows command line, quoting tokens with spaces. */
    internal fun commandLine(cmd: List<String>): String =
        cmd.joinToString(" ") { if (it.contains(' ')) "\"$it\"" else it }

    /** The .reg file that sets the Run value to [cmd] (UTF-16LE with BOM when written). */
    internal fun regFileContent(cmd: List<String>): String =
        "Windows Registry Editor Version 5.00\r\n\r\n" +
            "[$WIN_RUN_KEY_FULL]\r\n" +
            "\"$WIN_VALUE_NAME\"=\"${regEscape(commandLine(cmd))}\"\r\n"

    private fun writeRunValue(cmd: List<String>) {
        val tmp = File.createTempFile("nakhla-autostart", ".reg")
        try {
            tmp.outputStream().use { out ->
                out.write(byteArrayOf(0xFF.toByte(), 0xFE.toByte()))
                out.write(regFileContent(cmd).toByteArray(Charsets.UTF_16LE))
            }
            runReg("import", tmp.absolutePath)
        } finally {
            tmp.delete()
        }
    }

    private fun deleteValue(name: String) {
        if (valueExists(name)) runReg("delete", WIN_RUN_KEY, "/v", name, "/f")
    }

    private fun valueExists(name: String): Boolean = runReg("query", WIN_RUN_KEY, "/v", name) == 0

    /** Runs `reg <args>` quietly and returns its exit code (or -1 on failure). */
    private fun runReg(vararg args: String): Int = runCatching {
        val proc = ProcessBuilder(listOf("reg") + args)
            .redirectOutput(ProcessBuilder.Redirect.DISCARD)
            .redirectError(ProcessBuilder.Redirect.DISCARD)
            .start()
        if (proc.waitFor(20, TimeUnit.SECONDS)) proc.exitValue() else { proc.destroy(); -1 }
    }.getOrDefault(-1)

    /** Escapes a REG_SZ value for a .reg file: backslashes and quotes are backslash-escaped. */
    private fun regEscape(s: String) = s.replace("\\", "\\\\").replace("\"", "\\\"")
}
