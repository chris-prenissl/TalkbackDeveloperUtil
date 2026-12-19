package de.christophprenissl.talkbackdeveloperutil.core.domain.usecase

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class UninstallDeveloperTalkbackTest {
    private val devices = FakeDeviceRepository(listOf(readyDevice("emu")))

    @Test
    fun uninstallsOnTheResolvedDevice() = runTest {
        val talkback = FakeTalkbackRepository(backgroundScope)

        val outcome = UninstallDeveloperTalkback(ResolveDevice(devices), talkback)()

        assertEquals(Outcome.Success(Unit), outcome)
        assertEquals(listOf("uninstallDeveloperTalkback emu"), talkback.calls)
    }

    @Test
    fun unauthorizedDeviceFailsWithoutUninstalling() = runTest {
        val talkback = FakeTalkbackRepository(backgroundScope)
        val useCase = UninstallDeveloperTalkback(ResolveDevice(FakeDeviceRepository(listOf(unauthorizedDevice("phone")))), talkback)

        val outcome = useCase("phone")

        assertIs<Outcome.Failure>(outcome)
        assertEquals(emptyList(), talkback.calls)
    }
}
