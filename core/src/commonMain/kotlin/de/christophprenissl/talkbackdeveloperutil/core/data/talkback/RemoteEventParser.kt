package de.christophprenissl.talkbackdeveloperutil.core.data.talkback

import de.christophprenissl.talkbackdeveloperutil.core.domain.model.FocusedNode
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackEvent
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

object RemoteEventParser {
    private val format = Json { ignoreUnknownKeys = true }

    fun parseLogcat(output: String): List<TalkbackEvent> =
        output.lineSequence()
            .mapNotNull { line -> decode(line) { it.toEvent() } }
            .toList()

    fun parseNode(json: String): FocusedNode? = decode(json) { it.toFocusedNodeDomain() }

    private fun <T> decode(line: String, transform: (JsonObject) -> T?): T? {
        val start = line.indexOf('{')
        if (start < 0) return null
        return try {
            transform(format.parseToJsonElement(line.substring(start)).jsonObject)
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    private fun JsonObject.toEvent(): TalkbackEvent? =
        when (this.content("event")) {
            "speech" -> this.content("text")?.let(TalkbackEvent::Speech)
            "focus" -> TalkbackEvent.Focus(this.toFocusedNodeDomain())
            "command" -> this.content("name")?.let(TalkbackEvent::CommandHandled)
            "rejected" -> this.content("name")?.let(TalkbackEvent::CommandRejected)
            else -> null
        }

    private fun JsonObject.toFocusedNodeDomain(): FocusedNode =
        format.decodeFromJsonElement<FocusedNodeDto>(this).toDomain()

    private fun JsonObject.content(key: String): String? = this[key]?.jsonPrimitive?.content
}
