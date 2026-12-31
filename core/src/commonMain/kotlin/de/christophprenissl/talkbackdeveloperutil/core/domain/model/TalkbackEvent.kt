package de.christophprenissl.talkbackdeveloperutil.core.domain.model

sealed interface TalkbackEvent {
    val type: TalkbackEventType

    data class Speech(val text: String, val isHint: Boolean = false) : TalkbackEvent {
        override val type get() = if (isHint) TalkbackEventType.Hint else TalkbackEventType.Speech
    }

    data class Focus(val node: FocusedNode) : TalkbackEvent {
        override val type get() = TalkbackEventType.Focus
    }

    data class CommandStarted(val name: String) : TalkbackEvent {
        override val type get() = TalkbackEventType.Command
    }

    data class CommandHandled(val name: String, val performed: Boolean? = null) : TalkbackEvent {
        override val type get() = TalkbackEventType.Command
    }

    data class CommandRejected(val name: String) : TalkbackEvent {
        override val type get() = TalkbackEventType.Command
    }

    data class EffectObserved(val effect: CommandEffect) : TalkbackEvent {
        override val type get() = TalkbackEventType.Effect
    }
}
