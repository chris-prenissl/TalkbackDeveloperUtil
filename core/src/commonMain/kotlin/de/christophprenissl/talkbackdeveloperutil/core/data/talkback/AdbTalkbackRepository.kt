package de.christophprenissl.talkbackdeveloperutil.core.data.talkback

import de.christophprenissl.talkbackdeveloperutil.core.data.adb.AdbClient
import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackEvent
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackStatus
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.TalkbackRepository
import kotlin.time.Duration

class AdbTalkbackRepository(private val adb: AdbClient) : TalkbackRepository {
    override suspend fun send(serial: String, command: TalkbackCommand): Outcome<Unit> =
        remote(serial).send(command)

    override suspend fun awaitSpeech(serial: String, timeout: Duration): List<String> =
        remote(serial).awaitSpeech(timeout).map { it.text.trim() }

    override suspend fun events(serial: String): List<TalkbackEvent> = remote(serial).events()

    override suspend fun clearEvents(serial: String) = remote(serial).clearEvents()

    override suspend fun status(serial: String): TalkbackStatus = setup(serial).status()

    override suspend fun setDeveloperTalkbackEnabled(serial: String, enabled: Boolean): Outcome<Unit> =
        setup(serial).setDeveloperTalkbackEnabled(enabled)

    override suspend fun installDeveloperTalkback(serial: String, apkPath: String): Outcome<Unit> =
        setup(serial).installDeveloperTalkback(apkPath)

    private fun remote(serial: String) = TalkbackRemote(adb.forDevice(serial))

    private fun setup(serial: String) = TalkbackSetup(adb.forDevice(serial))
}
