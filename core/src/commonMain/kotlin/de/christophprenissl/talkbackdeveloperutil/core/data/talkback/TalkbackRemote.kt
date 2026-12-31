package de.christophprenissl.talkbackdeveloperutil.core.data.talkback

import de.christophprenissl.talkbackdeveloperutil.core.data.adb.ShellExecutor
import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.map
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.FocusedNode
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.LoggedEvent
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.ScreenSnapshot
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.Screenshot

class TalkbackRemote(private val shell: ShellExecutor) {
    companion object {
        const val COMMAND_ACTION = "com.android.talkback.remote.COMMAND"
        const val LOG_TAG = "TalkbackRemote"
        private const val MUTE_SPEECH = "mute_speech"
        private const val UNMUTE_SPEECH = "unmute_speech"
        const val SPEECH_STATE = "speech_state"
        const val FOCUSED_NODE = "focused_node"
        private const val SCREEN_NODES = "screen_nodes"
        private const val PERFORMED_REPLY = "performed=true"
        private const val NOT_PERFORMED_REPLY = "performed=false"
        private const val EVENTS_CLEARED_MARKER = "__talkback_events_cleared__"
        private const val SCREENSHOT_TIMEOUT_MILLIS = 30_000L
        private const val UNKNOWN_COMMAND_REPLY = "unknown command"
        private const val OUTDATED_MESSAGE = "Update the developer TalkBack to read the whole screen."
        private const val NO_SCREEN_MESSAGE = "TalkBack sees no active window."
        private const val NO_SCREENSHOT_MESSAGE = "The device returned no screenshot."
        private const val ANCESTOR_DEPTH_EXTRA = "ancestor_depth"
        private const val SPEECH_MUTED_REPLY = "muted=true"
        private const val RESULT_OK = -1
        private const val RESULT_NO_RECEIVER = 0
        private const val NO_RECEIVER_MESSAGE =
            "No receiver answered. Install the developer TalkBack debug APK and enable its accessibility service."
        private val BROADCAST_REPLY = Regex("""result=(-?\d+)(?:, data="(.*)")?""")
    }

    suspend fun send(command: TalkbackCommand): Outcome<Boolean?> =
        broadcast(command.wireName).map { reply ->
            when (reply) {
                PERFORMED_REPLY -> true
                NOT_PERFORMED_REPLY -> false
                else -> null
            }
        }

    suspend fun setSpeechMuted(muted: Boolean): Outcome<Unit> =
        broadcast(if (muted) MUTE_SPEECH else UNMUTE_SPEECH).map { }

    suspend fun speechMuted(): Boolean =
        (broadcast(SPEECH_STATE) as? Outcome.Success)?.value == SPEECH_MUTED_REPLY

    suspend fun focusedNode(ancestorDepth: Int): Outcome<FocusedNode?> =
        broadcast(FOCUSED_NODE, "--ei $ANCESTOR_DEPTH_EXTRA $ancestorDepth").map(RemoteEventParser::parseNode)

    suspend fun screen(): Outcome<ScreenSnapshot> =
        when (val reply = broadcast(SCREEN_NODES)) {
            is Outcome.Success ->
                RemoteEventParser.parseScreen(reply.value)?.let { Outcome.Success(it) } ?: Outcome.Failure(NO_SCREEN_MESSAGE)
            is Outcome.Failure ->
                if (reply.message.startsWith(UNKNOWN_COMMAND_REPLY)) Outcome.Failure(OUTDATED_MESSAGE) else reply
        }

    suspend fun screenshot(): Outcome<Screenshot> {
        val result = shell.shell("screencap -p | base64 -w 0", SCREENSHOT_TIMEOUT_MILLIS)
        val encoded = result.stdout.trim()
        return if (result.isSuccess && encoded.isNotEmpty()) Outcome.Success(Screenshot(encoded))
        else Outcome.Failure(result.stderr.ifBlank { NO_SCREENSHOT_MESSAGE }.trim())
    }

    suspend fun events(): List<LoggedEvent> =
        RemoteEventParser.parseLog(
            shell.shell("logcat -d -v time -s $LOG_TAG:I").stdout.substringAfterLast(EVENTS_CLEARED_MARKER),
        )

    suspend fun clearEvents() {
        shell.shell("log -p i -t $LOG_TAG $EVENTS_CLEARED_MARKER")
    }

    private suspend fun broadcast(commandName: String, vararg extras: String): Outcome<String> {
        val arguments = listOf("--es command $commandName", *extras).joinToString(" ")
        val result = shell.shell("cmd activity broadcast -a $COMMAND_ACTION $arguments")
        if (!result.isSuccess) {
            return Outcome.Failure(result.stderr.ifBlank { "adb exited with ${result.exitCode}" }.trim())
        }
        return interpretBroadcastReply(result.stdout)
    }

    private fun interpretBroadcastReply(output: String): Outcome<String> {
        val reply = BROADCAST_REPLY.find(output)
            ?: return Outcome.Failure("Unexpected broadcast reply: ${output.trim()}")
        val resultCode = reply.groupValues[1].toInt()
        val data = reply.groupValues[2]
        return when (resultCode) {
            RESULT_OK -> Outcome.Success(data)
            RESULT_NO_RECEIVER -> Outcome.Failure(NO_RECEIVER_MESSAGE)
            else -> Outcome.Failure(data.ifBlank { "Command failed with result $resultCode" })
        }
    }
}
