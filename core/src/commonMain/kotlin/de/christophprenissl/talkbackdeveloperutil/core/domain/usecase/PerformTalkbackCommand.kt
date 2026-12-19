package de.christophprenissl.talkbackdeveloperutil.core.domain.usecase

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.flatMap
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.TalkbackRepository
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

class PerformTalkbackCommand(
    private val resolveDevice: ResolveDevice,
    private val talkbackRepository: TalkbackRepository,
) {
    companion object {
        val DEFAULT_SPEECH_TIMEOUT: Duration = 3000.milliseconds
        val DEFAULT_QUIET_PERIOD: Duration = 300.milliseconds
    }

    suspend operator fun invoke(
        command: TalkbackCommand,
        serial: String? = null,
        timeout: Duration = DEFAULT_SPEECH_TIMEOUT,
        quietPeriod: Duration = DEFAULT_QUIET_PERIOD,
    ): Outcome<List<String>> {
        val target = serial?.let { Outcome.Success(it) } ?: resolveDevice()
        return target.flatMap { resolvedSerial ->
            talkbackRepository.connect(resolvedSerial).flatMap {
                sendAndCollectSpeech(resolvedSerial, command, timeout, quietPeriod)
            }
        }
    }

    private suspend fun sendAndCollectSpeech(
        serial: String,
        command: TalkbackCommand,
        timeout: Duration,
        quietPeriod: Duration,
    ): Outcome<List<String>> = coroutineScope {
        val spoken = mutableListOf<String>()
        val spokenSignal = Channel<Unit>(Channel.CONFLATED)
        val collector = launch(start = CoroutineStart.UNDISPATCHED) {
            talkbackRepository.speech(serial).collect {
                spoken += it
                spokenSignal.trySend(Unit)
            }
        }
        val sent = talkbackRepository.send(serial, command)
        if (sent is Outcome.Failure) {
            collector.cancel()
            return@coroutineScope sent
        }
        withTimeoutOrNull(timeout) {
            spokenSignal.receive()
            var morePending = true
            while (morePending) {
                morePending = withTimeoutOrNull(quietPeriod) { spokenSignal.receive() } != null
            }
        }
        collector.cancel()
        Outcome.Success(spoken.toList())
    }
}
