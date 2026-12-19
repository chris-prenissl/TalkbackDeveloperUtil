package de.christophprenissl.talkbackdeveloperutil.core.domain.usecase

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.map
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackEvent
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.TalkbackRepository

class ReadTalkbackEvents(
    private val resolveDevice: ResolveDevice,
    private val talkbackRepository: TalkbackRepository,
) {
    suspend operator fun invoke(serial: String? = null, clear: Boolean = false): Outcome<List<TalkbackEvent>> =
        resolveDevice(serial).map { resolvedSerial ->
            talkbackRepository.events(resolvedSerial).also { if (clear) talkbackRepository.clearEvents(resolvedSerial) }
        }
}
