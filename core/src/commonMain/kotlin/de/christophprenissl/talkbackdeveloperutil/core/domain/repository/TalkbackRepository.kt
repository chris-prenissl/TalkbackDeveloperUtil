package de.christophprenissl.talkbackdeveloperutil.core.domain.repository

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackEvent
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackStatus
import kotlin.time.Duration

interface TalkbackRepository {
    suspend fun send(serial: String, command: TalkbackCommand): Outcome<Unit>

    suspend fun awaitSpeech(serial: String, timeout: Duration): List<String>

    suspend fun events(serial: String): List<TalkbackEvent>

    suspend fun clearEvents(serial: String)

    suspend fun status(serial: String): TalkbackStatus

    suspend fun setDeveloperTalkbackEnabled(serial: String, enabled: Boolean): Outcome<Unit>

    suspend fun installDeveloperTalkback(serial: String, apkPath: String): Outcome<Unit>
}
