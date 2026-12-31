package de.christophprenissl.talkbackdeveloperutil.mcp

import de.christophprenissl.talkbackdeveloperutil.core.domain.model.CommandResult
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.FocusedNode
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackEvent

object ResultText {
    fun of(result: CommandResult): String {
        val spoken = if (result.spoken.isEmpty()) "ok, nothing spoken"
        else "ok, spoken:\n" + result.spoken.joinToString("\n") { "- $it" }
        val focused = result.focusedNode?.let { "\nfocused: ${of(it)}" }.orEmpty()
        return spoken + focused
    }

    fun of(node: FocusedNode): String =
        (listOf(node.simpleClassName ?: "unknown") + node.attributes.map { "${it.name}=\"${it.value}\"" }).joinToString(" ")

    fun of(events: List<TalkbackEvent>): String =
        if (events.isEmpty()) "No events."
        else events.joinToString("\n") { of(it) }

    private fun of(event: TalkbackEvent): String = when (event) {
        is TalkbackEvent.Speech -> "speech: ${event.text}"
        is TalkbackEvent.Focus -> "focus: ${of(event.node)}"
        is TalkbackEvent.CommandHandled -> "command: ${event.name}"
        is TalkbackEvent.CommandRejected -> "rejected: ${event.name}"
    }
}
