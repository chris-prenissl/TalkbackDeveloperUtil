package de.christophprenissl.talkbackdeveloperutil.mcp

import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackEventType
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.GetFocusedNode
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.PerformTalkbackCommand
import io.modelcontextprotocol.kotlin.sdk.server.Server
import io.modelcontextprotocol.kotlin.sdk.server.ServerOptions
import io.modelcontextprotocol.kotlin.sdk.types.CallToolResult
import io.modelcontextprotocol.kotlin.sdk.types.GetPromptResult
import io.modelcontextprotocol.kotlin.sdk.types.Implementation
import io.modelcontextprotocol.kotlin.sdk.types.PromptMessage
import io.modelcontextprotocol.kotlin.sdk.types.Role
import io.modelcontextprotocol.kotlin.sdk.types.ServerCapabilities
import io.modelcontextprotocol.kotlin.sdk.types.TextContent
import io.modelcontextprotocol.kotlin.sdk.types.ToolAnnotations
import io.modelcontextprotocol.kotlin.sdk.types.ToolSchema
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

fun createTalkbackServer(tools: TalkbackTools): Server {
    val server = Server(
        Implementation(name = "talkback-developer-util", version = "1.0.0"),
        ServerOptions(
            capabilities = ServerCapabilities(
                tools = ServerCapabilities.Tools(listChanged = false),
                prompts = ServerCapabilities.Prompts(listChanged = false),
            ),
        ),
        HelpGuide.INSTRUCTIONS,
    )
    server.addTool(
        name = HelpGuide.TOOL_NAME,
        description = "How to use this TalkBack server: the tools, the command names, a typical walk through a screen and what to do when nothing happens. Call it first when unsure.",
        inputSchema = ToolSchema(properties = buildJsonObject {}),
        toolAnnotations = ToolAnnotations(readOnlyHint = true),
    ) { CallToolResult(content = listOf(TextContent(HelpGuide.text))) }
    server.addPrompt(
        name = HelpGuide.PROMPT_NAME,
        description = "Explains how to use the TalkBack tools and walk a screen.",
    ) {
        GetPromptResult(messages = listOf(PromptMessage(Role.User, TextContent(HelpGuide.text))))
    }
    server.addTool(
        name = "list_devices",
        description = "List adb devices and emulators with their state and model.",
        inputSchema = ToolSchema(properties = buildJsonObject {}),
        toolAnnotations = ToolAnnotations(readOnlyHint = true),
    ) { tools.listDevices() }
    server.addTool(
        name = "talkback_command",
        description = "Perform a TalkBack screen reader action on the device, like the matching gesture, " +
            "and return whether TalkBack performed it, the observed effects (clicked, scrolled, window changed), what it speaks in response, " +
            "and the focused element (class, id, label, state, bounds). performed alone does not prove that the app reacted, check the effects. Scroll commands are named by finger direction: " +
            "scroll_up moves the list forward, scroll_down back toward the top.",
        inputSchema = ToolSchema(
            properties = buildJsonObject {
                putJsonObject("command") {
                    put("type", "string")
                    put("description", "The TalkBack action to perform.")
                    put("enum", JsonArray(TalkbackCommand.entries.map { JsonPrimitive(it.wireName) }))
                }
                serialProperty()
                putJsonObject("wait_ms") {
                    put("type", "integer")
                    put("description", "Longest time to wait for speech after the command, default ${PerformTalkbackCommand.DEFAULT_SPEECH_TIMEOUT.inWholeMilliseconds}. Returns earlier once speech has settled.")
                }
            },
            required = listOf("command"),
        ),
    ) { request -> tools.sendCommand(request.arguments) }
    server.addTool(
        name = "talkback_focused_element",
        description = "Describe the element that has TalkBack focus now, with the ids of the elements around it. " +
            "Use it with a higher ancestor_depth when the focused line of talkback_command holds no id that leads to the source.",
        inputSchema = ToolSchema(
            properties = buildJsonObject {
                serialProperty()
                putJsonObject("ancestor_depth") {
                    put("type", "integer")
                    put("description", "How many levels of parents to search for ids, default ${GetFocusedNode.DEFAULT_ANCESTOR_DEPTH}, at most ${GetFocusedNode.MAX_ANCESTOR_DEPTH}.")
                }
            },
        ),
        toolAnnotations = ToolAnnotations(readOnlyHint = true),
    ) { request -> tools.focusedElement(request.arguments) }
    server.addTool(
        name = "talkback_screen",
        description = "List every element TalkBack can focus in the active window, in focus order, without moving focus. " +
            "Marks possible issues: missing label, target below 48 dp, duplicate label. " +
            "Holds only what is loaded on screen and not what TalkBack really speaks, use next for that.",
        inputSchema = ToolSchema(properties = buildJsonObject { serialProperty() }),
        toolAnnotations = ToolAnnotations(readOnlyHint = true),
    ) { request -> tools.screen(request.arguments) }
    server.addTool(
        name = "talkback_screenshot",
        description = "Take a screenshot of the device, to compare the visual layout with the focus order and labels.",
        inputSchema = ToolSchema(properties = buildJsonObject { serialProperty() }),
        toolAnnotations = ToolAnnotations(readOnlyHint = true),
    ) { request -> tools.screenshot(request.arguments) }
    server.addTool(
        name = "talkback_events",
        description = "Read the buffered TalkBack output with timestamps: speech, hints, focused elements, commands and effects, oldest first. " +
            "Speech carries no app name, only focus does.",
        inputSchema = ToolSchema(
            properties = buildJsonObject {
                serialProperty()
                putJsonObject("clear") {
                    put("type", "boolean")
                    put("description", "After reading, hide everything read so far from later calls. The device log itself is kept.")
                }
                putJsonObject("types") {
                    put("type", "array")
                    put("description", "Only these kinds of events, default all.")
                    putJsonObject("items") {
                        put("type", "string")
                        put("enum", JsonArray(TalkbackEventType.entries.map { JsonPrimitive(it.wireName) }))
                    }
                }
                putJsonObject("limit") {
                    put("type", "integer")
                    put("description", "Return only the newest events, default ${TalkbackTools.DEFAULT_EVENT_LIMIT}.")
                }
            },
        ),
    ) { request -> tools.readEvents(request.arguments) }
    return server
}

private fun kotlinx.serialization.json.JsonObjectBuilder.serialProperty() {
    putJsonObject("serial") {
        put("type", "string")
        put("description", "adb serial; optional when exactly one device is connected.")
    }
}
