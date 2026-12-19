package de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol

sealed interface ExportResult {
    data class Saved(val path: String) : ExportResult
    data object Cancelled : ExportResult
    data class Failed(val message: String) : ExportResult
}

interface LogExporter {
    suspend fun export(suggestedFileName: String, content: String): ExportResult
}
