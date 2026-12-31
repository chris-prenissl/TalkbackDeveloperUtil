package de.christophprenissl.talkbackdeveloperutil.mcp

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.CommandResult
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.FocusedNode
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackEvent
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.GetDevices
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.GetFocusedNode
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.PerformTalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.ReadTalkbackEvents
import io.modelcontextprotocol.kotlin.sdk.types.CallToolResult
import io.modelcontextprotocol.kotlin.sdk.types.TextContent
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

class TalkbackTools(
    private val getDevices: GetDevices,
    private val performCommand: PerformTalkbackCommand,
    private val readEvents: ReadTalkbackEvents,
    private val getFocusedNode: GetFocusedNode,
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
            is Outcome.Success -> text(describe(outcome.value))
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

    suspend fun focusedElement(arguments: JsonObject?): CallToolResult {
        val ancestorDepth = arguments.int("ancestor_depth") ?: GetFocusedNode.DEFAULT_ANCESTOR_DEPTH
        return when (val outcome = getFocusedNode(arguments.string("serial"), ancestorDepth)) {
            is Outcome.Failure -> failure(outcome.message)
            is Outcome.Success -> text(outcome.value?.let { "focused: ${describe(it)}" } ?: "Nothing has focus.")
        }
    }

    private fun describe(result: CommandResult): String {
        val spoken = if (result.spoken.isEmpty()) "ok, nothing spoken"
        else "ok, spoken:\n" + result.spoken.joinToString("\n") { "- $it" }
        val focused = result.focusedNode?.let { "\nfocused: ${describe(it)}" }.orEmpty()
        return spoken + focused
    }

    private fun describe(node: FocusedNode): String =
        (listOf(node.simpleClassName ?: "unknown") + node.attributes.map { "${it.name}=\"${it.value}\"" }).joinToString(" ")

    private fun describe(event: TalkbackEvent): String = when (event) {
        is TalkbackEvent.Speech -> "speech: ${event.text}"
        is TalkbackEvent.Focus -> "focus: ${describe(event.node)}"
        is TalkbackEvent.CommandHandled -> "command: ${event.name}"
        is TalkbackEvent.CommandRejected -> "rejected: ${event.name}"
    }

    private fun text(message: String) = CallToolResult(content = listOf(TextContent(message)))

    private fun failure(message: String) = CallToolResult(content = listOf(TextContent(message)), isError = true)

    private fun JsonObject?.string(key: String): String? = this?.get(key)?.jsonPrimitive?.contentOrNull

    private fun JsonObject?.int(key: String): Int? = this?.get(key)?.jsonPrimitive?.intOrNull

    private fun JsonObject?.long(key: String): Long? = this?.get(key)?.jsonPrimitive?.longOrNull

    private fun JsonObject?.boolean(key: String): Boolean? = this?.get(key)?.jsonPrimitive?.booleanOrNull
}
