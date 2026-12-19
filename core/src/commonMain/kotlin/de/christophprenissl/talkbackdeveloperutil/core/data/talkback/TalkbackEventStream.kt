package de.christophprenissl.talkbackdeveloperutil.core.data.talkback

import de.christophprenissl.talkbackdeveloperutil.core.data.process.ProcessStreamer
import de.christophprenissl.talkbackdeveloperutil.core.data.process.RunningProcess
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackEvent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.concurrent.Volatile
import kotlin.time.Duration

class TalkbackEventStream(
    streamer: ProcessStreamer,
    adbPath: String,
    serial: String,
    scope: CoroutineScope,
) {
    companion object {
        const val READY_MARKER = "__talkback_stream_ready__"
        private const val BUFFER_CAPACITY = 128
    }

    private val process: RunningProcess = streamer.start(
        listOf(adbPath, "-s", serial, "logcat", "-v", "brief", "-T", "1", "-s", "${TalkbackRemote.LOG_TAG}:I"),
    )
    private val mutableEvents = MutableSharedFlow<TalkbackEvent>(extraBufferCapacity = BUFFER_CAPACITY)
    private val ready = CompletableDeferred<Unit>()

    @Volatile
    var isOpen: Boolean = true
        private set

    val events: SharedFlow<TalkbackEvent> = mutableEvents.asSharedFlow()

    init {
        scope.launch {
            try {
                process.lines.collect { line ->
                    if (line.contains(READY_MARKER)) ready.complete(Unit)
                    else RemoteEventParser.parseLogcat(line).forEach { mutableEvents.emit(it) }
                }
            } finally {
                isOpen = false
            }
        }
    }

    suspend fun awaitReady(timeout: Duration): Boolean = withTimeoutOrNull(timeout) { ready.await() } != null

    fun close() {
        isOpen = false
        process.stop()
    }
}
