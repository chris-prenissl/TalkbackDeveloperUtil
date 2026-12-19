package de.christophprenissl.talkbackdeveloperutil.core.domain.usecase

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.map
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackStatus
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.TalkbackRepository

class GetTalkbackStatus(
    private val resolveDevice: ResolveDevice,
    private val talkbackRepository: TalkbackRepository,
) {
    suspend operator fun invoke(serial: String? = null): Outcome<TalkbackStatus> =
        resolveDevice(serial).map { talkbackRepository.status(it) }
}
