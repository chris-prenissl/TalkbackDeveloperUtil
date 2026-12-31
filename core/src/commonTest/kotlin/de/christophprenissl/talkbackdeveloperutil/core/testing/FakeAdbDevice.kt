package de.christophprenissl.talkbackdeveloperutil.core.testing

import de.christophprenissl.talkbackdeveloperutil.core.data.process.ProcessStreamer
import de.christophprenissl.talkbackdeveloperutil.core.data.process.RunningProcess
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

class FakeAdbDevice : ProcessStreamer {
    private companion object {
        const val END_MARKER = "__adb_shell_session_end__"
        const val STREAM_READY_MARKER = "__talkback_stream_ready__"
        const val BROADCAST_OK = "Broadcast completed: result=-1, data=\"ok\""
    }

    private val logcatLines = Channel<String>(Channel.UNLIMITED)

    val shellCommands = mutableListOf<String>()
    var speechAfterBroadcast: List<String> = emptyList()
    var answersShell: Boolean = true
    var missedReadyMarkers = 0

    override fun start(command: List<String>): RunningProcess =
        if (command.contains("logcat")) ChannelProcess(logcatLines) else ShellProcess()

    private fun speechLogLine(text: String) = "I/TalkbackRemote(1): {\"event\":\"speech\",\"text\":\"$text\"}"

    private fun answer(command: String): List<String> = when {
        command.startsWith("log -p i -t TalkbackRemote") -> {
            if (missedReadyMarkers > 0) missedReadyMarkers--
            else logcatLines.trySend("I/TalkbackRemote(1): $STREAM_READY_MARKER")
            emptyList()
        }
        command.startsWith("cmd activity broadcast") -> {
            speechAfterBroadcast.forEach { logcatLines.trySend(speechLogLine(it)) }
            listOf("Broadcasting: Intent", BROADCAST_OK)
        }
        else -> emptyList()
    }

    private open class ChannelProcess(protected val output: Channel<String>) : RunningProcess {
        override val lines: Flow<String> = output.receiveAsFlow()

        override suspend fun writeLine(line: String) = Unit

        override fun stop() {
            output.close()
        }
    }

    private inner class ShellProcess : ChannelProcess(Channel(Channel.UNLIMITED)) {
        override suspend fun writeLine(line: String) {
            if (!answersShell) return
            val command = line.removePrefix("( ").substringBefore(" ) 2>&1")
            shellCommands += command
            answer(command).forEach { output.trySend(it) }
            output.trySend(END_MARKER + "0")
        }
    }
}
