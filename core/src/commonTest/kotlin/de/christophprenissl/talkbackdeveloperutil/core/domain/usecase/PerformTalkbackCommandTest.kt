package de.christophprenissl.talkbackdeveloperutil.core.domain.usecase

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackCommand
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class PerformTalkbackCommandTest {
    private val talkback = FakeTalkbackRepository()

    private fun useCase(vararg serials: String) =
        PerformTalkbackCommand(ResolveDevice(FakeDeviceRepository(serials.map(::readyDevice))), talkback)

    @Test
    fun clearsEventsSendsCommandThenCollectsSpeech() = runTest {
        talkback.spoken = listOf("Wi-Fi")

        val outcome = useCase("emu")(TalkbackCommand.Next)

        assertEquals(Outcome.Success(listOf("Wi-Fi")), outcome)
        assertEquals(listOf("clearEvents emu", "send emu next", "awaitSpeech emu"), talkback.calls)
    }

    @Test
    fun failedSendSkipsSpeechCollection() = runTest {
        talkback.sendOutcome = Outcome.Failure("no receiver")

        val outcome = useCase("emu")(TalkbackCommand.Next)

        assertEquals(Outcome.Failure("no receiver"), outcome)
        assertEquals(listOf("clearEvents emu", "send emu next"), talkback.calls)
    }

    @Test
    fun unresolvedDeviceFailsWithoutTouchingTalkback() = runTest {
        assertIs<Outcome.Failure>(useCase()(TalkbackCommand.Next))
        assertEquals(emptyList(), talkback.calls)
    }
}
