package de.christophprenissl.talkbackdeveloperutil.core.domain.usecase

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.map
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.CommandEffect
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.LoggedEvent
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackEvent
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackEventType
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.TalkbackRepository

class ReadTalkbackEvents(
    private val resolveDevice: ResolveDevice,
    private val talkbackRepository: TalkbackRepository,
) {
    suspend operator fun invoke(
        serial: String? = null,
        clear: Boolean = false,
        types: Set<TalkbackEventType> = TalkbackEventType.entries.toSet(),
        limit: Int = Int.MAX_VALUE,
    ): Outcome<List<LoggedEvent>> =
        resolveDevice(serial).map { resolvedSerial ->
            val events = talkbackRepository.events(resolvedSerial)
            if (clear) talkbackRepository.clearEvents(resolvedSerial)
            events.filter { it.event.type in types }.withoutRepeatedScrolls().takeLast(limit.coerceAtLeast(0))
        }

    private fun List<LoggedEvent>.withoutRepeatedScrolls(): List<LoggedEvent> =
        filterIndexed { index, logged -> !(logged.isScroll() && getOrNull(index + 1)?.isScroll() == true) }

    private fun LoggedEvent.isScroll(): Boolean =
        (event as? TalkbackEvent.EffectObserved)?.effect is CommandEffect.Scrolled
}
