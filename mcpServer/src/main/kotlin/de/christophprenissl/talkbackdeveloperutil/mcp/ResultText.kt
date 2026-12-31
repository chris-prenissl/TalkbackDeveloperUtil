package de.christophprenissl.talkbackdeveloperutil.mcp

import de.christophprenissl.talkbackdeveloperutil.core.domain.model.CommandEffect
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.CommandResult
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.FocusedNode
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.LoggedEvent
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackEvent

object ResultText {
    fun of(result: CommandResult): String = listOfNotNull(
        summaryOf(result),
        result.effects.takeIf { it.isNotEmpty() }?.joinToString(prefix = "effects: ", transform = ::of),
        result.spoken.takeIf { it.isNotEmpty() }?.joinToString("\n", prefix = "spoken:\n") { "- $it" },
        result.hints.takeIf { it.isNotEmpty() }?.joinToString("\n", prefix = "hints:\n") { "- $it" },
        result.focusedNode?.let { "focused: ${of(it)}" },
    ).joinToString("\n")

    fun of(node: FocusedNode): String =
        (listOf(node.simpleClassName ?: "unknown") + node.attributes.map { "${it.name}=\"${it.value}\"" }).joinToString(" ")

    fun of(events: List<LoggedEvent>): String =
        if (events.isEmpty()) "No events."
        else events.joinToString("\n") { listOfNotNull(it.time, of(it.event)).joinToString(" ") }

    private fun summaryOf(result: CommandResult): String {
        val status = when (result.performed) {
            true -> "performed"
            false -> "not performed"
            null -> "sent"
        }
        val speech = if (result.spoken.isEmpty()) ", nothing spoken" else ""
        val hasReaction = result.effects.isNotEmpty() || result.focusedNode != null || result.spoken.isNotEmpty()
        return status + speech + if (hasReaction) "" else ", no effect observed"
    }

    private fun of(effect: CommandEffect): String = when (effect) {
        CommandEffect.Clicked -> "clicked"
        is CommandEffect.Scrolled ->
            effect.position?.let { "scrolled to items ${it.firstItem}-${it.lastItem} of ${it.itemCount}" } ?: "scrolled"
        is CommandEffect.WindowChanged -> "window changed \"${effect.title}\""
    }

    private fun of(event: TalkbackEvent): String = when (event) {
        is TalkbackEvent.Speech -> if (event.isHint) "hint: ${event.text}" else "speech: ${event.text}"
        is TalkbackEvent.Focus -> "focus: ${of(event.node)}"
        is TalkbackEvent.CommandStarted -> "started: ${event.name}"
        is TalkbackEvent.CommandHandled -> "command: ${event.name}" + if (event.performed == false) " (not performed)" else ""
        is TalkbackEvent.CommandRejected -> "rejected: ${event.name}"
        is TalkbackEvent.EffectObserved -> "effect: ${of(event.effect)}"
    }
}
