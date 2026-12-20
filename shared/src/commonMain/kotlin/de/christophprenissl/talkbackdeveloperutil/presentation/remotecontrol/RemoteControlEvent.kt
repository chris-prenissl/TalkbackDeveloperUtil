package de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol

import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackCommand

sealed interface RemoteControlEvent {
    data object RefreshClicked : RemoteControlEvent

    data class DeviceSelected(val serial: String) : RemoteControlEvent

    data class CommandClicked(val command: TalkbackCommand) : RemoteControlEvent

    data object ToggleDeveloperTalkbackClicked : RemoteControlEvent

    data object ToggleSpeechMuteClicked : RemoteControlEvent

    data object InstallClicked : RemoteControlEvent

    data object UninstallClicked : RemoteControlEvent

    data object ReplaceInstallConfirmed : RemoteControlEvent

    data object ReplaceInstallDismissed : RemoteControlEvent

    data class ShowTalkbackLogChanged(val visible: Boolean) : RemoteControlEvent

    data class ApkPathOverrideChanged(val path: String) : RemoteControlEvent

    data object ExportLogClicked : RemoteControlEvent

    data object McpSetupOpened : RemoteControlEvent

    data object McpSetupDismissed : RemoteControlEvent

    data object InstallMcpServerClicked : RemoteControlEvent

    data class CopyMcpConfigClicked(val clientId: String) : RemoteControlEvent

    data object ClearHistoryClicked : RemoteControlEvent
}
