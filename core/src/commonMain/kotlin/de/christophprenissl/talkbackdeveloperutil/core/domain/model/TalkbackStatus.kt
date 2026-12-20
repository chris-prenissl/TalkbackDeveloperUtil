package de.christophprenissl.talkbackdeveloperutil.core.domain.model

data class TalkbackStatus(
    val developerTalkbackInstalled: Boolean,
    val developerTalkbackEnabled: Boolean,
    val stockEnabled: Boolean,
    val speechMuted: Boolean = false,
)
