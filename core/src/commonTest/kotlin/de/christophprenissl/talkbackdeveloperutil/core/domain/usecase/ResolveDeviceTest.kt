package de.christophprenissl.talkbackdeveloperutil.core.domain.usecase

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.Device
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class ResolveDeviceTest {
    private fun resolver(vararg devices: Device) =
        ResolveDevice(FakeDeviceRepository(devices.toList()))

    @Test
    fun selectsSingleReadyDevice() = runTest {
        val outcome = resolver(readyDevice("a"), unauthorizedDevice("b"))()
        assertEquals(Outcome.Success("a"), outcome)
    }

    @Test
    fun failsWithoutReadyDevices() = runTest {
        assertIs<Outcome.Failure>(resolver()())
        assertIs<Outcome.Failure>(resolver(unauthorizedDevice("a"))())
    }

    @Test
    fun failsWhenSeveralDevicesAreReadyAndNoneRequested() = runTest {
        assertIs<Outcome.Failure>(resolver(readyDevice("a"), readyDevice("b"))())
    }

    @Test
    fun honorsRequestedSerialOnlyWhenReady() = runTest {
        val resolve = resolver(readyDevice("a"), readyDevice("b"), unauthorizedDevice("c"))
        assertEquals(Outcome.Success("b"), resolve("b"))
        assertIs<Outcome.Failure>(resolve("c"))
        assertIs<Outcome.Failure>(resolve("zzz"))
    }
}
