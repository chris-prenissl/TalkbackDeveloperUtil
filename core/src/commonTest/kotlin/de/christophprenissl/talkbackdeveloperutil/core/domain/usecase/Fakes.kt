package de.christophprenissl.talkbackdeveloperutil.core.domain.usecase

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.Device
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.FocusedNode
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.LoggedEvent
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.ScreenSnapshot
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.Screenshot
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackEvent
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackStatus
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.DeviceRepository
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.TalkbackRepository
import kotlin.time.Duration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch

class FakeDeviceRepository(var devices: List<Device>) : DeviceRepository {
    var lookups = 0

    override suspend fun devices(): List<Device> {
        lookups++
        return devices
    }
}

class FakeTalkbackRepository(private val scope: CoroutineScope) : TalkbackRepository {
    private val eventFlow = MutableSharedFlow<TalkbackEvent>(extraBufferCapacity = 16)

    val calls = mutableListOf<String>()
    var connectOutcome: Outcome<Unit> = Outcome.Success(Unit)
    var sendOutcome: Outcome<Boolean?> = Outcome.Success(null)
    var speechAfterSend: List<Pair<Duration, String>> = emptyList()
    var focusAfterSend: FocusedNode? = null
    var eventsAfterSend: List<TalkbackEvent> = emptyList()
    var events: List<LoggedEvent> = emptyList()
    var screenOutcome: Outcome<ScreenSnapshot> = Outcome.Success(ScreenSnapshot(emptyList(), density = 1f))
    var screenshotOutcome: Outcome<Screenshot> = Outcome.Success(Screenshot("cG5n"))
    var status = TalkbackStatus(developerTalkbackInstalled = true, developerTalkbackEnabled = false, stockEnabled = true)

    override suspend fun connect(serial: String): Outcome<Unit> {
        calls += "connect $serial"
        return connectOutcome
    }

    override suspend fun send(serial: String, command: TalkbackCommand): Outcome<Boolean?> {
        calls += "send $serial ${command.wireName}"
        if (sendOutcome is Outcome.Success) {
            scope.launch {
                eventsAfterSend.forEach { eventFlow.emit(it) }
                focusAfterSend?.let { eventFlow.emit(TalkbackEvent.Focus(it)) }
                speechAfterSend.forEach { [delayBefore, text] ->
                    delay(delayBefore)
                    eventFlow.emit(TalkbackEvent.Speech(text))
                }
            }
        }
        return sendOutcome
    }

    override fun liveEvents(serial: String): Flow<TalkbackEvent> = eventFlow

    override suspend fun focusedNode(serial: String, ancestorDepth: Int): Outcome<FocusedNode?> {
        calls += "focusedNode $serial $ancestorDepth"
        return Outcome.Success(focusAfterSend)
    }

    override suspend fun screen(serial: String): Outcome<ScreenSnapshot> {
        calls += "screen $serial"
        return screenOutcome
    }

    override suspend fun screenshot(serial: String): Outcome<Screenshot> {
        calls += "screenshot $serial"
        return screenshotOutcome
    }

    override suspend fun events(serial: String): List<LoggedEvent> = events

    override suspend fun clearEvents(serial: String) {
        calls += "clearEvents $serial"
    }

    override suspend fun status(serial: String): TalkbackStatus = status

    override suspend fun setSpeechMuted(serial: String, muted: Boolean): Outcome<Unit> {
        calls += "setSpeechMuted $serial $muted"
        return Outcome.Success(Unit)
    }

    override suspend fun setDeveloperTalkbackEnabled(serial: String, enabled: Boolean): Outcome<Unit> {
        calls += "setDeveloperTalkbackEnabled $serial $enabled"
        return Outcome.Success(Unit)
    }

    override suspend fun uninstallDeveloperTalkback(serial: String): Outcome<Unit> {
        calls += "uninstallDeveloperTalkback $serial"
        return Outcome.Success(Unit)
    }

    override suspend fun installDeveloperTalkback(
        serial: String,
        apkPath: String,
        replaceIfSignedDifferently: Boolean,
    ): Outcome<Unit> {
        calls += "installDeveloperTalkback $serial $apkPath replace=$replaceIfSignedDifferently"
        return Outcome.Success(Unit)
    }
}

fun readyDevice(serial: String) = Device(serial = serial, model = null, state = "device")

fun unauthorizedDevice(serial: String) = Device(serial = serial, model = null, state = "unauthorized")
