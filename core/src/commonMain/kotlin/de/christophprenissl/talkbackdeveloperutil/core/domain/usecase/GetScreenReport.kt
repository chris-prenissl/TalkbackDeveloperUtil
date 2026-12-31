package de.christophprenissl.talkbackdeveloperutil.core.domain.usecase

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.ScreenChecks
import de.christophprenissl.talkbackdeveloperutil.core.domain.flatMap
import de.christophprenissl.talkbackdeveloperutil.core.domain.map
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.ScreenReport
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.TalkbackRepository

class GetScreenReport(
    private val resolveDevice: ResolveDevice,
    private val talkbackRepository: TalkbackRepository,
) {
    suspend operator fun invoke(serial: String? = null): Outcome<ScreenReport> =
        resolveDevice(serial).flatMap { talkbackRepository.screen(it) }.map(ScreenChecks::check)
}
