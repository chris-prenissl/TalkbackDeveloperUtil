package de.christophprenissl.talkbackdeveloperutil.core.domain.usecase

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class SetSpeechMutedTest {
    private val devices = FakeDeviceRepository(listOf(readyDevice("emu")))

    @Test
    fun mutesOnTheResolvedDevice() = runTest {
        val talkback = FakeTalkbackRepository(backgroundScope)

        val outcome = SetSpeechMuted(ResolveDevice(devices), talkback)(muted = true)

        assertEquals(Outcome.Success(Unit), outcome)
        assertEquals(listOf("setSpeechMuted emu true"), talkback.calls)
    }

    @Test
    fun unmutesOnTheRequestedDevice() = runTest {
        val talkback = FakeTalkbackRepository(backgroundScope)

        SetSpeechMuted(ResolveDevice(devices), talkback)(muted = false, serial = "emu")

        assertEquals(listOf("setSpeechMuted emu false"), talkback.calls)
    }

    @Test
    fun unauthorizedDeviceFailsWithoutChangingSpeech() = runTest {
        val talkback = FakeTalkbackRepository(backgroundScope)
        val useCase = SetSpeechMuted(ResolveDevice(FakeDeviceRepository(listOf(unauthorizedDevice("phone")))), talkback)

        val outcome = useCase(muted = true, serial = "phone")

        assertIs<Outcome.Failure>(outcome)
        assertEquals(emptyList(), talkback.calls)
    }
}
