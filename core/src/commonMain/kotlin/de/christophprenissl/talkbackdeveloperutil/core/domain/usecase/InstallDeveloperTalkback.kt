package de.christophprenissl.talkbackdeveloperutil.core.domain.usecase

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.flatMap
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.DeveloperApkSource
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.TalkbackRepository

class InstallDeveloperTalkback(
    private val resolveDevice: ResolveDevice,
    private val talkbackRepository: TalkbackRepository,
    private val apkSource: DeveloperApkSource,
) {
    suspend operator fun invoke(
        serial: String? = null,
        replaceIfSignedDifferently: Boolean = false,
    ): Outcome<Unit> =
        resolveDevice(serial).flatMap { resolvedSerial ->
            apkSource.localPath().flatMap { apkPath ->
                talkbackRepository.installDeveloperTalkback(resolvedSerial, apkPath, replaceIfSignedDifferently)
            }
        }
}
