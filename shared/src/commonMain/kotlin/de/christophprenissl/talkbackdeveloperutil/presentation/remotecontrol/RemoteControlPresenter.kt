package de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol

import de.christophprenissl.talkbackdeveloperutil.core.di.TalkbackUseCases
import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.Device
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackCommand
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class RemoteControlPresenter(
    private val useCases: TalkbackUseCases,
    private val scope: CoroutineScope,
    defaultApkPath: String,
    private val pollInterval: Duration = DEFAULT_POLL_INTERVAL,
) : RemoteControlContract.Presenter {
    private companion object {
        const val HISTORY_LIMIT = 100
        val DEFAULT_POLL_INTERVAL = 3.seconds
    }

    private var view: RemoteControlContract.View? = null
    private var state = PresenterState(apkPath = defaultApkPath)
    private var pollJob: Job? = null
    private var nextEntryId = 0L
    private val operationLock = Mutex()

    override fun attach(view: RemoteControlContract.View) {
        this.view = view
        render()
        pollJob = scope.launch {
            while (true) {
                refreshNow()
                delay(pollInterval)
            }
        }
    }

    override fun detach() {
        pollJob?.cancel()
        pollJob = null
        view = null
    }

    override fun onRefreshClicked() {
        scope.launch { refreshNow() }
    }

    override fun onDeviceSelected(serial: String) {
        update { copy(selectedSerial = serial, status = null) }
        onRefreshClicked()
    }

    override fun onCommandClicked(command: TalkbackCommand) = operate {
        val serial = state.selectedSerial ?: return@operate
        when (val outcome = useCases.performCommand(command, serial)) {
            is Outcome.Success -> recordSpeech(command, outcome.value)
            is Outcome.Failure -> view?.showMessage(outcome.message)
        }
    }

    override fun onToggleDeveloperTalkbackClicked() = operate {
        val serial = state.selectedSerial ?: return@operate
        val enable = state.status?.developerTalkbackEnabled != true
        reportFailure(useCases.setDeveloperTalkbackEnabled(enable, serial))
        reload()
    }

    override fun onInstallClicked() = operate {
        val serial = state.selectedSerial ?: return@operate
        when (val outcome = useCases.installDeveloperTalkback(state.apkPath.trim(), serial)) {
            is Outcome.Success -> view?.showMessage("Developer TalkBack installed.")
            is Outcome.Failure -> view?.showMessage(outcome.message)
        }
        reload()
    }

    override fun onApkPathChanged(path: String) {
        update { copy(apkPath = path) }
    }

    override fun onClearHistoryClicked() {
        update { copy(history = emptyList()) }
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
        val devices = useCases.getDevices()
        val selected = keepOrChooseReady(devices, state.selectedSerial)
        val status = selected?.let { (useCases.getStatus(it) as? Outcome.Success)?.value }
        update { copy(devices = devices, selectedSerial = selected, status = status) }
    }

    private fun keepOrChooseReady(devices: List<Device>, current: String?): String? {
        val ready = devices.filter { it.isReady }
        return ready.firstOrNull { it.serial == current }?.serial ?: ready.firstOrNull()?.serial
    }

    private fun recordSpeech(command: TalkbackCommand, lines: List<String>) {
        val entry = SpokenItem(nextEntryId++, command, lines)
        update { copy(history = (listOf(entry) + history).take(HISTORY_LIMIT)) }
    }

    private fun reportFailure(outcome: Outcome<Unit>) {
        if (outcome is Outcome.Failure) view?.showMessage(outcome.message)
    }

    private fun update(transform: PresenterState.() -> PresenterState) {
        state = state.transform()
        render()
    }

    private fun render() {
        view?.render(state.toViewState())
    }
}
