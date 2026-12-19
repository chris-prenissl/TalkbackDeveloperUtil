package de.christophprenissl.talkbackdeveloperutil.core.adb

import de.christophprenissl.talkbackdeveloperutil.core.ProcessResult
import de.christophprenissl.talkbackdeveloperutil.core.ProcessRunner

data class AdbDevice(val serial: String, val state: String, val details: Map<String, String>) {
    val isReady: Boolean get() = state == "device"
}

data class ScreenSize(val width: Int, val height: Int)

class AdbClient(
    private val runner: ProcessRunner,
    private val adbPath: String = "adb",
    val serial: String? = null,
) {
    private fun base(): List<String> =
        buildList {
            add(adbPath)
            if (serial != null) {
                add("-s")
                add(serial)
            }
        }

    fun forDevice(deviceSerial: String): AdbClient = AdbClient(runner, adbPath, deviceSerial)

    suspend fun shell(command: String, timeoutMillis: Long = 10_000): ProcessResult =
        runner.run(base() + listOf("shell", command), timeoutMillis)

    suspend fun execute(vararg arguments: String, timeoutMillis: Long = 10_000): ProcessResult =
        runner.run(base() + arguments, timeoutMillis)

    suspend fun devices(): List<AdbDevice> {
        val result = runner.run(listOf(adbPath, "devices", "-l"))
        return if (result.isSuccess) parseDevices(result.stdout) else emptyList()
    }

    suspend fun screenSize(): ScreenSize? {
        val result = shell("wm size")
        return if (result.isSuccess) parseScreenSize(result.stdout) else null
    }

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

        fun parseScreenSize(output: String): ScreenSize? =
            Regex("(\\d+)x(\\d+)").findAll(output).lastOrNull()?.let {
                ScreenSize(it.groupValues[1].toInt(), it.groupValues[2].toInt())
            }
    }
}
