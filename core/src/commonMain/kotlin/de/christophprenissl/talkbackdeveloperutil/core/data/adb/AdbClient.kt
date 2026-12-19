package de.christophprenissl.talkbackdeveloperutil.core.data.adb

import de.christophprenissl.talkbackdeveloperutil.core.data.process.ProcessResult
import de.christophprenissl.talkbackdeveloperutil.core.data.process.ProcessRunner

data class AdbDevice(val serial: String, val state: String, val details: Map<String, String>) {
    val isReady: Boolean get() = state == "device"
}

class AdbClient(
    private val runner: ProcessRunner,
    private val adbPath: String = "adb",
    val serial: String? = null,
) : ShellExecutor {
    companion object {
        fun parseDevices(output: String): List<AdbDevice> =
            output.lineSequence()
                .drop(1)
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("*") }
                .map { line ->
                    val parts = line.split(Regex("\\s+"))
                    val details = parts.drop(2)
                        .mapNotNull { token -> token.split(":", limit = 2).takeIf { it.size == 2 } }
                        .associate { it[0] to it[1] }
                    AdbDevice(serial = parts[0], state = parts.getOrElse(1) { "unknown" }, details = details)
                }
                .toList()
    }

    private fun base(): List<String> =
        buildList {
            add(adbPath)
            if (serial != null) {
                add("-s")
                add(serial)
            }
        }

    fun forDevice(deviceSerial: String): AdbClient = AdbClient(runner, adbPath, deviceSerial)

    override suspend fun shell(command: String, timeoutMillis: Long): ProcessResult =
        runner.run(base() + listOf("shell", command), timeoutMillis)

    suspend fun execute(vararg arguments: String, timeoutMillis: Long = 10_000): ProcessResult =
        runner.run(base() + arguments, timeoutMillis)

    suspend fun devices(): List<AdbDevice> {
        val result = runner.run(listOf(adbPath, "devices", "-l"))
        return if (result.isSuccess) parseDevices(result.stdout) else emptyList()
    }
}
