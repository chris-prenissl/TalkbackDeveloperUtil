package de.christophprenissl.talkbackdeveloperutil.core.domain.usecase

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.flatMap
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.TalkbackRepository

class UninstallDeveloperTalkback(
    private val resolveDevice: ResolveDevice,
    private val talkbackRepository: TalkbackRepository,
) {
    suspend operator fun invoke(serial: String? = null): Outcome<Unit> =
        resolveDevice(serial).flatMap { talkbackRepository.uninstallDeveloperTalkback(it) }
}
