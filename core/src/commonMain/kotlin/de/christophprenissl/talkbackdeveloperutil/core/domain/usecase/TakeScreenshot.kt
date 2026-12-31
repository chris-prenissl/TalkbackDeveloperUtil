package de.christophprenissl.talkbackdeveloperutil.core.domain.usecase

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.flatMap
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.Screenshot
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.TalkbackRepository

class TakeScreenshot(
    private val resolveDevice: ResolveDevice,
    private val talkbackRepository: TalkbackRepository,
) {
    suspend operator fun invoke(serial: String? = null): Outcome<Screenshot> =
        resolveDevice(serial).flatMap { talkbackRepository.screenshot(it) }
}
