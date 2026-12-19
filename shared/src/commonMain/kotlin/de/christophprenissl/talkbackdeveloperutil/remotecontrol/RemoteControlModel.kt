package de.christophprenissl.talkbackdeveloperutil.remotecontrol

import de.christophprenissl.talkbackdeveloperutil.core.adb.AdbDevice
import de.christophprenissl.talkbackdeveloperutil.core.remote.CommandOutcome
import de.christophprenissl.talkbackdeveloperutil.core.remote.TalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.core.remote.TalkbackController
import de.christophprenissl.talkbackdeveloperutil.core.remote.TalkbackStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class SpokenEntry(val id: Long, val command: TalkbackCommand, val lines: List<String>)

data class RemoteControlState(
    val devices: List<AdbDevice> = emptyList(),
    val selectedSerial: String? = null,
    val status: TalkbackStatus? = null,
    val pendingOperations: Int = 0,
    val history: List<SpokenEntry> = emptyList(),
    val apkPath: String = "",
    val message: String? = null,
) {
    val isBusy: Boolean get() = pendingOperations > 0
    val canControl: Boolean get() = selectedSerial != null
}

class RemoteControlModel(
    private val controller: TalkbackController,
    private val scope: CoroutineScope,
    defaultApkPath: String,
) {
    private val mutableState = MutableStateFlow(RemoteControlState(apkPath = defaultApkPath))
    val state: StateFlow<RemoteControlState> = mutableState.asStateFlow()

    private val operationLock = Mutex()
    private var nextEntryId = 0L

    fun refresh() {
        scope.launch { refreshNow() }
    }

    suspend fun refreshNow() {
        operationLock.withLock { reload() }
    }

    fun select(serial: String) {
        mutableState.update { it.copy(selectedSerial = serial, status = null) }
        refresh()
    }

    fun send(command: TalkbackCommand) = operate {
        val serial = state.value.selectedSerial ?: return@operate
        when (val outcome = controller.perform(command, serial)) {
            is CommandOutcome.Delivered -> recordSpeech(command, outcome.spoken)
            is CommandOutcome.Failed -> showMessage(outcome.message)
        }
    }

    fun toggleDeveloperTalkback() = operate {
        val serial = state.value.selectedSerial ?: return@operate
        val enable = state.value.status?.developerTalkbackEnabled != true
        val outcome = controller.setDeveloperTalkbackEnabled(enable, serial)
        if (outcome is CommandOutcome.Failed) showMessage(outcome.message)
        reload()
    }

    fun installDeveloperTalkback() = operate {
        val serial = state.value.selectedSerial ?: return@operate
        when (val outcome = controller.installDeveloperTalkback(state.value.apkPath.trim(), serial)) {
            is CommandOutcome.Delivered -> showMessage("Developer TalkBack installed.")
            is CommandOutcome.Failed -> showMessage(outcome.message)
        }
        reload()
    }

    fun updateApkPath(path: String) {
        mutableState.update { it.copy(apkPath = path) }
    }

    fun clearHistory() {
        mutableState.update { it.copy(history = emptyList()) }
    }

    fun dismissMessage() {
        mutableState.update { it.copy(message = null) }
    }

    private fun operate(block: suspend () -> Unit) {
        mutableState.update { it.copy(pendingOperations = it.pendingOperations + 1) }
        scope.launch {
            try {
                operationLock.withLock { block() }
            } finally {
                mutableState.update { it.copy(pendingOperations = it.pendingOperations - 1) }
            }
        }
    }

    private suspend fun reload() {
        val devices = controller.devices()
        val selected = keepOrChooseReady(devices, state.value.selectedSerial)
        val status = selected?.let { controller.status(it).getOrNull() }
        mutableState.update { it.copy(devices = devices, selectedSerial = selected, status = status) }
    }

    private fun keepOrChooseReady(devices: List<AdbDevice>, current: String?): String? {
        val ready = devices.filter { it.isReady }
        return ready.firstOrNull { it.serial == current }?.serial ?: ready.firstOrNull()?.serial
    }

    private fun recordSpeech(command: TalkbackCommand, lines: List<String>) {
        val entry = SpokenEntry(nextEntryId++, command, lines)
        mutableState.update { it.copy(history = (listOf(entry) + it.history).take(HISTORY_LIMIT)) }
    }

    private fun showMessage(text: String) {
        mutableState.update { it.copy(message = text) }
    }

    private companion object {
        const val HISTORY_LIMIT = 100
    }
}
