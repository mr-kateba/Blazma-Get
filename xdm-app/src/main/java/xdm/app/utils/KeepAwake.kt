package xdm.app.utils

import xdm.core.util.Logger

/**
 * Keeps Windows from idle sleep while downloads run (the display may still turn off). A helper
 * `powershell.exe` calls `SetThreadExecutionState(ES_CONTINUOUS | ES_SYSTEM_REQUIRED)` and then
 * blocks on stdin; the state belongs to that process, so it clears the moment it ends, even if
 * the app crashes. [acquire] and [release] are idempotent and thread-safe.
 */
object KeepAwake {
    private val lock = Any()
    private var process: Process? = null

    /** Ensure the sleep inhibitor is active. Safe to call repeatedly. */
    fun acquire() {
        synchronized(lock) {
            if (process?.isAlive == true) return
            process = try {
                startInhibitor()
            } catch (e: Exception) {
                Logger.error("KeepAwake: failed to start sleep inhibitor", e)
                null
            }
            if (process != null) Logger.info("KeepAwake: sleep inhibitor acquired")
        }
    }

    /** Release the sleep inhibitor if held. Safe to call repeatedly. */
    fun release() {
        synchronized(lock) {
            process?.let {
                runCatching { it.destroy() }
                Logger.info("KeepAwake: sleep inhibitor released")
            }
            process = null
        }
    }

    private fun startInhibitor(): Process {
        val command = listOf(
            "powershell.exe", "-NoProfile", "-NonInteractive", "-Command", WINDOWS_KEEP_AWAKE_SCRIPT
        )
        return ProcessBuilder(command)
            .redirectOutput(ProcessBuilder.Redirect.DISCARD)
            .redirectError(ProcessBuilder.Redirect.DISCARD)
            .start()
    }

    // Single-line so it survives being passed as one argv element. Uses no PowerShell `$`
    // variables (which would need escaping) and decimal flag values to avoid hex-literal typing
    // surprises: ES_CONTINUOUS = 0x80000000 = 2147483648, ES_SYSTEM_REQUIRED = 0x1.
    private const val WINDOWS_KEEP_AWAKE_SCRIPT =
        "Add-Type -Name P -Namespace W -MemberDefinition '[DllImport(\"kernel32.dll\", SetLastError=true)] public static extern uint SetThreadExecutionState(uint f);'; " +
            "[W.P]::SetThreadExecutionState(([uint32]2147483648 -bor [uint32]1)) | Out-Null; " +
            "[Console]::In.ReadToEnd() | Out-Null"
}
