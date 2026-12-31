package de.christophprenissl.talkbackdeveloperutil.mcp

import de.christophprenissl.talkbackdeveloperutil.core.domain.model.CheckedNode
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.CommandEffect
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.CommandResult
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.FocusedNode
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.LoggedEvent
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.ScreenIssue
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.ScreenReport
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackEvent

object ResultText {
    private const val NO_LABEL = "(no label)"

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

    fun of(report: ScreenReport): String {
        if (report.nodes.isEmpty()) return "TalkBack finds no element to focus on this screen."
        val lines = report.nodes.mapIndexed { index, checked -> "${index + 1}. ${of(checked)}" }
        val issueCount = report.nodes.sumOf { it.issues.size }
        val more = if (report.canScrollForward) ", more content after scrolling" else ""
        return (listOf("${report.nodes.size} elements, $issueCount possible issues$more") + lines).joinToString("\n")
    }

    private fun of(checked: CheckedNode): String {
        val focus = if (checked.node.isAccessibilityFocused) "[focused] " else ""
        val issues = if (checked.issues.isEmpty()) "" else checked.issues.joinToString(prefix = "\n   ! ", transform = ::of)
        val label = (checked.node.label ?: NO_LABEL).replace("\n", "\\n")
        return "$focus$label | ${of(checked.node)}$issues"
    }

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

    private fun of(issue: ScreenIssue): String = when (issue) {
        ScreenIssue.MissingLabel -> "no label"
        ScreenIssue.SmallTarget -> "target smaller than 48 dp"
        ScreenIssue.DuplicateLabel -> "same label as another control"
    }
}
