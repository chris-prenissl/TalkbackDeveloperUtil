package de.christophprenissl.talkbackdeveloperutil.mcp

import de.christophprenissl.talkbackdeveloperutil.core.CommandResult
import de.christophprenissl.talkbackdeveloperutil.core.ProcessRunner
import de.christophprenissl.talkbackdeveloperutil.core.adb.AdbClient
import de.christophprenissl.talkbackdeveloperutil.core.adb.DeviceSelection
import de.christophprenissl.talkbackdeveloperutil.core.adb.DeviceSelector
import de.christophprenissl.talkbackdeveloperutil.core.remote.RemoteEvent
import de.christophprenissl.talkbackdeveloperutil.core.remote.TalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.core.remote.TalkbackRemote
import io.modelcontextprotocol.kotlin.sdk.types.CallToolResult
import io.modelcontextprotocol.kotlin.sdk.types.TextContent
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlin.time.Duration.Companion.milliseconds

class TalkbackTools(runner: ProcessRunner, adbPath: String) {
    private val adb = AdbClient(runner, adbPath)

    suspend fun listDevices(): CallToolResult {
        val devices = adb.devices()
        if (devices.isEmpty()) return text("No adb devices found.")
        return text(devices.joinToString("\n") { "${it.serial}\t${it.state}\t${it.details["model"].orEmpty()}" })
    }

    suspend fun sendCommand(arguments: JsonObject?): CallToolResult {
        val commandName = arguments.string("command")
            ?: return failure("Missing argument: command")
        val command = TalkbackCommand.fromWireName(commandName)
            ?: return failure("Unknown command $commandName. Available: ${TalkbackCommand.entries.joinToString { it.wireName }}")
        val remote = remoteFor(arguments.string("serial")).getOrElse { return failure(it.message.orEmpty()) }
        remote.clearEvents()
        val result = remote.send(command)
        if (result !is CommandResult.Success) return failure(describe(result))
        val timeout = (arguments.long("wait_ms") ?: DEFAULT_WAIT_MILLIS).milliseconds
        val spoken = remote.awaitSpeech(timeout).map { it.text.trim() }
        return text(
            if (spoken.isEmpty()) "ok, nothing spoken"
            else "ok, spoken:\n" + spoken.joinToString("\n") { "- $it" }
        )
    }

    suspend fun readEvents(arguments: JsonObject?): CallToolResult {
        val remote = remoteFor(arguments.string("serial")).getOrElse { return failure(it.message.orEmpty()) }
        val events = remote.events()
        if (arguments.boolean("clear") == true) remote.clearEvents()
        return text(if (events.isEmpty()) "No events." else events.joinToString("\n", transform = ::describe))
    }

    private suspend fun remoteFor(requestedSerial: String?): Result<TalkbackRemote> {
        val devices = adb.devices()
        return when (val selection = DeviceSelector.select(devices, requestedSerial)) {
            is DeviceSelection.Selected ->
                Result.success(TalkbackRemote(adb.forDevice(selection.serial)))
            is DeviceSelection.Unavailable -> Result.failure(IllegalStateException(selection.reason))
        }
    }

    private fun describe(result: CommandResult): String = when (result) {
        is CommandResult.Success -> result.detail.orEmpty()
        is CommandResult.Failure -> result.message
        is CommandResult.Unsupported -> result.reason
    }

    private fun describe(event: RemoteEvent): String = when (event) {
        is RemoteEvent.Speech -> "speech: ${event.text}"
        is RemoteEvent.CommandHandled -> "command: ${event.name}"
        is RemoteEvent.CommandRejected -> "rejected: ${event.name}"
    }

    private fun text(message: String) = CallToolResult(content = listOf(TextContent(message)))

    private fun failure(message: String) = CallToolResult(content = listOf(TextContent(message)), isError = true)

    private fun JsonObject?.string(key: String): String? = this?.get(key)?.jsonPrimitive?.contentOrNull

    private fun JsonObject?.long(key: String): Long? = this?.get(key)?.jsonPrimitive?.longOrNull

    private fun JsonObject?.boolean(key: String): Boolean? = this?.get(key)?.jsonPrimitive?.booleanOrNull

    companion object {
        const val DEFAULT_WAIT_MILLIS = 3000L
    }
}
