package de.christophprenissl.talkbackdeveloperutil.core.remote

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

sealed interface RemoteEvent {
    data class Speech(val text: String) : RemoteEvent
    data class CommandHandled(val name: String) : RemoteEvent
    data class CommandRejected(val name: String) : RemoteEvent
}

object RemoteEventParser {
    fun parseLogcat(output: String): List<RemoteEvent> =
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

    private fun toEvent(json: JsonObject): RemoteEvent? {
        val kind = json["event"]?.jsonPrimitive?.content
        return when (kind) {
            "speech" -> json["text"]?.jsonPrimitive?.content?.let(RemoteEvent::Speech)
            "command" -> json["name"]?.jsonPrimitive?.content?.let(RemoteEvent::CommandHandled)
            "rejected" -> json["name"]?.jsonPrimitive?.content?.let(RemoteEvent::CommandRejected)
            else -> null
        }
    }
}
