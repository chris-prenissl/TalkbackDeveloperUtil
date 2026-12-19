package de.christophprenissl.talkbackdeveloperutil.core.data.process

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.IOException

class JvmRunningProcess(private val process: Process) : RunningProcess {
    private val shutdownHook = Thread { process.destroy() }

    init {
        Runtime.getRuntime().addShutdownHook(shutdownHook)
    }

    override val lines: Flow<String> = flow {
        val reader = process.inputStream.bufferedReader()
        while (true) {
            val line = try {
                reader.readLine()
            } catch (_: IOException) {
                null
            } ?: break
            emit(line)
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun writeLine(line: String) {
        withContext(Dispatchers.IO) {
            process.outputStream.write((line + "\n").toByteArray())
            process.outputStream.flush()
        }
    }

    override fun stop() {
        try {
            Runtime.getRuntime().removeShutdownHook(shutdownHook)
        } catch (_: IllegalStateException) {
        }
        process.destroy()
    }
}
