package de.christophprenissl.talkbackdeveloperutil.core.data.adb

import de.christophprenissl.talkbackdeveloperutil.core.data.process.ProcessResult
import de.christophprenissl.talkbackdeveloperutil.core.data.process.ProcessStreamer
import de.christophprenissl.talkbackdeveloperutil.core.data.process.RunningProcess
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.concurrent.Volatile
import kotlin.time.Duration.Companion.milliseconds

class AdbShellSession(
    streamer: ProcessStreamer,
    adbPath: String,
    serial: String,
    scope: CoroutineScope,
) : ShellExecutor {
    private companion object {
        const val END_MARKER = "__adb_shell_session_end__"
        const val CLOSED_MESSAGE = "adb shell session is closed"
    }

    private val process: RunningProcess = streamer.start(listOf(adbPath, "-s", serial, "shell"))
    private val outputLines = Channel<String>(Channel.UNLIMITED)
    private val commandLock = Mutex()

    @Volatile
    var isOpen: Boolean = true
        private set

    init {
        scope.launch {
            try {
                process.lines.collect { outputLines.send(it) }
            } finally {
                isOpen = false
                outputLines.close()
            }
        }
    }

    override suspend fun shell(command: String, timeoutMillis: Long): ProcessResult =
        commandLock.withLock {
            if (!isOpen) return@withLock ProcessResult(-1, "", CLOSED_MESSAGE)
            process.writeLine("( $command ) 2>&1; echo \"$END_MARKER$?\"")
            val result = withTimeoutOrNull(timeoutMillis.milliseconds) { readUntilEndMarker() }
            if (result == null) {
                close()
                ProcessResult(-1, "", "Timed out after ${timeoutMillis}ms")
            } else {
                result
            }
        }

    fun close() {
        isOpen = false
        process.stop()
    }

    private suspend fun readUntilEndMarker(): ProcessResult {
        val output = mutableListOf<String>()
        while (true) {
            val line = outputLines.receiveCatching().getOrNull() ?: return ProcessResult(-1, output.joinToString("\n"), CLOSED_MESSAGE)
            if (line.startsWith(END_MARKER)) {
                val exitCode = line.removePrefix(END_MARKER).toIntOrNull() ?: -1
                return ProcessResult(exitCode, output.joinToString("\n"), "")
            }
            output += line
        }
    }
}
