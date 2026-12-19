package de.christophprenissl.talkbackdeveloperutil.core.domain.usecase

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.flatMap
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.TalkbackRepository

class InstallDeveloperTalkback(
    private val resolveDevice: ResolveDevice,
    private val talkbackRepository: TalkbackRepository,
) {
    suspend operator fun invoke(apkPath: String, serial: String? = null): Outcome<Unit> =
        resolveDevice(serial).flatMap { talkbackRepository.installDeveloperTalkback(it, apkPath) }
}
