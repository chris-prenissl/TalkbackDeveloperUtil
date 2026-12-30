package de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol

import de.christophprenissl.talkbackdeveloperutil.core.domain.model.FocusedNode

private const val UNKNOWN_CLASS = "Unknown element"
private const val SEPARATOR = " · "

internal fun FocusedNode.toItem() = FocusedNodeItem(
    title = listOfNotNull(simpleClassName ?: UNKNOWN_CLASS, resourceId ?: ancestorIds.firstOrNull()).joinToString(SEPARATOR),
    details = attributes.joinToString(SEPARATOR) { "${it.name}: ${it.value}" },
)
