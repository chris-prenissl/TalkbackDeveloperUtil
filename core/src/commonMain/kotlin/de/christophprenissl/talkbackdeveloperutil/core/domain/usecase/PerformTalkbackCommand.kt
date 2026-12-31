package de.christophprenissl.talkbackdeveloperutil.core.domain.usecase

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.flatMap
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.CommandResult
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.FocusedNode
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackEvent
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
    ): Outcome<CommandResult> {
        val target = serial?.let { Outcome.Success(it) } ?: resolveDevice()
        return target.flatMap { resolvedSerial ->
            talkbackRepository.connect(resolvedSerial).flatMap {
                sendAndCollectResult(resolvedSerial, command, timeout, quietPeriod)
            }
        }
    }

    private suspend fun sendAndCollectResult(
        serial: String,
        command: TalkbackCommand,
        timeout: Duration,
        quietPeriod: Duration,
    ): Outcome<CommandResult> = coroutineScope {
        val spoken = mutableListOf<String>()
        var focusedNode: FocusedNode? = null
        val spokenSignal = Channel<Unit>(Channel.CONFLATED)
        val collector = launch(start = CoroutineStart.UNDISPATCHED) {
            talkbackRepository.liveEvents(serial).collect { event ->
                when (event) {
                    is TalkbackEvent.Focus -> focusedNode = event.node
                    is TalkbackEvent.Speech -> {
                        spoken += event.text.trim()
                        spokenSignal.trySend(Unit)
                    }
                    is TalkbackEvent.CommandHandled, is TalkbackEvent.CommandRejected -> Unit
                }
            }
        }
        val performed = when (val sent = talkbackRepository.send(serial, command)) {
            is Outcome.Failure -> {
                collector.cancel()
                return@coroutineScope sent
            }
            is Outcome.Success -> sent.value
        }
        withTimeoutOrNull(timeout) {
            spokenSignal.receive()
            var morePending = true
            while (morePending) {
                morePending = withTimeoutOrNull(quietPeriod) { spokenSignal.receive() } != null
            }
        }
        collector.cancel()
        Outcome.Success(CommandResult(spoken.toList(), focusedNode, performed))
    }
}
