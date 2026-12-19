package de.christophprenissl.talkbackdeveloperutil.core.domain.model

sealed interface TalkbackEvent {
    data class Speech(val text: String) : TalkbackEvent
    data class CommandHandled(val name: String) : TalkbackEvent
    data class CommandRejected(val name: String) : TalkbackEvent
}
