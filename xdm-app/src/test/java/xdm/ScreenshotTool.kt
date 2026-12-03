package xdm

import xdm.app.*
import xdm.app.ui.screens.AppWindow
import xdm.app.ui.screens.NewDownloadWindow
import xdm.app.ui.screens.SettingsWindow
import xdm.app.utils.logoImage
import xdm.core.downloaders.DownloadType
import xdm.core.downloaders.TaskInfoDB
import xdm.core.util.Logger
import java.awt.Component
import java.awt.Window
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import javax.swing.JComponent
import javax.swing.JFrame
import javax.swing.JLabel
import javax.swing.JTextField
import javax.swing.SwingUtilities

/**
 * Renders the main window, the new-download dialog and the settings window to PNG files for the
 * README, without ever showing a window: the windows get native peers (pack) but are never made
 * visible, and they are painted into images.
 *
 * Run with a throwaway home so no real settings or downloads are touched:
 *   java -Duser.home=<temp dir> -cp <test-classes;classes;deps> xdm.ScreenshotTool <out dir> [ar|en] [dark|light]
 */
object ScreenshotTool {
    @JvmStatic
    fun main(args: Array<String>) {
        val out = File(args.getOrElse(0) { "shots" }).apply { mkdirs() }
        val lang = args.getOrElse(1) { "ar" }
        val theme = args.getOrElse(2) { "dark" }
        val suffix = if (theme == "light") "${lang}_light" else lang

        val configDir = File(System.getProperty("user.home"), CONFIG_DIR).apply { mkdirs() }.absolutePath
        val tempDir = File(configDir, "tmp").apply { mkdirs() }.absolutePath
        Logger.init(File(configDir))
        val appDB = AppDB(configDir)
        val taskDB = TaskInfoDB(configDir)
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
            this.configDir = configDir
            this.tempDir = tempDir
            defaultDownloadFolder = "C:\\Users\\User\\Downloads"
        }
        AppContext.config.load()
        AppContext.config.lang = lang
        AppContext.config.theme = theme
        AppContext.config.defaultDownloadFolder = "C:\\Users\\User\\Downloads"
        AppMain.setupTheme(theme, lang)
        UiLocale.applyDirection(lang)
        I8N.loadTexts(lang)
        addFakeDownloads(appDB)

        SwingUtilities.invokeAndWait {
            val main = AppWindow(logoImage(256))
            main.defaultCloseOperation = JFrame.DISPOSE_ON_CLOSE
            prepare(main, 1280, 800)
        }
        Thread.sleep(1500)
        SwingUtilities.invokeAndWait {
            val main = Window.getWindows().first { it is AppWindow }
            UiLocale.mirror(main)
            relayout(main)
            save(main, File(out, "main_$suffix.png"))

            if (theme == "dark") {
                val nd = NewDownloadWindow()
                set<JTextField>(nd, "txtUrl").text =
                    "https://cdimage.ubuntu.com/releases/24.04/release/ubuntu-24.04.1-desktop-amd64.iso"
                set<javax.swing.JButton>(nd, "btnIgnore").isVisible = false
                set<JLabel>(nd, "lblFileInfo").text = UiLocale.ltr("5.8 GB")
                xdm.app.utils.populateSaveInFolders(set(nd, "modelSaveIn"), set(nd, "cmbSaveIn"))
                nd.pack()
                prepare(nd, maxOf(nd.width, 760), maxOf(nd.height, 280))
                UiLocale.mirror(nd)
                relayout(nd)
                save(nd, File(out, "add_$suffix.png"))

                val settings = SettingsWindow(main)
                settings.loadConfig()
                prepare(settings, 960, 640)
                UiLocale.mirror(settings)
                relayout(settings)
            }
        }
        if (theme == "dark") {
            Thread.sleep(1500) // let the page fade-in finish
            SwingUtilities.invokeAndWait {
                val settings = Window.getWindows().first { it is SettingsWindow }
                relayout(settings)
                save(settings, File(out, "settings_$suffix.png"))
            }
        }
        Logger.info("screenshots written to $out")
        Runtime.getRuntime().halt(0)
    }

    private fun addFakeDownloads(db: AppDB) {
        val now = System.currentTimeMillis()
        val gb = 1024L * 1024 * 1024
        val mb = 1024L * 1024
        data class F(val name: String, val size: Long, val pct: Int, val st: RecordStatus, val speed: Float, val ago: Long, val type: DownloadType = DownloadType.Http)
        listOf(
            F("ubuntu-24.04.1-desktop-amd64.iso", 5_900 * mb, 62, RecordStatus.DOWNLOADING, 8.4f * mb, 0),
            F("محاضرة الرياضيات - الدرس الثالث.mp4", 742 * mb, 35, RecordStatus.DOWNLOADING, 2.1f * mb, 1, DownloadType.YtDlp),
            F("Blender-4.2-windows-x64.msi", 380 * mb, 100, RecordStatus.FINISHED, 0f, 3),
            F("تقرير المبيعات 2026.pdf", 4 * mb, 100, RecordStatus.FINISHED, 0f, 30),
            F("LibreOffice_24.8_Win_x86-64.msi", 352 * mb, 18, RecordStatus.PAUSED, 0f, 90),
            F("ألبوم الصور العائلية.zip", 1 * gb + 210 * mb, 100, RecordStatus.FINISHED, 0f, 200),
            F("vlc-3.0.21-win64.exe", 44 * mb, 100, RecordStatus.FINISHED, 0f, 400),
            F("android-studio-2024.2.1-windows.exe", 1 * gb + 120 * mb, 47, RecordStatus.PAUSED, 0f, 600),
        ).forEachIndexed { i, f ->
            val downloaded = f.size * f.pct / 100
            val eta = if (f.speed > 0) ((f.size - downloaded) / f.speed).toLong() else 0L
            db.addActive(DbRecord(1000L + i, f.size, downloaded, f.pct, now - f.ago * 60_000, f.name, eta, f.speed, false, f.st, f.type))
        }
    }

    private fun prepare(w: Window, width: Int, height: Int) {
        w.setLocation(-32000, -32000)
        w.addNotify() // native peer without showing the window
        val ins = w.insets // the image is the content (root pane), so add the native frame around it
        w.setSize(width + ins.left + ins.right, height + ins.top + ins.bottom)
        w.setLocation(-32000, -32000)
        relayout(w)
    }

    private fun relayout(c: Component) {
        c.invalidate(); c.validate()
        fun deep(x: Component) {
            x.doLayout(); if (x is java.awt.Container) x.components.forEach { deep(it) }
        }
        deep(c)
    }

    private fun save(w: Window, f: File) {
        val root = (w as javax.swing.RootPaneContainer).rootPane as JComponent
        val img = BufferedImage(root.width, root.height, BufferedImage.TYPE_INT_RGB)
        val g = img.createGraphics()
        root.printAll(g)
        g.dispose()
        ImageIO.write(img, "png", f)
        println("wrote ${f.absolutePath} ${img.width}x${img.height}")
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T> set(o: Any, name: String): T =
        o.javaClass.getDeclaredField(name).let { it.isAccessible = true; it.get(o) as T }

}
