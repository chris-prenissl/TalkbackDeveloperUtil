package de.christophprenissl.talkbackdeveloperutil.core.data.talkback

import de.christophprenissl.talkbackdeveloperutil.core.domain.model.ScreenSnapshot
import kotlinx.serialization.Serializable

@Serializable
internal data class ScreenSnapshotDto(
    val density: Float,
    val bounds: List<Int> = emptyList(),
    val canScrollForward: Boolean = false,
    val nodes: List<FocusedNodeDto> = emptyList(),
) {
    fun toDomain() = ScreenSnapshot(
        nodes = nodes.map { it.toDomain() },
        density = density,
        bounds = bounds.toNodeBounds(),
        canScrollForward = canScrollForward,
    )
}
