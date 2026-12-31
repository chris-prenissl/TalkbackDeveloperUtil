package de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol

import androidx.lifecycle.ViewModel
import de.christophprenissl.talkbackdeveloperutil.core.domain.FailureKind
import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.CommandResult
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.Device
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.ConnectDevice
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.GetDevices
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.GetMcpServerStatus
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.GetTalkbackStatus
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.InstallDeveloperTalkback
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.InstallMcpServer
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.ObserveSettings
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.PerformTalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.SetDeveloperTalkbackEnabled
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.SetSpeechMuted
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.UninstallDeveloperTalkback
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.UpdateSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class RemoteControlViewModel(
    private val getDevices: GetDevices,
    private val connectDevice: ConnectDevice,
    private val performCommand: PerformTalkbackCommand,
    private val getStatus: GetTalkbackStatus,
    private val setDeveloperTalkbackEnabled: SetDeveloperTalkbackEnabled,
    private val setSpeechMuted: SetSpeechMuted,
    private val installDeveloperTalkback: InstallDeveloperTalkback,
    private val uninstallDeveloperTalkback: UninstallDeveloperTalkback,
    private val observeSettings: ObserveSettings,
    private val updateSettings: UpdateSettings,
    private val logExporter: LogExporter,
    private val getMcpServerStatus: GetMcpServerStatus,
    private val installMcpServer: InstallMcpServer,
    private val clipboardWriter: ClipboardWriter,
    private val clock: Clock = Clock.System,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
    private val pollInterval: Duration = DEFAULT_POLL_INTERVAL,
) : ViewModel(scope) {
    private companion object {
        const val HISTORY_LIMIT = 100
        const val UNKNOWN_COMMAND_REPLY = "unknown command"
        val DEFAULT_POLL_INTERVAL = 3.seconds
    }

    private var modelState = RemoteControlModelState()
    private var nextEntryId = 0L
    private var connectedSerial: String? = null
    private val operationLock = Mutex()
    private val mutableState = MutableStateFlow(modelState.toViewState())
    private val messageChannel = Channel<String>(Channel.BUFFERED)

    val state: StateFlow<RemoteControlViewState> = mutableState.asStateFlow()
    val messages: Flow<String> = messageChannel.receiveAsFlow()

    init {
        scope.launch {
            observeSettings().collect { settings -> update { copy(settings = settings) } }
        }
        scope.launch {
            while (true) {
                refreshNow()
                delay(pollInterval)
            }
        }
    }

    fun onEvent(event: RemoteControlEvent) {
        when (event) {
            RemoteControlEvent.RefreshClicked -> scope.launch { refreshNow() }
            is RemoteControlEvent.DeviceSelected -> selectDevice(event.serial)
            is RemoteControlEvent.CommandClicked -> sendCommand(event.command)
            RemoteControlEvent.ToggleDeveloperTalkbackClicked -> toggleDeveloperTalkback()
            RemoteControlEvent.ToggleSpeechMuteClicked -> toggleSpeechMute()
            RemoteControlEvent.InstallClicked -> installOnDevice()
            RemoteControlEvent.UninstallClicked -> uninstallFromDevice()
            RemoteControlEvent.ReplaceInstallConfirmed -> replaceInstallOnDevice()
            RemoteControlEvent.ReplaceInstallDismissed -> update { copy(isReplaceInstallConfirmationVisible = false) }
            is RemoteControlEvent.ShowTalkbackLogChanged -> updateSettings { it.copy(showTalkbackLog = event.visible) }
            is RemoteControlEvent.ApkPathOverrideChanged -> updateSettings { it.copy(apkPathOverride = event.path) }
            RemoteControlEvent.ExportLogClicked -> exportLog()
            RemoteControlEvent.ClearHistoryClicked -> update { copy(history = emptyList()) }
            RemoteControlEvent.McpSetupOpened -> update { copy(isMcpDialogVisible = true, mcpStatus = getMcpServerStatus()) }
            RemoteControlEvent.McpSetupDismissed -> update { copy(isMcpDialogVisible = false) }
            RemoteControlEvent.InstallMcpServerClicked -> installMcp()
            is RemoteControlEvent.CopyMcpConfigClicked -> copyMcpConfig(event.clientId)
        }
    }

    private fun selectDevice(serial: String) {
        update { copy(selectedSerial = serial, status = null) }
        scope.launch { refreshNow() }
    }

    private fun sendCommand(command: TalkbackCommand) {
        val serial = modelState.selectedSerial ?: return
        scope.launch {
            when (val outcome = performCommand(command, serial)) {
                is Outcome.Success -> recordResult(command, outcome.value)
                is Outcome.Failure -> showMessage(outcome.message)
            }
        }
    }

    private fun toggleDeveloperTalkback() = operate {
        val serial = modelState.selectedSerial ?: return@operate
        val enable = modelState.status?.developerTalkbackEnabled != true
        val outcome = setDeveloperTalkbackEnabled(enable, serial)
        if (outcome is Outcome.Failure) showMessage(outcome.message)
        reload()
    }

    private fun toggleSpeechMute() = operate {
        val serial = modelState.selectedSerial ?: return@operate
        val mute = !modelState.isSpeechMuted
        val outcome = setSpeechMuted(mute, serial)
        if (outcome is Outcome.Failure) showMessage(muteFailureMessage(outcome.message))
        reload()
    }

    private fun muteFailureMessage(reason: String): String =
        if (reason.contains(UNKNOWN_COMMAND_REPLY)) "Update the developer TalkBack to use mute." else reason

    private fun installOnDevice() = install(replaceIfSignedDifferently = false)

    private fun replaceInstallOnDevice() {
        update { copy(isReplaceInstallConfirmationVisible = false) }
        install(replaceIfSignedDifferently = true)
    }

    private fun install(replaceIfSignedDifferently: Boolean) = operate {
        val serial = modelState.selectedSerial ?: return@operate
        when (val outcome = installDeveloperTalkback(serial, replaceIfSignedDifferently)) {
            is Outcome.Success -> showMessage("Developer TalkBack installed.")
            is Outcome.Failure ->
                if (outcome.kind == FailureKind.SignatureMismatch) update { copy(isReplaceInstallConfirmationVisible = true) }
                else showMessage(outcome.message)
        }
        reload()
    }

    private fun uninstallFromDevice() = operate {
        val serial = modelState.selectedSerial ?: return@operate
        when (val outcome = uninstallDeveloperTalkback(serial)) {
            is Outcome.Success -> showMessage("Developer TalkBack uninstalled.")
            is Outcome.Failure -> showMessage(outcome.message)
        }
        reload()
    }

    private fun exportLog() {
        if (modelState.history.isEmpty()) {
            showMessage("Nothing to export yet.")
            return
        }
        scope.launch {
            val fileName = "talkback-log-${clock.now().toString().substringBefore('.').replace(':', '-')}.txt"
            when (val result = logExporter.export(fileName, TalkbackLogFormatter.format(modelState.history))) {
                is ExportResult.Saved -> showMessage("Exported to ${result.path}")
                is ExportResult.Failed -> showMessage(result.message)
                ExportResult.Cancelled -> Unit
            }
        }
    }

    private fun installMcp() {
        if (modelState.isMcpInstalling) return
        update { copy(isMcpInstalling = true) }
        scope.launch {
            when (val outcome = installMcpServer()) {
                is Outcome.Success -> {
                    update { copy(mcpStatus = outcome.value) }
                    showMessage("MCP server installed.")
                }
                is Outcome.Failure -> showMessage(outcome.message)
            }
            update { copy(isMcpInstalling = false) }
        }
    }

    private fun copyMcpConfig(clientId: String) {
        val status = modelState.mcpStatus ?: return
        if (!status.isInstalled) {
            showMessage("Install the MCP server first.")
            return
        }
        val client = McpClientConfigs.forLauncher(status.launcherPath).firstOrNull { it.id == clientId } ?: return
        clipboardWriter.copy(client.snippet)
        showMessage("Copied ${client.name} config.")
    }

    private suspend fun refreshNow() {
        operationLock.withLock { reload() }
    }

    private fun operate(block: suspend () -> Unit) {
        update { copy(pendingOperations = pendingOperations + 1) }
        scope.launch {
            try {
                operationLock.withLock { block() }
            } finally {
                update { copy(pendingOperations = pendingOperations - 1) }
            }
        }
    }

    private suspend fun reload() {
        val devices = getDevices()
        val selected = keepOrChooseReady(devices, modelState.selectedSerial)
        if (selected != null && selected != connectedSerial && connectDevice(selected) is Outcome.Success) {
            connectedSerial = selected
        }
        val status = selected?.let { (getStatus(it) as? Outcome.Success)?.value }
        update { copy(devices = devices, selectedSerial = selected, status = status) }
    }

    private fun keepOrChooseReady(devices: List<Device>, current: String?): String? {
        val ready = devices.filter { it.isReady }
        return ready.firstOrNull { it.serial == current }?.serial ?: ready.firstOrNull()?.serial
    }

    private fun recordResult(command: TalkbackCommand, result: CommandResult) {
        val entry = SpokenItem(nextEntryId++, clock.now(), command, result.spoken + result.hints, result.focusedNode?.toItem())
        update { copy(history = (listOf(entry) + history).take(HISTORY_LIMIT)) }
    }

    private fun showMessage(message: String) {
        messageChannel.trySend(message)
    }

    private fun update(transform: RemoteControlModelState.() -> RemoteControlModelState) {
        modelState = modelState.transform()
        mutableState.value = modelState.toViewState()
    }
}
