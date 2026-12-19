package de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol

import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackCommand
import kotlin.time.Instant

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
    val apkSource: String = BUNDLED_APK_SOURCE,
)

const val BUNDLED_APK_SOURCE = "Bundled build"
const val CUSTOM_APK_SOURCE = "Custom APK"

data class SettingsItem(
    val showTalkbackLog: Boolean = true,
    val apkPathOverride: String = "",
)

data class SpokenItem(val id: Long, val at: Instant, val command: TalkbackCommand, val lines: List<String>)

data class RemoteControlViewState(
    val devices: List<DeviceItem> = emptyList(),
    val setup: SetupItem = SetupItem(),
    val settings: SettingsItem = SettingsItem(),
    val controlsEnabled: Boolean = false,
    val isBusy: Boolean = false,
    val history: List<SpokenItem> = emptyList(),
)
