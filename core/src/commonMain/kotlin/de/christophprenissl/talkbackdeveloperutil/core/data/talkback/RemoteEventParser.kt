package de.christophprenissl.talkbackdeveloperutil.core.data.talkback

import de.christophprenissl.talkbackdeveloperutil.core.domain.model.CommandEffect
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.FocusedNode
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.LoggedEvent
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.ScreenSnapshot
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.ScrollPosition
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackEvent
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

object RemoteEventParser {
    private val format = Json { ignoreUnknownKeys = true }
    private val LOG_TIME = Regex("""^\d\d-\d\d (\d\d:\d\d:\d\d\.\d{3})""")
    private val QUERY_NAMES = setOf(TalkbackRemote.SPEECH_STATE, TalkbackRemote.FOCUSED_NODE)

    fun parseLogcat(output: String): List<TalkbackEvent> = parseLog(output).map { it.event }

    fun parseLog(output: String): List<LoggedEvent> =
        output.lineSequence()
            .mapNotNull { line ->
                decode(line) { it.toEvent() }?.let { LoggedEvent(it, LOG_TIME.find(line)?.groupValues?.get(1)) }
            }
            .toList()

    fun parseNode(json: String): FocusedNode? = decode(json) { it.toFocusedNodeDomain() }

    fun parseScreen(json: String): ScreenSnapshot? =
        decode(json) { format.decodeFromJsonElement<ScreenSnapshotDto>(it).toDomain() }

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
        when (content("event")) {
            "speech" -> content("text")?.let { TalkbackEvent.Speech(it, isHint = boolean("hint") == true) }
            "focus" -> TalkbackEvent.Focus(toFocusedNodeDomain())
            "started" -> content("name")?.let(TalkbackEvent::CommandStarted)
            "command" -> content("name")?.takeUnless { it in QUERY_NAMES }
                ?.let { TalkbackEvent.CommandHandled(it, boolean("performed")) }
            "rejected" -> content("name")?.let(TalkbackEvent::CommandRejected)
            "clicked" -> TalkbackEvent.EffectObserved(CommandEffect.Clicked)
            "scrolled" -> TalkbackEvent.EffectObserved(CommandEffect.Scrolled(scrollPosition()))
            "window" -> TalkbackEvent.EffectObserved(CommandEffect.WindowChanged(content("title").orEmpty()))
            else -> null
        }

    private fun JsonObject.scrollPosition(): ScrollPosition? {
        val from = int("from") ?: return null
        val to = int("to") ?: return null
        val count = int("count") ?: return null
        return ScrollPosition(firstItem = from + 1, lastItem = to + 1, itemCount = count)
    }

    private fun JsonObject.toFocusedNodeDomain(): FocusedNode =
        format.decodeFromJsonElement<FocusedNodeDto>(this).toDomain()

    private fun JsonObject.content(key: String): String? = this[key]?.jsonPrimitive?.content

    private fun JsonObject.boolean(key: String): Boolean? = this[key]?.jsonPrimitive?.booleanOrNull

    private fun JsonObject.int(key: String): Int? = this[key]?.jsonPrimitive?.intOrNull
}
