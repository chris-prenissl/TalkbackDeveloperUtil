package de.christophprenissl.talkbackdeveloperutil.core.domain.usecase

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.flatMap
import de.christophprenissl.talkbackdeveloperutil.core.domain.map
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
        val response = CommandResponse(command)
        val collector = launch(start = CoroutineStart.UNDISPATCHED) {
            talkbackRepository.liveEvents(serial).collect(response::record)
        }
        val outcome = talkbackRepository.send(serial, command).map { performed ->
            withTimeoutOrNull(timeout) { response.awaitSettled(quietPeriod) }
            response.toResult(performed)
        }
        collector.cancel()
        outcome
    }

    private class CommandResponse(private val command: TalkbackCommand) {
        private val spoken = mutableListOf<String>()
        private val hints = mutableListOf<String>()
        private var focusedNode: FocusedNode? = null
        private val reactions = Channel<Unit>(Channel.CONFLATED)

        fun record(event: TalkbackEvent) {
            when (event) {
                is TalkbackEvent.CommandStarted -> if (event.name == command.wireName) forgetEarlierEvents()
                is TalkbackEvent.Focus -> focusedNode = event.node
                is TalkbackEvent.Speech -> recordSpeech(event)
                is TalkbackEvent.CommandHandled, is TalkbackEvent.CommandRejected -> Unit
            }
        }

        suspend fun awaitSettled(quietPeriod: Duration) {
            reactions.receive()
            while (true) {
                withTimeoutOrNull(quietPeriod) { reactions.receive() } ?: return
            }
        }

        fun toResult(performed: Boolean?) = CommandResult(
            spoken = spoken.toList(),
            focusedNode = focusedNode,
            performed = performed,
            hints = hints.toList(),
        )

        private fun recordSpeech(speech: TalkbackEvent.Speech) {
            if (speech.isHint) {
                hints += speech.text.trim()
            } else {
                spoken += speech.text.trim()
                reactions.trySend(Unit)
            }
        }

        private fun forgetEarlierEvents() {
            spoken.clear()
            hints.clear()
            focusedNode = null
            reactions.tryReceive()
        }
    }
}
