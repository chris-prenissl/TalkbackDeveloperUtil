package de.christophprenissl.talkbackdeveloperutil.mcp

import de.christophprenissl.talkbackdeveloperutil.core.data.adb.AdbLocator
import de.christophprenissl.talkbackdeveloperutil.core.di.coreModule
import de.christophprenissl.talkbackdeveloperutil.core.di.jvmPlatformModule
import io.ktor.utils.io.streams.asInput
import io.modelcontextprotocol.kotlin.sdk.server.StdioServerTransport
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.io.asSink
import kotlinx.io.buffered
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import java.io.FilterInputStream
import java.io.InputStream
import kotlin.time.Duration.Companion.milliseconds

private const val SESSION_CLOSE_TIMEOUT_MILLIS = 2_000L

fun main() {
    val protocolOutput = System.out
    System.setOut(System.err)
    val adbPath = AdbLocator().locate()
    val koin = startKoin { modules(jvmPlatformModule, coreModule(adbPath), mcpModule) }.koin
    val server = createTalkbackServer(koin.get<TalkbackTools>())
    val shutdownRequested = CompletableDeferred<Unit>()
    val transport = StdioServerTransport(
        input = EndOfInputSignal(System.`in`) { shutdownRequested.complete(Unit) }.asInput(),
        output = protocolOutput.asSink().buffered(),
    )
    runBlocking {
        val session = server.createSession(transport)
        session.onClose { shutdownRequested.complete(Unit) }
        shutdownRequested.await()
        withTimeoutOrNull(SESSION_CLOSE_TIMEOUT_MILLIS.milliseconds) { session.close() }
        stopKoin()
    }
}

private class EndOfInputSignal(source: InputStream, private val onEndOfInput: () -> Unit) : FilterInputStream(source) {
    private companion object {
        const val END_OF_STREAM = -1
    }

    override fun read(): Int = super.read().also { if (it == END_OF_STREAM) onEndOfInput() }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
        super.read(buffer, offset, length).also { if (it == END_OF_STREAM) onEndOfInput() }
}
