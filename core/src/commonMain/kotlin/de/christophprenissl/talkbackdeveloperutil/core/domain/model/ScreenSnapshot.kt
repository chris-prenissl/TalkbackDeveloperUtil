package de.christophprenissl.talkbackdeveloperutil.core.domain.model

data class ScreenSnapshot(
    val nodes: List<FocusedNode>,
    val density: Float,
    val bounds: NodeBounds? = null,
    val canScrollForward: Boolean = false,
)
