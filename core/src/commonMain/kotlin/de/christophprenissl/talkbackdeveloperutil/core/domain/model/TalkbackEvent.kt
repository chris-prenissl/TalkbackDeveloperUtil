package de.christophprenissl.talkbackdeveloperutil.core.domain.model

sealed interface TalkbackEvent {
    data class Speech(val text: String, val isHint: Boolean = false) : TalkbackEvent
    data class Focus(val node: FocusedNode) : TalkbackEvent
    data class CommandStarted(val name: String) : TalkbackEvent
    data class CommandHandled(val name: String, val performed: Boolean? = null) : TalkbackEvent
    data class CommandRejected(val name: String) : TalkbackEvent
    data class EffectObserved(val effect: CommandEffect) : TalkbackEvent
}
