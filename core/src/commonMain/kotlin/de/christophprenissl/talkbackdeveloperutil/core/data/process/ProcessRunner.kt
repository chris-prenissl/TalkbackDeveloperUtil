package de.christophprenissl.talkbackdeveloperutil.core.data.process

data class ProcessResult(val exitCode: Int, val stdout: String, val stderr: String) {
    val isSuccess: Boolean get() = exitCode == 0
}

interface ProcessRunner {
    suspend fun run(command: List<String>, timeoutMillis: Long = 10_000): ProcessResult
}
