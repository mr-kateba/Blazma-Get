package xdm.app.ui.components

import xdm.app.AppContext
import xdm.app.AppContext.downloader
import xdm.app.DbRecord
import xdm.app.I8N.text
import xdm.app.MessageBoxResult
import xdm.app.RecordStatus
import xdm.app.ui.screens.AppWindow
import xdm.app.ui.screens.BatchDownloadDialog
import xdm.app.utils.getClipBoardText
import xdm.app.utils.validateURL
import xdm.app.utils.getFileFolder
import xdm.app.utils.openFileExternal
import xdm.app.utils.openFolderExternal
import xdm.app.utils.setClipBoardText
import xdm.core.downloaders.DownloadType
import xdm.core.util.Logger
import java.awt.Window
import java.io.FileInputStream
import java.io.FileNotFoundException
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.charset.Charset
import java.util.*
import javax.swing.JComboBox
import javax.swing.JOptionPane

object AppMenuHandler {

    data class SelectionResult(val approve: Boolean, val deleteFromDisk: Boolean)

    fun openFile(ent: DbRecord?, window: Window?) {
        if (ent == null) return
        if (ent.status == RecordStatus.FINISHED) {
            Logger.info("Opening file for id: " + ent.id)
            val (fileName: String?, folder: String?) = getFileFolder(ent) ?: return
            if (fileName != null && folder != null) {
                try {
                    openFileExternal(fileName, folder);
                } catch (e: FileNotFoundException) {
                    Logger.info(e);
                    MessageBox.show(
                        window,
                        text("ERR_MSG_FILE_NOT_FOUND"),
                        text("ERR_MSG_FILE_NOT_FOUND_MSG")
                    );
                } catch (e: Exception) {
                    Logger.error(e);
                }
            }
        }
    }

    fun openFolder(ent: DbRecord?, window: Window?) {
        if (ent == null) return
        if (ent.status == RecordStatus.FINISHED) {
            Logger.error("Opening folder for id: " + ent.id)
            val (fileName: String?, folder: String?) = getFileFolder(ent) ?: return
            if (folder != null) {
                try {
                    Logger.info("Folder: $folder File: $fileName")
                    openFolderExternal(fileName, folder)
                } catch (e: FileNotFoundException) {
                    Logger.error(e)
                    MessageBox.show(
                        window,
                        text("ERR_MSG_FILE_NOT_FOUND"),
                        text("ERR_MSG_FILE_NOT_FOUND_MSG")
                    )
                } catch (e: Exception) {
                    Logger.error(e)
                }
            }
        }
    }

    fun restartDownload(ent: DbRecord?) {
    }

    fun resumeDownload(ent: DbRecord?) {
        if (ent == null) return
        downloader.resumeDownload(ent.id)
    }

    fun pauseDownload(ent: DbRecord?) {
        if (ent == null) return
        downloader.stopDownload(ent.id)
    }

    private fun showConfirmDeleteDialog(window: Window?): SelectionResult {
        val ret = MessageBox.confirmWithCheckBox(
            window,
            text("DEL_TITLE"),
            text("DEL_SEL_TEXT"),
            text("LBL_DELETE_FILE")
        )
        return SelectionResult(
            approve = ret != MessageBoxResult.CANCEL,
            deleteFromDisk = ret == MessageBoxResult.YES_WITH_SELECTION
        )
    }

    fun deleteDownload(ent: DbRecord?, window: Window?) {
        if (ent == null) return
        val (approve, deleteFromDisk) = showConfirmDeleteDialog(window)
        if (approve) {
            Logger.info("XDM", "Deleting ${ent.id}")
            downloader.deleteDownload(ent.id, deleteFromDisk)
        }
    }

    fun deleteSelectedDownloads(selectedItems: List<DbRecord>, window: Window?) {
        val (approve, deleteFromDisk) = showConfirmDeleteDialog(window)
        if (approve) {
            Logger.info("XDM", "Deleting multiple selected")
            for (selectedItem in selectedItems) {
                downloader.deleteDownload(selectedItem.id, deleteFromDisk)
            }
        }
    }

    fun stopQueue(name: String?) {
    }

    fun showBatchPatternDialog() {
    }

    fun openTranslationPage() {
    }

    fun openSupportPage() {
    }

    fun openBugReportPage() {
    }

    fun optimizeRWin() {
    }

    fun showBatchDialog(window: Window?) {
        val clipboardText = getClipBoardText()
        val urls = clipboardText
            ?.lines()
            ?.map { it.trim() }
            ?.filter { validateURL(it) }
            ?: emptyList()

        if (urls.isEmpty()) {
            MessageBox.show(window, text("MENU_BATCH_DOWNLOAD"), text("LBL_BATCH_EMPTY_CLIPBOARD"))
            return
        }

        BatchDownloadDialog(window, urls).isVisible = true
    }

    fun openFile(window: AppWindow?) {
    }

    fun showLanguageDlg(window: AppWindow?) {
    }

    fun changeFile(window: AppWindow?) {
    }

    fun openRefreshPage(window: AppWindow?) {
    }

    fun startQueue(name: String?) {
    }

    fun showProgressWindow(window: AppWindow?) {
    }

    fun deleteCompleted(window: AppWindow?) {
    }

    fun copyUrl(record: DbRecord) {
        val url = when (record.downloadType) {
            DownloadType.Http -> AppContext.taskInfoDB.getHttpTask(record.id)?.url
            DownloadType.Hls -> AppContext.taskInfoDB.getHlsTask(record.id)?.url
            DownloadType.Dash -> AppContext.taskInfoDB.getDashTask(record.id)?.url
            DownloadType.YtDlp -> AppContext.taskInfoDB.getYtDlpTask(record.id)?.pageUrl
            else -> null
        }
        if (url != null) {
            setClipBoardText(url)
        }
    }
}
