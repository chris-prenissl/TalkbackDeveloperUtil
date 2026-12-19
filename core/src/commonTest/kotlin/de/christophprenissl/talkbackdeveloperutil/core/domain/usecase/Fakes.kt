package de.christophprenissl.talkbackdeveloperutil.core.domain.usecase

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.Device
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackEvent
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackStatus
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.DeviceRepository
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.TalkbackRepository
import kotlin.time.Duration

class FakeDeviceRepository(var devices: List<Device>) : DeviceRepository {
    override suspend fun devices(): List<Device> = devices
}

class FakeTalkbackRepository : TalkbackRepository {
    val calls = mutableListOf<String>()
    var sendOutcome: Outcome<Unit> = Outcome.Success(Unit)
    var spoken: List<String> = emptyList()
    var events: List<TalkbackEvent> = emptyList()
    var status = TalkbackStatus(developerTalkbackInstalled = true, developerTalkbackEnabled = false, stockEnabled = true)

    override suspend fun send(serial: String, command: TalkbackCommand): Outcome<Unit> {
        calls += "send $serial ${command.wireName}"
        return sendOutcome
    }

    override suspend fun awaitSpeech(serial: String, timeout: Duration): List<String> {
        calls += "awaitSpeech $serial"
        return spoken
    }

    override suspend fun events(serial: String): List<TalkbackEvent> = events

    override suspend fun clearEvents(serial: String) {
        calls += "clearEvents $serial"
    }

    override suspend fun status(serial: String): TalkbackStatus = status

    override suspend fun setDeveloperTalkbackEnabled(serial: String, enabled: Boolean): Outcome<Unit> {
        calls += "setDeveloperTalkbackEnabled $serial $enabled"
        return Outcome.Success(Unit)
    }

    override suspend fun installDeveloperTalkback(serial: String, apkPath: String): Outcome<Unit> {
        calls += "installDeveloperTalkback $serial $apkPath"
        return Outcome.Success(Unit)
    }
}

fun readyDevice(serial: String) = Device(serial = serial, model = null, state = "device")

fun unauthorizedDevice(serial: String) = Device(serial = serial, model = null, state = "unauthorized")
