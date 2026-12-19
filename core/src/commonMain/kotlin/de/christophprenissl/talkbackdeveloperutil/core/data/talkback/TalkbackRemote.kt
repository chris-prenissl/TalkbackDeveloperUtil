package de.christophprenissl.talkbackdeveloperutil.core.data.talkback

import de.christophprenissl.talkbackdeveloperutil.core.data.adb.AdbClient
import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackEvent
import kotlinx.coroutines.delay
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

class TalkbackRemote(private val adb: AdbClient) {
    companion object {
        const val COMMAND_ACTION = "com.android.talkback.remote.COMMAND"
        const val LOG_TAG = "TalkbackRemote"
        private val DEFAULT_QUIET_PERIOD = 300.milliseconds
        private val DEFAULT_POLL_INTERVAL = 100.milliseconds
        private const val RESULT_OK = -1
        private const val RESULT_NO_RECEIVER = 0
        private const val NO_RECEIVER_MESSAGE =
            "No receiver answered. Install the developer TalkBack debug APK and enable its accessibility service."
        private val BROADCAST_REPLY = Regex("""result=(-?\d+)(?:, data="([^"]*)")?""")
    }

    suspend fun send(command: TalkbackCommand): Outcome<Unit> {
        val result = adb.shell("am broadcast -a $COMMAND_ACTION --es command ${command.wireName}")
        if (!result.isSuccess) {
            return Outcome.Failure(result.stderr.ifBlank { "adb exited with ${result.exitCode}" }.trim())
        }
        return interpretBroadcastReply(result.stdout)
    }

    suspend fun events(): List<TalkbackEvent> =
        RemoteEventParser.parseLogcat(adb.shell("logcat -d -v brief -s $LOG_TAG:I").stdout)

    suspend fun awaitSpeech(
        timeout: Duration,
        quietPeriod: Duration = DEFAULT_QUIET_PERIOD,
        pollInterval: Duration = DEFAULT_POLL_INTERVAL,
        timeSource: TimeSource = TimeSource.Monotonic,
    ): List<TalkbackEvent.Speech> {
        val start = timeSource.markNow()
        var lastChange = start
        var speech = emptyList<TalkbackEvent.Speech>()
        while (true) {
            val latest = events().filterIsInstance<TalkbackEvent.Speech>()
            if (latest.size != speech.size) lastChange = timeSource.markNow()
            speech = latest
            val settled = speech.isNotEmpty() && lastChange.elapsedNow() >= quietPeriod
            if (settled || start.elapsedNow() >= timeout) return speech
            delay(pollInterval)
        }
    }

    suspend fun clearEvents() {
        adb.shell("logcat -c")
    }

    private fun interpretBroadcastReply(output: String): Outcome<Unit> {
        val reply = BROADCAST_REPLY.find(output)
            ?: return Outcome.Failure("Unexpected broadcast reply: ${output.trim()}")
        val resultCode = reply.groupValues[1].toInt()
        val data = reply.groupValues[2]
        return when {
            resultCode == RESULT_OK -> Outcome.Success(Unit)
            resultCode == RESULT_NO_RECEIVER -> Outcome.Failure(NO_RECEIVER_MESSAGE)
            else -> Outcome.Failure(data.ifBlank { "Command failed with result $resultCode" })
        }
    }
}
