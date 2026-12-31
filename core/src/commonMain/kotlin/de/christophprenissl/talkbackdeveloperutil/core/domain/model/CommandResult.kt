package de.christophprenissl.talkbackdeveloperutil.core.domain.model

data class CommandResult(
    val spoken: List<String> = emptyList(),
    val focusedNode: FocusedNode? = null,
    val performed: Boolean? = null,
)
