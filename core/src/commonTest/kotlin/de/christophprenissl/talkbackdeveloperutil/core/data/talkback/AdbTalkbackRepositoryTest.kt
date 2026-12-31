package de.christophprenissl.talkbackdeveloperutil.core.data.talkback

import de.christophprenissl.talkbackdeveloperutil.core.data.adb.AdbClient
import de.christophprenissl.talkbackdeveloperutil.core.data.process.ProcessResult
import de.christophprenissl.talkbackdeveloperutil.core.data.process.ProcessRunner
import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.CommandResult
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.Device
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.DeviceRepository
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.PerformTalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.ResolveDevice
import de.christophprenissl.talkbackdeveloperutil.core.testing.FakeAdbDevice
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

private class NoSpawnRunner : ProcessRunner {
    override suspend fun run(command: List<String>, timeoutMillis: Long) = ProcessResult(0, "", "")
}

private class OneDevice : DeviceRepository {
    override suspend fun devices() = listOf(Device("emu", null, "device"))
}

class AdbTalkbackRepositoryTest {
    private val device = FakeAdbDevice()

    private fun TestScope.repository() =
        AdbTalkbackRepository(TalkbackDevices(AdbClient(NoSpawnRunner())), device, "adb", backgroundScope)

    @Test
    fun commandIsSentThroughTheOpenShellAndSpeechComesFromTheLogStream() = runTest {
        device.speechAfterBroadcast = listOf("Home", "Pixel Launcher")
        val useCase = PerformTalkbackCommand(ResolveDevice(OneDevice()), repository())

        val outcome = useCase(TalkbackCommand.Home)

        assertEquals(Outcome.Success(CommandResult(listOf("Home", "Pixel Launcher"))), outcome)
        assertEquals(
            listOf(
                "log -p i -t TalkbackRemote __talkback_stream_ready__",
                "cmd activity broadcast -a com.android.talkback.remote.COMMAND --es command home",
            ),
            device.shellCommands,
        )
    }

    @Test
    fun connectsWhenTheLogStreamMissesTheFirstMarker() = runTest {
        device.missedReadyMarkers = 2

        assertEquals(Outcome.Success(Unit), repository().connect("emu"))
        assertEquals(3, device.shellCommands.count { it.startsWith("log -p i") })
    }

    @Test
    fun muteGoesThroughTheOpenShell() = runTest {
        val repository = repository()

        val outcome = repository.setSpeechMuted("emu", muted = true)

        assertEquals(Outcome.Success(Unit), outcome)
        assertEquals(
            "cmd activity broadcast -a com.android.talkback.remote.COMMAND --es command mute_speech",
            device.shellCommands.last(),
        )
    }

    @Test
    fun secondCommandReusesTheConnection() = runTest {
        val useCase = PerformTalkbackCommand(ResolveDevice(OneDevice()), repository())

        useCase(TalkbackCommand.Next, timeout = kotlin.time.Duration.ZERO)
        useCase(TalkbackCommand.Previous, timeout = kotlin.time.Duration.ZERO)

        assertEquals(1, device.shellCommands.count { it.startsWith("log -p i") })
        assertEquals(2, device.shellCommands.count { it.startsWith("cmd activity broadcast") })
    }
}
