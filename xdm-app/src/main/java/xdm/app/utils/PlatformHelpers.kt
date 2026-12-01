package xdm.app.utils

import com.formdev.flatlaf.util.SystemFileChooser
import xdm.app.AppContext.app
import xdm.core.util.Logger
import java.awt.*
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.io.File
import java.net.URI

/**
 * The tray icon, kept so [showTrayNotification] can post balloons through it. Null until
 * [createTray] runs, and on platforms without a system tray.
 */
private var trayIconRef: TrayIcon? = null

fun createTray(image: Image) {
    if (!SystemTray.isSupported()) {
        Logger.info("SystemTray is not supported")
        return
    }
    val tray = SystemTray.getSystemTray()
    val trayIcon = TrayIcon(image)
    trayIcon.isImageAutoSize = true
    trayIcon.toolTip = xdm.app.APP_NAME
    // Right-click menu: without it a user who closed the window (which only hides it) had no way
    // to quit or start a download from the tray.
    trayIcon.popupMenu = java.awt.PopupMenu().apply {
        add(java.awt.MenuItem(xdm.app.I8N.text("TRAY_OPEN")).apply { addActionListener { app.showAppWindow() } })
        add(java.awt.MenuItem(xdm.app.I8N.text("TRAY_NEW")).apply { addActionListener { app.addDownload(null) } })
        addSeparator()
        add(java.awt.MenuItem(xdm.app.I8N.text("MENU_EXIT")).apply { addActionListener { xdm.app.AppContext.exitApp() } })
    }
    trayIcon.addMouseListener(object : MouseAdapter() {
        override fun mouseClicked(e: MouseEvent?) {
            if (e?.button != MouseEvent.BUTTON1) return
            Logger.info("Tray icon was clicked")
            app.showAppWindow()
        }
    })
    // Fires when a balloon posted by showTrayNotification is clicked (and, on Windows, on a
    // double-click of the icon itself) - both mean the same thing here, so there is nothing
    // to disambiguate.
    trayIcon.addActionListener {
        Logger.info("Tray notification was clicked")
        app.showAppWindow()
    }
    try {
        tray.add(trayIcon)
        trayIconRef = trayIcon
    } catch (ex: Exception) {
        Logger.error(ex.message, ex)
    }
}

/**
 * Posts a system notification through the tray icon. The balloon is drawn by the OS shell, so
 * it never takes focus from the window the user is working in - unlike a dialog. It is also the
 * shell's call whether to show it at all (Focus Assist, Do Not Disturb, notification settings),
 * so treat delivery as best-effort. No-op when there is no tray.
 */
fun showTrayNotification(caption: String, text: String) {
    val icon = trayIconRef ?: run {
        Logger.info("No tray icon, skipping notification")
        return
    }
    try {
        icon.displayMessage(caption, text, TrayIcon.MessageType.INFO)
    } catch (ex: Exception) {
        Logger.error(ex.message, ex)
    }
}

fun getClipBoardText(): String? {
    try {
        return Toolkit.getDefaultToolkit().systemClipboard
            .getData(DataFlavor.stringFlavor) as? String?
    } catch (e: Exception) {
        Logger.error(e)
    }
    return null
}

fun setClipBoardText(text: String) {
    xdm.app.ClipboardMonitor.ignore(text)
    try {
        return Toolkit.getDefaultToolkit().systemClipboard
            .setContents(StringSelection(text), null)
    } catch (e: Exception) {
        Logger.error(e)
    }
}

/** Shows a native file or folder picker and returns the chosen [File], or null if cancelled. */
fun chooseFile(parent: Component?, directoriesOnly: Boolean, currentDir: File? = null): File? {
    val fc = SystemFileChooser()
    fc.fileSelectionMode =
        if (directoriesOnly) SystemFileChooser.DIRECTORIES_ONLY else SystemFileChooser.FILES_ONLY
    currentDir?.let { fc.currentDirectory = it }
    return if (fc.showOpenDialog(parent) == SystemFileChooser.APPROVE_OPTION) fc.selectedFile else null
}

fun openFileExternal(file: String, folder: String?) = WinUtils.open(File(folder, file))

fun openFolderExternal(file: String?, folder: String) = WinUtils.openFolder(folder, file)

fun openWebPage(url: String): Boolean {
    try {
        if (Desktop.isDesktopSupported()) {
            Desktop.getDesktop().browse(URI(url))
            return true
        }
    } catch (e: Exception) {
        Logger.error(e)
    }
    return false
}

fun initShutdown() = WinUtils.initShutdown()
