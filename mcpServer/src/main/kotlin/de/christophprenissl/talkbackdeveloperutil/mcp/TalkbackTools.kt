package de.christophprenissl.talkbackdeveloperutil.mcp

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackEvent
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.GetDevices
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.PerformTalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.ReadTalkbackEvents
import io.modelcontextprotocol.kotlin.sdk.types.CallToolResult
import io.modelcontextprotocol.kotlin.sdk.types.TextContent
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlin.time.Duration.Companion.milliseconds

class TalkbackTools(
    private val getDevices: GetDevices,
    private val performCommand: PerformTalkbackCommand,
    private val readEvents: ReadTalkbackEvents,
) {

    suspend fun listDevices(): CallToolResult {
        val devices = getDevices()
        if (devices.isEmpty()) return text("No adb devices found.")
        return text(devices.joinToString("\n") { "${it.serial}\t${it.state}\t${it.model.orEmpty()}" })
    }

    suspend fun sendCommand(arguments: JsonObject?): CallToolResult {
        val commandName = arguments.string("command")
            ?: return failure("Missing argument: command")
        val command = TalkbackCommand.fromWireName(commandName)
            ?: return failure("Unknown command $commandName. Available: ${TalkbackCommand.entries.joinToString { it.wireName }}")
        val timeout = arguments.long("wait_ms")?.milliseconds ?: PerformTalkbackCommand.DEFAULT_SPEECH_TIMEOUT
        return when (val outcome = performCommand(command, arguments.string("serial"), timeout)) {
            is Outcome.Failure -> failure(outcome.message)
            is Outcome.Success -> text(
                if (outcome.value.isEmpty()) "ok, nothing spoken"
                else "ok, spoken:\n" + outcome.value.joinToString("\n") { "- $it" }
            )
        }
    }

    suspend fun readEvents(arguments: JsonObject?): CallToolResult =
        when (val outcome = readEvents(arguments.string("serial"), arguments.boolean("clear") == true)) {
            is Outcome.Failure -> failure(outcome.message)
            is Outcome.Success -> text(
                if (outcome.value.isEmpty()) "No events."
                else outcome.value.joinToString("\n", transform = ::describe)
            )
        }

    private fun describe(event: TalkbackEvent): String = when (event) {
        is TalkbackEvent.Speech -> "speech: ${event.text}"
        is TalkbackEvent.CommandHandled -> "command: ${event.name}"
        is TalkbackEvent.CommandRejected -> "rejected: ${event.name}"
    }

    private fun text(message: String) = CallToolResult(content = listOf(TextContent(message)))

    private fun failure(message: String) = CallToolResult(content = listOf(TextContent(message)), isError = true)

    private fun JsonObject?.string(key: String): String? = this?.get(key)?.jsonPrimitive?.contentOrNull

    private fun JsonObject?.long(key: String): Long? = this?.get(key)?.jsonPrimitive?.longOrNull

    private fun JsonObject?.boolean(key: String): Boolean? = this?.get(key)?.jsonPrimitive?.booleanOrNull
}
