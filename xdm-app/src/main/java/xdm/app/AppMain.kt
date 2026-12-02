package xdm.app

import com.formdev.flatlaf.FlatLaf
import xdm.app.ui.Nakhla
import com.formdev.flatlaf.themes.FlatMacDarkLaf
import com.formdev.flatlaf.themes.FlatMacLightLaf
import org.conscrypt.Conscrypt
import xdm.core.downloaders.TaskInfoDB
import xdm.core.util.Logger
import java.awt.Insets
import java.io.File
import java.security.Security
import javax.swing.UIManager

object AppMain {
    init {
        System.setProperty("http.KeepAlive.remainingData", "0")
        System.setProperty("http.KeepAlive.queuedConnections", "0")
        System.setProperty("awt.useSystemAAFontSettings", "lcd")
        System.setProperty("swing.aatext", "true")
        System.setProperty("sun.java2d.d3d", "false")
        System.setProperty("sun.java2d.opengl", "false")
        System.setProperty("sun.java2d.xrender", "false")
        System.setProperty("sun.java2d.metal", "false")
        System.setProperty("sun.java2d.pmoffscreen", "false")
    }

    @JvmStatic
    fun main(args: Array<String>) {
        val homeDir = System.getProperty("user.home")
        val configDir = "$homeDir${File.separatorChar}$CONFIG_DIR"
        val tempDir = "$configDir${File.separatorChar}tmp"

        File(configDir).mkdirs()
        Logger.init(File(configDir))

        Logger.info("loading...")
        Logger.info(System.getProperty("java.version") + " " + System.getProperty("os.version"))

        installConscrypt()

        Logger.info("Creating dir: $tempDir")
        File(tempDir).mkdirs()

        val appDB = AppDB(configDir)
        val taskDB = TaskInfoDB(configDir)

        if (!args.contains("--no-gc")) {
            Logger.info("Registering periodic GC")
            Thread {
                while (true) {
                    Thread.sleep(15000)
                    System.gc()
                }
            }.apply {
                name = "periodic-gc"
                isDaemon = true // must never keep the JVM alive on its own
            }.start()
        }

        AppContext.apply {
            db = appDB
            app = AppInstance()
            config = AppConfig(configDir)
            queue = QueueManager()
            platform = PlatformInvoke()
            downloader = DownloadManager(appDB = appDB, taskInfoDB = taskDB, configDir = configDir)
            videoTracker = CapturedVideoTracker()
            taskInfoDB = taskDB
            scheduler = DownloadScheduler(appDB, configDir)
        }.init(args, configDir, tempDir)

        AppContext.scheduler.start()
    }

    /**
     * Makes Conscrypt the highest-priority security provider so all TLS (OkHttp in xdm-core included)
     * uses it instead of the JDK's SunJSSE. OkHttp picks its platform once, on first use, and only
     * selects Conscrypt when it is provider #1, so this must run before any HTTP client is created.
     * Falls back to the JDK provider if the native library is unavailable on this OS/arch.
     */
    private fun installConscrypt() {
        try {
            if (Conscrypt.isAvailable()) {
                Security.insertProviderAt(Conscrypt.newProvider(), 1)
                val v = Conscrypt.version()
                Logger.info("XDM", "Using Conscrypt ${v.major()}.${v.minor()}.${v.patch()} for TLS")
            } else {
                Logger.info("XDM", "Conscrypt unavailable on this platform, using JDK TLS")
            }
        } catch (e: Throwable) {
            Logger.info("XDM", "Failed to install Conscrypt, using JDK TLS: $e")
        }
    }

