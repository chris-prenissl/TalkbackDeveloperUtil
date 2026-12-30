package de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol

object TalkbackLogFormatter {
    private const val NOTHING_SPOKEN = "(nothing spoken)"
    private const val LINE_SEPARATOR = " / "

    fun format(history: List<SpokenItem>): String =
        history.asReversed().joinToString(separator = "\n", postfix = "\n") { it.toLine() }

    private fun SpokenItem.toLine(): String {
        val spoken = if (lines.isEmpty()) NOTHING_SPOKEN else lines.joinToString(LINE_SEPARATOR)
        val focused = focusedNode?.let { " | ${it.title} | ${it.details}" }.orEmpty()
        return "$at | ${command.wireName} | $spoken$focused"
    }
}
