package de.christophprenissl.talkbackdeveloperutil.core.adb

import de.christophprenissl.talkbackdeveloperutil.core.CommandResult
import de.christophprenissl.talkbackdeveloperutil.core.Direction
import de.christophprenissl.talkbackdeveloperutil.core.ProcessResult
import de.christophprenissl.talkbackdeveloperutil.core.ProcessRunner
import de.christophprenissl.talkbackdeveloperutil.core.ScreenReaderCommand
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

private class FakeRunner(private val responses: (List<String>) -> ProcessResult) : ProcessRunner {
    val calls = mutableListOf<List<String>>()
    override suspend fun run(command: List<String>, timeoutMillis: Long): ProcessResult {
        calls += command
        return responses(command)
    }
}

private fun deviceRunner() = FakeRunner { cmd ->
    if (cmd.last() == "wm size") ProcessResult(0, "Physical size: 1080x2400\nOverride size: 720x1600\n", "")
    else ProcessResult(0, "", "")
}

class AdbInputBackendTest {
    @Test
    fun nextSwipesRightAcrossMiddleOfOverriddenScreen() = runTest {
        val runner = deviceRunner()
        val result = AdbInputBackend(AdbClient(runner)).send(ScreenReaderCommand.Next)

        assertIs<CommandResult.Success>(result)
        assertEquals(listOf("adb", "shell", "input swipe 216 800 504 800 80"), runner.calls.last())
    }

    @Test
    fun previousSwipesLeft() = runTest {
        val runner = deviceRunner()
        AdbInputBackend(AdbClient(runner)).send(ScreenReaderCommand.Previous)
        assertEquals("input swipe 504 800 216 800 80", runner.calls.last().last())
    }

    @Test
    fun serialIsPassedToAdb() = runTest {
        val runner = deviceRunner()
        AdbInputBackend(AdbClient(runner, serial = "emulator-5554")).send(ScreenReaderCommand.Back)
        assertEquals(listOf("adb", "-s", "emulator-5554", "shell", "input keyevent KEYCODE_BACK"), runner.calls.last())
    }

    @Test
    fun activateDoubleTapsScreenCenter() = runTest {
        val runner = deviceRunner()
        AdbInputBackend(AdbClient(runner)).send(ScreenReaderCommand.Activate)
        assertEquals("input tap 360 800; input tap 360 800", runner.calls.last().last())
    }

    @Test
    fun scrollIsUnsupported() = runTest {
        val result = AdbInputBackend(AdbClient(deviceRunner())).send(ScreenReaderCommand.Scroll(Direction.Down))
        assertIs<CommandResult.Unsupported>(result)
    }

    @Test
    fun failureCarriesStderr() = runTest {
        val runner = FakeRunner { ProcessResult(1, "", "error: no devices/emulators found\n") }
        val result = AdbInputBackend(AdbClient(runner)).send(ScreenReaderCommand.Back)
        assertEquals(CommandResult.Failure("error: no devices/emulators found"), result)
    }

    @Test
    fun screenSizeFailureIsReportedNotThrown() = runTest {
        val runner = FakeRunner { ProcessResult(1, "", "no device") }
        assertIs<CommandResult.Failure>(AdbInputBackend(AdbClient(runner)).send(ScreenReaderCommand.Next))
    }

    @Test
    fun typeTextEscapesSpacesAndQuotes() {
        assertEquals("'it'\\''s%sme'", AdbInputBackend.escapeForInputText("it's me"))
    }

    @Test
    fun parsesDevices() {
        val out = """
            List of devices attached
            emulator-5554          device product:sdk model:Pixel_8 device:emu transport_id:1
            R5CT123                unauthorized transport_id:2

        """.trimIndent()
        val devices = AdbClient.parseDevices(out)
        assertEquals(2, devices.size)
        assertEquals("Pixel_8", devices[0].details["model"])
        assertEquals(true, devices[0].isReady)
        assertEquals(false, devices[1].isReady)
    }
}
