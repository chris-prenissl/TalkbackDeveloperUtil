package de.christophprenissl.talkbackdeveloperutil.core.remote

import de.christophprenissl.talkbackdeveloperutil.core.CommandResult
import de.christophprenissl.talkbackdeveloperutil.core.adb.AdbClient
import kotlinx.coroutines.delay
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

class TalkbackRemote(private val adb: AdbClient) {
    suspend fun send(command: TalkbackCommand): CommandResult {
        val result = adb.shell("am broadcast -a $COMMAND_ACTION --es command ${command.wireName}")
        if (!result.isSuccess) {
            return CommandResult.Failure(result.stderr.ifBlank { "adb exited with ${result.exitCode}" }.trim())
        }
        return interpretBroadcastReply(result.stdout)
    }

    suspend fun events(): List<RemoteEvent> =
        RemoteEventParser.parseLogcat(adb.shell("logcat -d -v brief -s $LOG_TAG:I").stdout)

    suspend fun awaitSpeech(
        timeout: Duration,
        quietPeriod: Duration = DEFAULT_QUIET_PERIOD,
        pollInterval: Duration = DEFAULT_POLL_INTERVAL,
        timeSource: TimeSource = TimeSource.Monotonic,
    ): List<RemoteEvent.Speech> {
        val start = timeSource.markNow()
        var lastChange = start
        var speech = emptyList<RemoteEvent.Speech>()
        while (true) {
            val latest = events().filterIsInstance<RemoteEvent.Speech>()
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

    private fun interpretBroadcastReply(output: String): CommandResult {
        val reply = BROADCAST_REPLY.find(output)
            ?: return CommandResult.Failure("Unexpected broadcast reply: ${output.trim()}")
        val resultCode = reply.groupValues[1].toInt()
        val data = reply.groupValues[2]
        return when {
            resultCode == RESULT_OK -> CommandResult.Success(data)
            resultCode == RESULT_NO_RECEIVER -> CommandResult.Failure(NO_RECEIVER_MESSAGE)
            else -> CommandResult.Failure(data.ifBlank { "Command failed with result $resultCode" })
        }
    }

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
}
