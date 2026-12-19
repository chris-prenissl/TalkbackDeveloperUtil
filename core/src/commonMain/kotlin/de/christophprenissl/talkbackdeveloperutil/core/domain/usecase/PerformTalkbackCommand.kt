package de.christophprenissl.talkbackdeveloperutil.core.domain.usecase

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.flatMap
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.TalkbackRepository
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

class PerformTalkbackCommand(
    private val resolveDevice: ResolveDevice,
    private val talkbackRepository: TalkbackRepository,
) {
    companion object {
        val DEFAULT_SPEECH_TIMEOUT: Duration = 3000.milliseconds
    }

    suspend operator fun invoke(
        command: TalkbackCommand,
        serial: String? = null,
        timeout: Duration = DEFAULT_SPEECH_TIMEOUT,
    ): Outcome<List<String>> =
        resolveDevice(serial).flatMap { resolvedSerial ->
            talkbackRepository.clearEvents(resolvedSerial)
            talkbackRepository.send(resolvedSerial, command).flatMap {
                Outcome.Success(talkbackRepository.awaitSpeech(resolvedSerial, timeout))
            }
        }
}
