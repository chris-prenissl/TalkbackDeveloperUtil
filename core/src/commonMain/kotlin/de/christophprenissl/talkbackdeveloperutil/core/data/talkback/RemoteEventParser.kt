package de.christophprenissl.talkbackdeveloperutil.core.data.talkback

import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackEvent
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

object RemoteEventParser {
    fun parseLogcat(output: String): List<TalkbackEvent> =
        output.lineSequence()
            .mapNotNull(::jsonObjectIn)
            .mapNotNull(::toEvent)
            .toList()

    private fun jsonObjectIn(line: String): JsonObject? {
        val start = line.indexOf('{')
        if (start < 0) return null
        return try {
            Json.parseToJsonElement(line.substring(start)).jsonObject
        } catch (_: SerializationException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    private fun toEvent(json: JsonObject): TalkbackEvent? {
        val kind = json["event"]?.jsonPrimitive?.content
        return when (kind) {
            "speech" -> json["text"]?.jsonPrimitive?.content?.let(TalkbackEvent::Speech)
            "command" -> json["name"]?.jsonPrimitive?.content?.let(TalkbackEvent::CommandHandled)
            "rejected" -> json["name"]?.jsonPrimitive?.content?.let(TalkbackEvent::CommandRejected)
            else -> null
        }
    }
}
