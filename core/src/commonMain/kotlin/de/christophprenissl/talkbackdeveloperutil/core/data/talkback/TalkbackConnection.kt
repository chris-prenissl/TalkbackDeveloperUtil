package de.christophprenissl.talkbackdeveloperutil.core.data.talkback

import de.christophprenissl.talkbackdeveloperutil.core.data.adb.AdbShellSession
import de.christophprenissl.talkbackdeveloperutil.core.data.process.ProcessStreamer
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharedFlow
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

class TalkbackConnection private constructor(
    private val session: AdbShellSession,
    private val stream: TalkbackEventStream,
) {
    companion object {
        private val READY_CHECK_INTERVAL: Duration = 500.milliseconds
        private const val READY_CHECKS = 6

        suspend fun open(
            streamer: ProcessStreamer,
            adbPath: String,
            serial: String,
            scope: CoroutineScope,
        ): TalkbackConnection? {
            val session = AdbShellSession(streamer, adbPath, serial, scope)
            val stream = TalkbackEventStream(streamer, adbPath, serial, scope)
            val connection = TalkbackConnection(session, stream)
            repeat(READY_CHECKS) {
                session.shell("log -p i -t ${TalkbackRemote.LOG_TAG} ${TalkbackEventStream.READY_MARKER}")
                if (stream.awaitReady(READY_CHECK_INTERVAL)) return connection
            }
            connection.close()
            return null
        }
    }

    val remote = TalkbackRemote(session)
    val events: SharedFlow<TalkbackEvent> get() = stream.events
    val isOpen: Boolean get() = session.isOpen && stream.isOpen

    fun close() {
        session.close()
        stream.close()
    }
}
