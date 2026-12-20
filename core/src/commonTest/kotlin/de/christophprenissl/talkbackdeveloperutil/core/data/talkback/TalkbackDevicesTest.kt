package de.christophprenissl.talkbackdeveloperutil.core.data.talkback

import de.christophprenissl.talkbackdeveloperutil.core.data.adb.AdbClient
import de.christophprenissl.talkbackdeveloperutil.core.data.process.ProcessResult
import de.christophprenissl.talkbackdeveloperutil.core.data.process.ProcessRunner
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertNotSame
import kotlin.test.assertSame

private class SilentRunner : ProcessRunner {
    override suspend fun run(command: List<String>, timeoutMillis: Long) = ProcessResult(0, "", "")
}

class TalkbackDevicesTest {
    private val devices = TalkbackDevices(AdbClient(SilentRunner()))

    @Test
    fun sameDeviceKeepsItsSetupAndRemote() = runTest {
        val first = devices.of("emu")
        val second = devices.of("emu")

        assertSame(first, second)
        assertSame(first.setup, second.setup)
        assertSame(first.remote, second.remote)
    }

    @Test
    fun eachDeviceGetsItsOwn() = runTest {
        assertNotSame(devices.of("emu"), devices.of("phone"))
    }
}
