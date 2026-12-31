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
    val canUninstall: Boolean = false,
    val apkSource: String = BUNDLED_APK_SOURCE,
)

data class SpeechMuteItem(
    val isMuted: Boolean = false,
    val canToggle: Boolean = false,
)

const val BUNDLED_APK_SOURCE = "Bundled build"
const val CUSTOM_APK_SOURCE = "Custom APK"

data class SettingsItem(
    val showTalkbackLog: Boolean = true,
    val apkPathOverride: String = "",
)

data class McpClientItem(
    val id: String,
    val name: String,
    val location: String,
    val snippet: String,
    val deepLink: String?,
)

data class McpSetupItem(
    val isVisible: Boolean = false,
    val isInstalled: Boolean = false,
    val isInstalling: Boolean = false,
    val launcherPath: String = "",
    val installLabel: String = "Install MCP server",
    val clients: List<McpClientItem> = emptyList(),
)

data class FocusedNodeItem(val title: String, val details: String)

data class SpokenItem(
    val id: Long,
    val at: Instant,
    val command: TalkbackCommand,
    val lines: List<String>,
    val focusedNode: FocusedNodeItem? = null,
)

data class RemoteControlViewState(
    val devices: List<DeviceItem> = emptyList(),
    val setup: SetupItem = SetupItem(),
    val speechMute: SpeechMuteItem = SpeechMuteItem(),
    val isSpeechLogVisible: Boolean = true,
    val settings: SettingsItem = SettingsItem(),
    val mcp: McpSetupItem = McpSetupItem(),
    val isReplaceInstallConfirmationVisible: Boolean = false,
    val controlsEnabled: Boolean = false,
    val isBusy: Boolean = false,
    val history: List<SpokenItem> = emptyList(),
)
