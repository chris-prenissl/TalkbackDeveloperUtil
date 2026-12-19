package de.christophprenissl.talkbackdeveloperutil

import de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol.ExportResult
import de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol.LogExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.io.IOException
import javax.swing.SwingUtilities

class AwtLogExporter : LogExporter {
    private companion object {
        const val DIALOG_TITLE = "Export TalkBack log"
    }

    override suspend fun export(suggestedFileName: String, content: String): ExportResult =
        withContext(Dispatchers.IO) {
            val target = chooseTargetFile(suggestedFileName) ?: return@withContext ExportResult.Cancelled
            try {
                target.writeText(content)
                ExportResult.Saved(target.absolutePath)
            } catch (error: IOException) {
                ExportResult.Failed(error.message ?: "Could not write ${target.name}.")
            }
        }

    private fun chooseTargetFile(suggestedFileName: String): File? {
        var chosen: File? = null
        SwingUtilities.invokeAndWait {
            val dialog = FileDialog(null as Frame?, DIALOG_TITLE, FileDialog.SAVE)
            dialog.file = suggestedFileName
            dialog.isVisible = true
            val fileName = dialog.file
            if (fileName != null) chosen = File(dialog.directory, fileName)
        }
        return chosen
    }
}
