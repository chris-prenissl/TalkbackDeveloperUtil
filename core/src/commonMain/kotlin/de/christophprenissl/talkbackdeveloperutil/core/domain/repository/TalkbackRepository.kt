package de.christophprenissl.talkbackdeveloperutil.core.domain.repository

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.FocusedNode
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.LoggedEvent
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.ScreenSnapshot
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.Screenshot
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackEvent
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackStatus
import kotlinx.coroutines.flow.Flow

interface TalkbackRepository {
    suspend fun connect(serial: String): Outcome<Unit>

    suspend fun send(serial: String, command: TalkbackCommand): Outcome<Boolean?>

    fun liveEvents(serial: String): Flow<TalkbackEvent>

    suspend fun focusedNode(serial: String, ancestorDepth: Int): Outcome<FocusedNode?>

    suspend fun screen(serial: String): Outcome<ScreenSnapshot>

    suspend fun screenshot(serial: String): Outcome<Screenshot>

    suspend fun events(serial: String): List<LoggedEvent>

    suspend fun clearEvents(serial: String)

    suspend fun status(serial: String): TalkbackStatus

    suspend fun setSpeechMuted(serial: String, muted: Boolean): Outcome<Unit>

    suspend fun setDeveloperTalkbackEnabled(serial: String, enabled: Boolean): Outcome<Unit>

    suspend fun installDeveloperTalkback(serial: String, apkPath: String, replaceIfSignedDifferently: Boolean): Outcome<Unit>

    suspend fun uninstallDeveloperTalkback(serial: String): Outcome<Unit>
}
