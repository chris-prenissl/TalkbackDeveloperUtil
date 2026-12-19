package de.christophprenissl.talkbackdeveloperutil.core.data.adb

import de.christophprenissl.talkbackdeveloperutil.core.data.process.RunningProcess
import de.christophprenissl.talkbackdeveloperutil.core.data.process.ProcessStreamer
import de.christophprenissl.talkbackdeveloperutil.core.testing.FakeAdbDevice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AdbShellSessionTest {
    private val device = FakeAdbDevice()

    @Test
    fun runsCommandThroughOpenShellAndReturnsOutput() = runTest {
        val session = AdbShellSession(device, "adb", "emu", backgroundScope)

        val result = session.shell("cmd activity broadcast -a x")

        assertTrue(result.isSuccess)
        assertTrue(result.stdout.contains("Broadcast completed: result=-1"))
        assertEquals(listOf("cmd activity broadcast -a x"), device.shellCommands)
    }

    @Test
    fun reusesTheSameProcessForEveryCommand() = runTest {
        var started = 0
        val counting = object : ProcessStreamer {
            override fun start(command: List<String>): RunningProcess {
                started++
                return device.start(command)
            }
        }
        val session = AdbShellSession(counting, "adb", "emu", backgroundScope)

        session.shell("one")
        session.shell("two")

        assertEquals(1, started)
        assertEquals(listOf("one", "two"), device.shellCommands)
    }

    @Test
    fun timeoutClosesTheSessionAndLaterCallsFail() = runTest {
        device.answersShell = false
        val session = AdbShellSession(device, "adb", "emu", backgroundScope)

        val timedOut = session.shell("sleep", timeoutMillis = 100)
        val afterwards = session.shell("echo")

        assertFalse(timedOut.isSuccess)
        assertFalse(session.isOpen)
        assertFalse(afterwards.isSuccess)
    }

    @Test
    fun endedProcessMarksSessionClosed() = runTest {
        val ending = object : ProcessStreamer {
            override fun start(command: List<String>) = object : RunningProcess {
                override val lines: Flow<String> = emptyFlow()

                override suspend fun writeLine(line: String) = Unit

                override fun stop() = Unit
            }
        }
        val session = AdbShellSession(ending, "adb", "emu", backgroundScope)

        val result = session.shell("echo")

        assertFalse(result.isSuccess)
        assertFalse(session.isOpen)
    }
}
