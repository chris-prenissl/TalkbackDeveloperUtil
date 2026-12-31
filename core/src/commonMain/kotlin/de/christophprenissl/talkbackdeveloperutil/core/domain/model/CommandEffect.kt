package de.christophprenissl.talkbackdeveloperutil.core.domain.model

sealed interface CommandEffect {
    data object Clicked : CommandEffect
    data class Scrolled(val position: ScrollPosition? = null) : CommandEffect
    data class WindowChanged(val title: String) : CommandEffect
}

data class ScrollPosition(val firstItem: Int, val lastItem: Int, val itemCount: Int)

fun List<CommandEffect>.withLatestScrollOnly(): List<CommandEffect> {
    val latestScroll = lastOrNull { it is CommandEffect.Scrolled }
    return filter { it !is CommandEffect.Scrolled || it === latestScroll }.distinct()
}
