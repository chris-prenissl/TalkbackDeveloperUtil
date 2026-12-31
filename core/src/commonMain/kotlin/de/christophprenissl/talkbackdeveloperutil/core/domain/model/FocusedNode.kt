package de.christophprenissl.talkbackdeveloperutil.core.domain.model

data class FocusedNode(
    val packageName: String? = null,
    val className: String? = null,
    val resourceId: String? = null,
    val ancestorIds: List<String> = emptyList(),
    val text: String? = null,
    val contentDescription: String? = null,
    val stateDescription: String? = null,
    val roleDescription: String? = null,
    val hint: String? = null,
    val bounds: NodeBounds? = null,
    val isClickable: Boolean = false,
    val isPassword: Boolean = false,
    val isHeading: Boolean = false,
    val isEnabled: Boolean = true,
    val checkedState: CheckedState? = null,
    val descendantText: String? = null,
    val liveRegion: String? = null,
    val isSelected: Boolean = false,
    val isAccessibilityFocused: Boolean = false,
    val hasClickableAncestor: Boolean = false,
    val actions: List<String> = emptyList(),
) {
    val simpleClassName: String? get() = className?.substringAfterLast('.')

    val label: String?
        get() = listOf(contentDescription, text, descendantText).firstOrNull { !it.isNullOrBlank() }

    val attributes: List<NodeAttribute>
        get() = listOfNotNull(
            attribute("id", resourceId),
            attribute("ancestorIds", ancestorIds.joinToString(" < ").ifEmpty { null }),
            attribute("text", text),
            attribute("contentDescription", contentDescription),
            attribute("descendantText", descendantText),
            attribute("stateDescription", stateDescription),
            attribute("roleDescription", roleDescription),
            attribute("hint", hint),
            attribute("checked", checkedState?.label),
            attribute("selected", isSelected),
            attribute("clickable", isClickable.toString()),
            attribute("clickableAncestor", hasClickableAncestor),
            attribute("actions", actions.joinToString(", ").ifEmpty { null }),
            attribute("liveRegion", liveRegion),
            attribute("isPassword", isPassword.toString()),
            attribute("heading", isHeading.toString()),
            attribute("enabled", isEnabled.toString()),
            attribute("bounds", bounds?.toString()),
            attribute("package", packageName),
        )

    private fun attribute(name: String, isSet: Boolean): NodeAttribute? =
        if (isSet) NodeAttribute(name, "true") else null

    private fun attribute(name: String, value: String?): NodeAttribute? =
        value?.let { NodeAttribute(name, it.replace("\n", "\\n")) }
}

data class NodeAttribute(val name: String, val value: String)

data class NodeBounds(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width: Int get() = right - left
    val height: Int get() = bottom - top

    override fun toString(): String = "[$left,$top][$right,$bottom]"
}
