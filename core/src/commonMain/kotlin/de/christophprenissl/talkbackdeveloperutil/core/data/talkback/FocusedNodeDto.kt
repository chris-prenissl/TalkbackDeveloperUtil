package de.christophprenissl.talkbackdeveloperutil.core.data.talkback

import de.christophprenissl.talkbackdeveloperutil.core.domain.model.CheckedState
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.FocusedNode
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.NodeBounds
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class FocusedNodeDto(
    @SerialName("package") val packageName: String? = null,
    @SerialName("class") val className: String? = null,
    val resourceId: String? = null,
    val ancestorIds: List<String> = emptyList(),
    val text: String? = null,
    val contentDescription: String? = null,
    val stateDescription: String? = null,
    val roleDescription: String? = null,
    val hint: String? = null,
    val bounds: List<Int> = emptyList(),
    val clickable: Boolean = false,
    val isPassword: Boolean = false,
    val heading: Boolean = false,
    val enabled: Boolean = true,
    val checked: Int? = null,
    val descendantText: String? = null,
    val liveRegion: String? = null,
    val selected: Boolean = false,
    val accessibilityFocused: Boolean = false,
    val clickableAncestor: Boolean = false,
    val actions: List<String> = emptyList(),
) {
    fun toDomain() = FocusedNode(
        packageName = packageName,
        className = className,
        resourceId = resourceId,
        ancestorIds = ancestorIds,
        text = text,
        contentDescription = contentDescription,
        stateDescription = stateDescription,
        roleDescription = roleDescription,
        hint = hint,
        bounds = nodeBounds(),
        isClickable = clickable,
        isPassword = isPassword,
        isHeading = heading,
        isEnabled = enabled,
        checkedState = checked?.let(CheckedState::fromWireValue),
        descendantText = descendantText,
        liveRegion = liveRegion,
        isSelected = selected,
        isAccessibilityFocused = accessibilityFocused,
        hasClickableAncestor = clickableAncestor,
        actions = actions,
    )

    private fun nodeBounds(): NodeBounds? =
        if (bounds.size == 4) NodeBounds(bounds[0], bounds[1], bounds[2], bounds[3]) else null
}
