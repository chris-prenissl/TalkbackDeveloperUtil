package de.christophprenissl.talkbackdeveloperutil.mcp

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackEventType
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.GetDevices
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.GetFocusedNode
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.GetScreenReport
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.PerformTalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.ReadTalkbackEvents
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.TakeScreenshot
import io.modelcontextprotocol.kotlin.sdk.types.CallToolResult
import io.modelcontextprotocol.kotlin.sdk.types.ImageContent
import io.modelcontextprotocol.kotlin.sdk.types.TextContent
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.serialization.json.JsonArray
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
    private val getScreenReport: GetScreenReport,
    private val takeScreenshot: TakeScreenshot,
) {
    companion object {
        const val DEFAULT_EVENT_LIMIT = 100
        private const val PNG_MIME_TYPE = "image/png"
    }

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
            is Outcome.Success -> text(ResultText.of(outcome.value))
        }
    }

    suspend fun readEvents(arguments: JsonObject?): CallToolResult {
        val typeNames = arguments.strings("types")
        val types = typeNames.map { name ->
            TalkbackEventType.fromWireName(name)
                ?: return failure("Unknown type $name. Available: ${TalkbackEventType.entries.joinToString { it.wireName }}")
        }
        val outcome = readEvents(
            serial = arguments.string("serial"),
            clear = arguments.boolean("clear") == true,
            types = types.ifEmpty { TalkbackEventType.entries }.toSet(),
            limit = arguments.int("limit") ?: DEFAULT_EVENT_LIMIT,
        )
        return when (outcome) {
            is Outcome.Failure -> failure(outcome.message)
            is Outcome.Success -> text(ResultText.of(outcome.value))
        }
    }

    suspend fun screen(arguments: JsonObject?): CallToolResult =
        when (val outcome = getScreenReport(arguments.string("serial"))) {
            is Outcome.Failure -> failure(outcome.message)
            is Outcome.Success -> text(ResultText.of(outcome.value))
        }

    suspend fun screenshot(arguments: JsonObject?): CallToolResult =
        when (val outcome = takeScreenshot(arguments.string("serial"))) {
            is Outcome.Failure -> failure(outcome.message)
            is Outcome.Success ->
                CallToolResult(content = listOf(ImageContent(data = outcome.value.pngBase64, mimeType = PNG_MIME_TYPE)))
        }

    suspend fun focusedElement(arguments: JsonObject?): CallToolResult {
        val ancestorDepth = arguments.int("ancestor_depth") ?: GetFocusedNode.DEFAULT_ANCESTOR_DEPTH
        return when (val outcome = getFocusedNode(arguments.string("serial"), ancestorDepth)) {
            is Outcome.Failure -> failure(outcome.message)
            is Outcome.Success -> text(outcome.value?.let { "focused: ${ResultText.of(it)}" } ?: "Nothing has focus.")
        }
    }

    private fun text(message: String) = CallToolResult(content = listOf(TextContent(message)))

    private fun failure(message: String) = CallToolResult(content = listOf(TextContent(message)), isError = true)

    private fun JsonObject?.string(key: String): String? = this?.get(key)?.jsonPrimitive?.contentOrNull

    private fun JsonObject?.strings(key: String): List<String> =
        (this?.get(key) as? JsonArray)?.mapNotNull { it.jsonPrimitive.contentOrNull }.orEmpty()

    private fun JsonObject?.int(key: String): Int? = this?.get(key)?.jsonPrimitive?.intOrNull

    private fun JsonObject?.long(key: String): Long? = this?.get(key)?.jsonPrimitive?.longOrNull

    private fun JsonObject?.boolean(key: String): Boolean? = this?.get(key)?.jsonPrimitive?.booleanOrNull
}
