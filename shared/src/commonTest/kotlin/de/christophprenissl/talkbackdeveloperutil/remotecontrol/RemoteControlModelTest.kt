package de.christophprenissl.talkbackdeveloperutil.remotecontrol

import de.christophprenissl.talkbackdeveloperutil.core.ProcessResult
import de.christophprenissl.talkbackdeveloperutil.core.ProcessRunner
import de.christophprenissl.talkbackdeveloperutil.core.remote.TalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.core.remote.TalkbackController
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class FakeDeviceRunner(private val devicesOutput: String) : ProcessRunner {
    val commands = mutableListOf<List<String>>()

    override suspend fun run(command: List<String>, timeoutMillis: Long): ProcessResult {
        commands += command
        val output = when {
            command.contains("devices") -> devicesOutput
            command.any { it.startsWith("am broadcast") } -> "Broadcast completed: result=-1, data=\"ok\""
            command.any { it.startsWith("logcat -d") } -> "I/TalkbackRemote(1): {\"event\":\"speech\",\"text\":\"Wi-Fi\"}"
            command.any { it.startsWith("pm list packages") } -> "package:com.android.talkback"
            command.any { it.startsWith("settings get") } -> "null"
            else -> ""
        }
        return ProcessResult(0, output, "")
    }
}

class RemoteControlModelTest {
    private val twoDevices = "List of devices attached\nphone\tunauthorized\nemulator-5554\tdevice model:Pixel_9\n"

    @Test
    fun everyCommandHasExactlyOneButton() {
        val presented = commandGroups.flatMap { it.commands }
        assertEquals(TalkbackCommand.entries.toSet(), presented.toSet())
        assertEquals(presented.size, presented.toSet().size)
    }

    @Test
    fun refreshSelectsFirstReadyDevice() = runTest {
        val model = RemoteControlModel(TalkbackController(FakeDeviceRunner(twoDevices)), this, "apk")

        model.refresh()
        advanceUntilIdle()

        assertEquals(2, model.state.value.devices.size)
        assertEquals("emulator-5554", model.state.value.selectedSerial)
        assertEquals(true, model.state.value.status?.developerTalkbackInstalled)
    }

    @Test
    fun sendRecordsSpeechInHistory() = runTest {
        val model = RemoteControlModel(TalkbackController(FakeDeviceRunner(twoDevices)), this, "apk")
        model.refresh()
        advanceUntilIdle()

        model.send(TalkbackCommand.Next)
        advanceUntilIdle()

        val entry = model.state.value.history.single()
        assertEquals(TalkbackCommand.Next, entry.command)
        assertEquals(listOf("Wi-Fi"), entry.lines)
        assertTrue(!model.state.value.isBusy)
    }

    @Test
    fun sendWithoutDeviceDoesNothing() = runTest {
        val runner = FakeDeviceRunner("List of devices attached\n")
        val model = RemoteControlModel(TalkbackController(runner), this, "apk")

        model.send(TalkbackCommand.Next)
        advanceUntilIdle()

        assertTrue(model.state.value.history.isEmpty())
        assertNull(model.state.value.selectedSerial)
        assertTrue(runner.commands.none { command -> command.any { it.startsWith("am broadcast") } })
    }
}
