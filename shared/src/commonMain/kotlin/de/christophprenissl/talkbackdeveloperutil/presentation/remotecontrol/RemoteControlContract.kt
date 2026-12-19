package de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol

import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackCommand

data class DeviceItem(
    val serial: String,
    val label: String,
    val isSelected: Boolean,
    val isSelectable: Boolean,
    val isEmulator: Boolean,
)

data class SetupItem(
    val summary: String = "Select a device",
    val isDeveloperTalkbackOn: Boolean = false,
    val canToggle: Boolean = false,
    val installLabel: String = "Install",
    val canInstall: Boolean = false,
)

data class SpokenItem(val id: Long, val command: TalkbackCommand, val lines: List<String>)

data class RemoteControlViewState(
    val devices: List<DeviceItem> = emptyList(),
    val setup: SetupItem = SetupItem(),
    val apkPath: String = "",
    val controlsEnabled: Boolean = false,
    val isBusy: Boolean = false,
    val history: List<SpokenItem> = emptyList(),
)

interface RemoteControlContract {
    interface View {
        fun render(state: RemoteControlViewState)

        fun showMessage(message: String)
    }

    interface Presenter {
        fun attach(view: View)

        fun detach()

        fun onRefreshClicked()

        fun onDeviceSelected(serial: String)

        fun onCommandClicked(command: TalkbackCommand)

        fun onToggleDeveloperTalkbackClicked()

        fun onInstallClicked()

        fun onApkPathChanged(path: String)

        fun onClearHistoryClicked()
    }
}
