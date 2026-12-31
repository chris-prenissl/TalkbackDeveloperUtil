package de.christophprenissl.talkbackdeveloperutil.core.domain.usecase

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.CommandEffect
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.CommandResult
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.FocusedNode
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.ScrollPosition
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest

class PerformTalkbackCommandTest {
    private val devices = FakeDeviceRepository(listOf(readyDevice("emu")))

    private fun useCase(talkback: FakeTalkbackRepository) =
        PerformTalkbackCommand(ResolveDevice(devices), talkback)

    @Test
    fun collectsSpeechUntilItGoesQuiet() = runTest {
        val talkback = FakeTalkbackRepository(backgroundScope)
        talkback.speechAfterSend = listOf(0.milliseconds to "Wi-Fi", 100.milliseconds to "Mobile")

        val outcome = useCase(talkback)(TalkbackCommand.Next)

        assertEquals(Outcome.Success(CommandResult(listOf("Wi-Fi", "Mobile"))), outcome)
        assertEquals(400, currentTime)
        assertEquals(listOf("connect emu", "send emu next"), talkback.calls)
    }

    @Test
    fun returnsTheNodeThatReceivedFocusWithItsSpeech() = runTest {
        val payButton = FocusedNode(className = "android.widget.Button", resourceId = "checkout_pay")
        val talkback = FakeTalkbackRepository(backgroundScope)
        talkback.focusAfterSend = payButton
        talkback.speechAfterSend = listOf(0.milliseconds to "Pay now, Button")

        val outcome = useCase(talkback)(TalkbackCommand.Next)

        assertEquals(Outcome.Success(CommandResult(listOf("Pay now, Button"), payButton)), outcome)
    }

    @Test
    fun hintsAreKeptApartFromTheAnswer() = runTest {
        val talkback = FakeTalkbackRepository(backgroundScope)
        talkback.eventsAfterSend = listOf(TalkbackEvent.Speech("Double-tap to activate", isHint = true))
        talkback.speechAfterSend = listOf(100.milliseconds to "Search")

        val outcome = useCase(talkback)(TalkbackCommand.Next)

        assertEquals(
            Outcome.Success(CommandResult(spoken = listOf("Search"), hints = listOf("Double-tap to activate"))),
            outcome,
        )
    }

    @Test
    fun eventsBeforeTheCommandStartedAreDropped() = runTest {
        val talkback = FakeTalkbackRepository(backgroundScope)
        talkback.eventsAfterSend = listOf(
            TalkbackEvent.Speech("Late answer to the previous command"),
            TalkbackEvent.EffectObserved(CommandEffect.Clicked),
            TalkbackEvent.CommandStarted("next"),
        )
        talkback.speechAfterSend = listOf(100.milliseconds to "Search")

        assertEquals(Outcome.Success(CommandResult(listOf("Search"))), useCase(talkback)(TalkbackCommand.Next))
    }

    @Test
    fun silentScrollReturnsBeforeTheTimeoutWithItsLastPosition() = runTest {
        val latest = CommandEffect.Scrolled(ScrollPosition(3, 9, 40))
        val talkback = FakeTalkbackRepository(backgroundScope)
        talkback.sendOutcome = Outcome.Success(true)
        talkback.eventsAfterSend = listOf(CommandEffect.Scrolled(), latest).map(TalkbackEvent::EffectObserved)

        val outcome = useCase(talkback)(TalkbackCommand.ScrollUp)

        assertEquals(Outcome.Success(CommandResult(performed = true, effects = listOf(latest))), outcome)
        assertEquals(1000, currentTime)
    }

    @Test
    fun commandThatWasNotPerformedDoesNotWaitForTheWholeTimeout() = runTest {
        val talkback = FakeTalkbackRepository(backgroundScope)
        talkback.sendOutcome = Outcome.Success(false)

        assertEquals(Outcome.Success(CommandResult(performed = false)), useCase(talkback)(TalkbackCommand.ScrollUp))
        assertEquals(1000, currentTime)
    }

    @Test
    fun returnsNothingSpokenAtTimeout() = runTest {
        val talkback = FakeTalkbackRepository(backgroundScope)

        val outcome = useCase(talkback)(TalkbackCommand.Next, timeout = 1000.milliseconds)

        assertEquals(Outcome.Success(CommandResult()), outcome)
        assertEquals(1000, currentTime)
    }

    @Test
    fun explicitSerialSkipsDeviceLookup() = runTest {
        val talkback = FakeTalkbackRepository(backgroundScope)

        useCase(talkback)(TalkbackCommand.Next, serial = "emu", timeout = 10.milliseconds)

        assertEquals(0, devices.lookups)
    }

    @Test
    fun withoutSerialTheOnlyReadyDeviceIsUsed() = runTest {
        val talkback = FakeTalkbackRepository(backgroundScope)

        useCase(talkback)(TalkbackCommand.Next, timeout = 10.milliseconds)

        assertEquals(1, devices.lookups)
        assertEquals("send emu next", talkback.calls.last())
    }

    @Test
    fun failedSendReturnsFailureWithoutWaiting() = runTest {
        val talkback = FakeTalkbackRepository(backgroundScope)
        talkback.sendOutcome = Outcome.Failure("no receiver")

        val outcome = useCase(talkback)(TalkbackCommand.Next)

        assertEquals(Outcome.Failure("no receiver"), outcome)
        assertEquals(0, currentTime)
    }

    @Test
    fun failedConnectDoesNotSend() = runTest {
        val talkback = FakeTalkbackRepository(backgroundScope)
        talkback.connectOutcome = Outcome.Failure("offline")

        val outcome = useCase(talkback)(TalkbackCommand.Next)

        assertEquals(Outcome.Failure("offline"), outcome)
        assertEquals(listOf("connect emu"), talkback.calls)
    }

    @Test
    fun unresolvedDeviceFailsWithoutTouchingTalkback() = runTest {
        devices.devices = emptyList()
        val talkback = FakeTalkbackRepository(backgroundScope)

        assertIs<Outcome.Failure>(useCase(talkback)(TalkbackCommand.Next))
        assertEquals(emptyList(), talkback.calls)
    }
}
