package de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol

import de.christophprenissl.talkbackdeveloperutil.core.domain.model.AppSettings
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.Device
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.McpServerStatus
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackStatus

private const val EMULATOR_SERIAL_PREFIX = "emulator-"

internal data class RemoteControlModelState(
    val devices: List<Device> = emptyList(),
    val selectedSerial: String? = null,
    val status: TalkbackStatus? = null,
    val pendingOperations: Int = 0,
    val history: List<SpokenItem> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val mcpStatus: McpServerStatus? = null,
    val isMcpDialogVisible: Boolean = false,
    val isMcpInstalling: Boolean = false,
    val isReplaceInstallConfirmationVisible: Boolean = false,
) {
    val isBusy: Boolean get() = pendingOperations > 0
    val hasSelectedDevice: Boolean get() = selectedSerial != null
    val isSpeechMuted: Boolean get() = status?.speechMuted == true
}

internal fun RemoteControlModelState.toViewState(): RemoteControlViewState =
    RemoteControlViewState(
        devices = devices.map { it.toItem(selectedSerial) },
        setup = setupItem(),
        speechMute = speechMuteItem(),
        isSpeechLogVisible = settings.showTalkbackLog || isSpeechMuted,
        settings = SettingsItem(settings.showTalkbackLog, settings.apkPathOverride),
        mcp = mcpItem(),
        isReplaceInstallConfirmationVisible = isReplaceInstallConfirmationVisible,
        controlsEnabled = hasSelectedDevice,
        isBusy = isBusy,
        history = history,
    )

private fun RemoteControlModelState.mcpItem(): McpSetupItem {
    val status = mcpStatus
    return McpSetupItem(
        isVisible = isMcpDialogVisible,
        isInstalled = status?.isInstalled == true,
        isInstalling = isMcpInstalling,
        launcherPath = status?.launcherPath.orEmpty(),
        installLabel = if (status?.isInstalled == true) "Reinstall MCP server" else "Install MCP server",
        clients = status?.let { McpClientConfigs.forLauncher(it.launcherPath).map(McpClient::toItem) }.orEmpty(),
    )
}

private fun McpClient.toItem() = McpClientItem(id, name, location, snippet, deepLink)

private fun RemoteControlModelState.setupItem(): SetupItem {
    val installed = status?.developerTalkbackInstalled == true
    return SetupItem(
        summary = setupSummary(),
        isDeveloperTalkbackOn = status?.developerTalkbackEnabled == true,
        canToggle = hasSelectedDevice && installed && !isBusy,
        installLabel = if (installed) "Update" else "Install",
        canInstall = hasSelectedDevice && !isBusy,
        canUninstall = hasSelectedDevice && installed && !isBusy,
        apkSource = if (settings.apkPathOverride.isBlank()) BUNDLED_APK_SOURCE else CUSTOM_APK_SOURCE,
    )
}

private fun RemoteControlModelState.speechMuteItem() = SpeechMuteItem(
    isMuted = isSpeechMuted,
    canToggle = hasSelectedDevice && status?.developerTalkbackEnabled == true && !isBusy,
)

private fun RemoteControlModelState.setupSummary(): String {
    val current = status
    return when {
        !hasSelectedDevice -> "Select a device"
        current == null -> "Checking"
        !current.developerTalkbackInstalled -> "Not installed"
        current.developerTalkbackEnabled -> "On"
        current.stockEnabled -> "Off. Stock TalkBack is on; turning this on replaces it"
        else -> "Off"
    }
}

private fun Device.toItem(selectedSerial: String?) = DeviceItem(
    serial = serial,
    label = label(),
    isSelected = serial == selectedSerial,
    isSelectable = isReady,
    isEmulator = serial.startsWith(EMULATOR_SERIAL_PREFIX),
)

private fun Device.label(): String {
    val name = model?.replace('_', ' ')
    return when {
        name != null && isReady -> "$name · $serial"
        name != null -> "$name · $state"
        isReady -> serial
        else -> "$serial ($state)"
    }
}