    /**
     * Installs the FlatLaf look-and-feel for the configured theme. Must be called
     * before any Swing UI is created (i.e. before [AppInstance.run]).
     */
    @JvmStatic
    fun setupTheme(theme: String, lang: String = "en") {
        val dark = theme.lowercase() != "light"
        // Nakhla design tokens (see ui/Nakhla.kt): ink and yellow, flat 2 px controls, 4 px panels,
        // rows separated by 1 px lines. Yellow is only a fill (default button, check boxes, progress)
        // and text on it is always ink.
        val shared = mapOf(
            "Component.arc" to "4",
            "Button.arc" to "4",
            "CheckBox.arc" to "4",
            "Button.borderWidth" to "1",
            "Component.focusWidth" to "0",
            "Component.innerFocusWidth" to "0",
            "TextComponent.arc" to "4",
            "ProgressBar.arc" to "4",
            "ScrollBar.thumbArc" to "4",
            "ScrollBar.thumbInsets" to "2,2,2,2",
            "ScrollBar.width" to "10",
            "PopupMenu.borderCornerRadius" to "4",
            "Popup.borderCornerRadius" to "4",
            "@accentColor" to "#F5C518",
            "Button.default.foreground" to "#0B0B0C",
            "Button.default.background" to "#F5C518",
            "Button.default.hoverBackground" to "#FFD43B",
            "Button.default.pressedBackground" to "#FFD43B",
            "Button.default.borderColor" to "#F5C518",
            "Button.default.hoverBorderColor" to "#FFD43B",
            "CheckBox.icon.checkmarkColor" to "#0B0B0C",
            "CheckBox.icon.selectedBackground" to "#F5C518",
            "CheckBox.icon.selectedBorderColor" to "#F5C518",
            "RadioButton.icon.centerDiameter" to "6",
            "ProgressBar.foreground" to "#F5C518",
            "ProgressBar.selectionForeground" to "#0B0B0C",
            // Plain arrow buttons like the spinners, instead of the macOS accent block.
            "ComboBox.background" to "@componentBackground",
            "ComboBox.buttonBackground" to "@buttonBackground",
            "ComboBox.buttonArrowColor" to "@foreground",
        )
        FlatLaf.setGlobalExtraDefaults(
            shared + if (dark) mapOf(
                "@background" to "#0B0B0C",
                "@foreground" to "#F3F3F0",
                "@componentBackground" to "#141416",
                "@buttonBackground" to "#1C1C1F",
                "@disabledForeground" to "#6E6E69",
                "@selectionBackground" to "#232327",
                "@selectionForeground" to "#F3F3F0",
                "@selectionInactiveBackground" to "#1C1C1F",
                "@selectionInactiveForeground" to "#F3F3F0",
                "Component.borderColor" to "#2B2B2F",
                "Component.focusedBorderColor" to "#6E6E69",
                "Button.borderColor" to "#3A3A40",
                "Button.hoverBorderColor" to "#3A3A40",
                "Button.hoverBackground" to "#232327",
                "Button.pressedBackground" to "#2B2B2F",
                "Separator.foreground" to "#2B2B2F",
                "Table.background" to "#0B0B0C",
                "Table.gridColor" to "#2B2B2F",
                "List.background" to "#0B0B0C",
                "ScrollPane.background" to "#0B0B0C",
                "PopupMenu.background" to "#1C1C1F",
                "ToolTip.background" to "#1C1C1F",
            ) else mapOf(
                "@background" to "#F3F3F0",
                "@foreground" to "#0B0B0C",
                "@componentBackground" to "#FFFFFF",
                "@buttonBackground" to "#FFFFFF",
                "@disabledForeground" to "#8A8A84",
                "@selectionBackground" to "#EAEAE5",
                "@selectionForeground" to "#0B0B0C",
                "@selectionInactiveBackground" to "#EAEAE5",
                "@selectionInactiveForeground" to "#0B0B0C",
                "Component.borderColor" to "#DEDED8",
                "Component.focusedBorderColor" to "#55554F",
                "Button.borderColor" to "#C9C9C2",
                "Button.hoverBorderColor" to "#C9C9C2",
                "Button.hoverBackground" to "#EAEAE5",
                "Separator.foreground" to "#DEDED8",
                "Table.background" to "#F3F3F0",
                "Table.gridColor" to "#DEDED8",
                "List.background" to "#F3F3F0",
            )
        )
        Nakhla.registerFonts()
        UiLocale.registerFont(lang)?.let { FlatLaf.setPreferredFontFamily(it) }
        if (dark) FlatMacDarkLaf.setup() else FlatMacLightLaf.setup()
        UIManager.put("TableHeader.cellMargins", Insets(0, 10, 0, 0))
        UIManager.put("SplitPaneDivider.gripDotCount", 0)
        UIManager.put("SplitPane.dividerSize", 10)
    }
}
