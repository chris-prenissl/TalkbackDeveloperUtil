package de.christophprenissl.talkbackdeveloperutil.core.remote

import de.christophprenissl.talkbackdeveloperutil.core.CommandResult
import de.christophprenissl.talkbackdeveloperutil.core.ProcessResult
import de.christophprenissl.talkbackdeveloperutil.core.ProcessRunner
import de.christophprenissl.talkbackdeveloperutil.core.adb.AdbClient
import de.christophprenissl.talkbackdeveloperutil.core.adb.AdbDevice
import de.christophprenissl.talkbackdeveloperutil.core.adb.DeviceSelection
import de.christophprenissl.talkbackdeveloperutil.core.adb.DeviceSelector
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.milliseconds

private class ScriptedRunner(private val stdout: String, private val exitCode: Int = 0) : ProcessRunner {
    val commands = mutableListOf<List<String>>()
    override suspend fun run(command: List<String>, timeoutMillis: Long): ProcessResult {
        commands += command
        return ProcessResult(exitCode, stdout, "")
    }
}

private class SequencedRunner(private val outputs: List<String>) : ProcessRunner {
    var calls = 0
    override suspend fun run(command: List<String>, timeoutMillis: Long): ProcessResult {
        val output = outputs[minOf(calls, outputs.lastIndex)]
        calls++
        return ProcessResult(0, output, "")
    }
}

private fun speechLine(text: String) = "I/TalkbackRemote(1): {\"event\":\"speech\",\"text\":\"$text\"}"

class RemoteTest {
    private fun remote(stdout: String, exitCode: Int = 0): Pair<TalkbackRemote, ScriptedRunner> {
        val runner = ScriptedRunner(stdout, exitCode)
        return TalkbackRemote(AdbClient(runner, serial = "emu")) to runner
    }

    @Test
    fun sendsBroadcastWithWireName() = runTest {
        val [remote, runner] = remote("Broadcast completed: result=-1, data=\"ok\"")
        val result = remote.send(TalkbackCommand.PreviousContainer)

        assertEquals(CommandResult.Success("ok"), result)
        assertEquals(
            listOf("adb", "-s", "emu", "shell", "am broadcast -a com.android.talkback.remote.COMMAND --es command previous_container"),
            runner.commands.single(),
        )
    }

    @Test
    fun noReceiverMeansDeveloperTalkbackIsNotRunning() = runTest {
        val [remote, _] = remote("Broadcast completed: result=0")
        val result = remote.send(TalkbackCommand.Next)
        assertIs<CommandResult.Failure>(result)
        assertEquals(true, result.message.contains("enable its accessibility service"))
    }

    @Test
    fun rejectedCommandSurfacesReceiverMessage() = runTest {
        val [remote, _] = remote("Broadcast completed: result=1, data=\"unknown command\"")
        assertEquals(CommandResult.Failure("unknown command"), remote.send(TalkbackCommand.Next))
    }

    @Test
    fun adbFailureSurfaces() = runTest {
        val [remote, _] = remote("", exitCode = 1)
        assertIs<CommandResult.Failure>(remote.send(TalkbackCommand.Next))
    }

    @Test
    fun parsesLogcatEvents() {
        val logcat = """
            --------- beginning of main
            I/TalkbackRemote(12280): {"event":"command","name":"next"}
            I/TalkbackRemote(12280): {"event":"speech","text":"Gmail, \"quoted\""}
            I/TalkbackRemote(12280): {"event":"rejected","name":"bogus"}
            I/TalkbackRemote(12280): not json {
            I/TalkbackRemote(12280): {"event":"other"}
        """.trimIndent()

        assertEquals(
            listOf(
                RemoteEvent.CommandHandled("next"),
                RemoteEvent.Speech("Gmail, \"quoted\""),
                RemoteEvent.CommandRejected("bogus"),
            ),
            RemoteEventParser.parseLogcat(logcat),
        )
    }

    @Test
    fun everyWireNameRoundTrips() {
        TalkbackCommand.entries.forEach { assertEquals(it, TalkbackCommand.fromWireName(it.wireName)) }
        assertNull(TalkbackCommand.fromWireName("bogus"))
        assertEquals(25, TalkbackCommand.entries.size)
    }

    private fun device(serial: String, state: String = "device") = AdbDevice(serial, state, emptyMap())

    @Test
    fun selectsSingleReadyDevice() {
        val selection = DeviceSelector.select(listOf(device("a"), device("b", "unauthorized")), null)
        assertEquals(DeviceSelection.Selected("a"), selection)
    }

    @Test
    fun refusesAmbiguousOrMissingDevices() {
        assertIs<DeviceSelection.Unavailable>(DeviceSelector.select(emptyList(), null))
        assertIs<DeviceSelection.Unavailable>(DeviceSelector.select(listOf(device("a"), device("b")), null))
        assertIs<DeviceSelection.Unavailable>(DeviceSelector.select(listOf(device("a")), "zzz"))
        assertEquals(DeviceSelection.Selected("b"), DeviceSelector.select(listOf(device("a"), device("b")), "b"))
    }

    @Test
    fun awaitSpeechReturnsOnceSpeechSettles() = runTest {
        val runner = SequencedRunner(listOf("", speechLine("Wi-Fi"), speechLine("Wi-Fi")))
        val remote = TalkbackRemote(AdbClient(runner, serial = "emu"))

        val speech = remote.awaitSpeech(timeout = 5000.milliseconds, timeSource = testScheduler.timeSource)

        assertEquals(listOf(RemoteEvent.Speech("Wi-Fi")), speech)
        assertEquals(true, currentTime < 1000)
    }

    @Test
    fun awaitSpeechKeepsCollectingWhileSpeechGrows() = runTest {
        val first = speechLine("One")
        val second = first + "\n" + speechLine("Two")
        val runner = SequencedRunner(listOf(first, second))
        val remote = TalkbackRemote(AdbClient(runner, serial = "emu"))

        val speech = remote.awaitSpeech(timeout = 5000.milliseconds, timeSource = testScheduler.timeSource)

        assertEquals(listOf(RemoteEvent.Speech("One"), RemoteEvent.Speech("Two")), speech)
    }

    @Test
    fun awaitSpeechGivesUpAtTimeoutWhenNothingIsSpoken() = runTest {
        val remote = TalkbackRemote(AdbClient(SequencedRunner(listOf("")), serial = "emu"))

        val speech = remote.awaitSpeech(timeout = 1000.milliseconds, timeSource = testScheduler.timeSource)

        assertEquals(emptyList(), speech)
        assertEquals(1000, currentTime)
    }
}
