package xdm.app.ui.components

import xdm.app.AppContext
import xdm.app.I8N
import xdm.app.ui.Nakhla
import xdm.app.update.UpdateInfo
import xdm.app.update.UpdateInstaller
import xdm.core.util.Logger
import java.awt.Color
import java.awt.Cursor
import java.awt.Desktop
import java.awt.Font
import java.awt.GridBagConstraints
import java.awt.GridBagLayout
import java.awt.Insets
import java.net.URI
import javax.swing.JButton
import javax.swing.JLabel
import javax.swing.JPanel
import javax.swing.SwingConstants
import javax.swing.SwingUtilities
import javax.swing.UIManager
import javax.swing.border.CompoundBorder
import javax.swing.border.EmptyBorder
import javax.swing.border.MatteBorder

/**
 * A slim banner shown at the bottom of the main window when a newer release is available.
 * Hidden by default; [showUpdate] makes it visible. When the release has an installer with a
 * SHA-256 and this copy was installed by the setup program, the button asks for confirmation,
 * downloads the installer, verifies it and runs it silently (it replaces this copy in place and
 * starts it again). Otherwise the button opens the release page. Must be mutated on the EDT.
 */
class UpdatePanel : JPanel() {

    private val messageLabel = JLabel()
    private val updateButton = JButton(I8N.text("UPDATE_BTN"))
    private val dismissButton = JButton("✕")
    private var downloadUrl: String = ""
    private var info: UpdateInfo? = null
    @Volatile private var busy = false

    init {
        isVisible = false
        layout = GridBagLayout()

        val accent = Nakhla.accentText
        border = CompoundBorder(
            MatteBorder(1, 0, 0, 0, UIManager.getColor("Component.borderColor") ?: Color.GRAY),
            EmptyBorder(8, 12, 8, 12)
        )

        val infoIcon = JLabel("⬆").apply {
            font = font.deriveFont(Font.BOLD, 14f)
            foreground = accent
            verticalAlignment = SwingConstants.CENTER
        }

        messageLabel.apply {
            font = font.deriveFont(Font.PLAIN, 13f)
            horizontalAlignment = SwingConstants.LEADING
            verticalAlignment = SwingConstants.CENTER
        }

        updateButton.apply {
            name = "BTN_UPDATE_NOW"
            toolTipText = I8N.text("UPDATE_OPEN_PAGE")
            cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
            addActionListener { onUpdateClicked() }
        }

        dismissButton.apply {
            name = "BTN_UPDATE_DISMISS"
            toolTipText = I8N.text("UPDATE_DISMISS")
            isFocusPainted = false
            isBorderPainted = false
            isContentAreaFilled = false
            cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
            foreground = UIManager.getColor("Label.disabledForeground")
            addActionListener { if (!busy) isVisible = false }
        }

        // One centered row: icon + message pinned left, buttons pushed right.
        // GridBagLayout vertically centers each cell so the icon/text line up
        // with the (taller) buttons instead of riding at the top.
        val gc = GridBagConstraints().apply {
            gridy = 0
            anchor = GridBagConstraints.CENTER
        }

        gc.gridx = 0
        gc.insets = Insets(0, 0, 0, 8)
        add(infoIcon, gc)

        gc.gridx = 1
        gc.weightx = 1.0
        gc.fill = GridBagConstraints.HORIZONTAL
        gc.anchor = GridBagConstraints.LINE_START
        gc.insets = Insets(0, 0, 0, 8)
        add(messageLabel, gc)

        gc.gridx = 2
        gc.weightx = 0.0
        gc.fill = GridBagConstraints.NONE
        gc.anchor = GridBagConstraints.CENTER
        gc.insets = Insets(0, 0, 0, 8)
        add(updateButton, gc)

        gc.gridx = 3
        gc.insets = Insets(0, 0, 0, 0)
        add(dismissButton, gc)
    }

    /** Shows the banner for [update]. */
    fun showUpdate(update: UpdateInfo) {
        info = update
        downloadUrl = update.downloadUrl
        messageLabel.text = I8N.text("UPDATE_AVAILABLE").format(update.latestVersion)
        updateButton.toolTipText = I8N.text(if (canInstall(update)) "UPDATE_INSTALL_TIP" else "UPDATE_OPEN_PAGE")
        isVisible = true
        revalidate()
        repaint()
    }

    private fun canInstall(update: UpdateInfo) = update.installer != null && UpdateInstaller.canInstallInPlace()

    private fun onUpdateClicked() {
        val update = info ?: return openDownloadPage()
        if (busy) return
        val asset = update.installer
        if (asset == null || !UpdateInstaller.canInstallInPlace()) return openDownloadPage()
        val window = SwingUtilities.getWindowAncestor(this) as? javax.swing.JFrame
        if (!MessageBox.confirm(window, I8N.text("UPDATE_BTN"), I8N.text("UPDATE_CONFIRM").format(update.latestVersion))) return
        busy = true
        updateButton.isEnabled = false
        Thread {
            try {
                val file = UpdateInstaller.download(asset, progress = { done, total ->
                    val pct = if (total > 0) (done * 100 / total).toInt() else 0
                    SwingUtilities.invokeLater { messageLabel.text = I8N.text("UPDATE_DOWNLOADING").format(pct) }
                })
                SwingUtilities.invokeLater { messageLabel.text = I8N.text("UPDATE_INSTALLING") }
                UpdateInstaller.runSilently(file)
                AppContext.exitApp()
            } catch (e: Exception) {
                Logger.error("UPDATE", "Update failed", e)
                SwingUtilities.invokeLater {
                    busy = false
                    info = update.copy(installer = null)
                    messageLabel.text = I8N.text("UPDATE_FAILED")
                    updateButton.toolTipText = I8N.text("UPDATE_OPEN_PAGE")
                    updateButton.isEnabled = true
                }
            }
        }.apply { name = "update-download"; isDaemon = true }.start()
    }

    private fun openDownloadPage() {
        if (downloadUrl.isBlank()) return
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI(downloadUrl))
            }
        } catch (e: Exception) {
            Logger.error("UPDATE", "Failed to open download page: $downloadUrl", e)
        }
    }
}
