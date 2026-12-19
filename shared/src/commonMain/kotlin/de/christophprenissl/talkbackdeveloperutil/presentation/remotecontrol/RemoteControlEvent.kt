package de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol

import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackCommand

sealed interface RemoteControlEvent {
    data object RefreshClicked : RemoteControlEvent

    data class DeviceSelected(val serial: String) : RemoteControlEvent

    data class CommandClicked(val command: TalkbackCommand) : RemoteControlEvent

    data object ToggleDeveloperTalkbackClicked : RemoteControlEvent

    data object InstallClicked : RemoteControlEvent

    data class ApkPathChanged(val path: String) : RemoteControlEvent

    data object ClearHistoryClicked : RemoteControlEvent
}
