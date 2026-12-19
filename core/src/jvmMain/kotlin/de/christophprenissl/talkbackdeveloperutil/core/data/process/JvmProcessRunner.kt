package de.christophprenissl.talkbackdeveloperutil.core.data.process

import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

class JvmProcessRunner : ProcessRunner, ProcessStreamer {
    override fun start(command: List<String>): RunningProcess =
        JvmRunningProcess(ProcessBuilder(command).redirectErrorStream(true).start())

    override suspend fun run(command: List<String>, timeoutMillis: Long): ProcessResult =
        withContext(Dispatchers.IO) {
            val process = try {
                ProcessBuilder(command).start()
            } catch (e: java.io.IOException) {
                return@withContext ProcessResult(-1, "", e.message.orEmpty())
            }
            try {
                coroutineScope {
                    process.outputStream.close()
                    val out = async { process.inputStream.bufferedReader().readText() }
                    val err = async { process.errorStream.bufferedReader().readText() }
                    if (!process.waitFor(timeoutMillis, TimeUnit.MILLISECONDS)) {
                        process.destroyForcibly()
                        ProcessResult(-1, out.await(), "Timed out after ${timeoutMillis}ms")
                    } else {
                        ProcessResult(process.exitValue(), out.await(), err.await())
                    }
                }
            } finally {
                if (process.isAlive) process.destroyForcibly()
            }
        }
}
