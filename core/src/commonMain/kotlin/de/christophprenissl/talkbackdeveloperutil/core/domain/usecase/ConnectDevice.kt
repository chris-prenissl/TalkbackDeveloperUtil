package de.christophprenissl.talkbackdeveloperutil.core.domain.usecase

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.TalkbackRepository

class ConnectDevice(private val talkbackRepository: TalkbackRepository) {
    suspend operator fun invoke(serial: String): Outcome<Unit> = talkbackRepository.connect(serial)
}
