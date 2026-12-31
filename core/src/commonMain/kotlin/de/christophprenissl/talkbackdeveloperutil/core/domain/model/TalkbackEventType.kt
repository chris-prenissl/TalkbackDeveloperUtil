package de.christophprenissl.talkbackdeveloperutil.core.domain.model

enum class TalkbackEventType(val wireName: String) {
    Speech("speech"),
    Hint("hint"),
    Focus("focus"),
    Command("command"),
    Effect("effect");

    companion object {
        fun fromWireName(wireName: String): TalkbackEventType? = entries.firstOrNull { it.wireName == wireName }
    }
}
