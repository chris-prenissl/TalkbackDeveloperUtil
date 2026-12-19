package de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.Device
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackEvent
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackStatus
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.DeviceRepository
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.TalkbackRepository
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.ConnectDevice
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.GetDevices
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.GetTalkbackStatus
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.InstallDeveloperTalkback
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.PerformTalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.ResolveDevice
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.SetDeveloperTalkbackEnabled
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

private val SPEECH_SETTLE_TIME = 500.milliseconds

private class FakeDevices(var devices: List<Device>) : DeviceRepository {
    override suspend fun devices(): List<Device> = devices
}

private class FakeTalkback : TalkbackRepository {
    private val speechFlow = MutableSharedFlow<String>(extraBufferCapacity = 16)

    val calls = mutableListOf<String>()
    var sendOutcome: Outcome<Unit> = Outcome.Success(Unit)
    var status = TalkbackStatus(developerTalkbackInstalled = true, developerTalkbackEnabled = false, stockEnabled = true)

    override suspend fun connect(serial: String): Outcome<Unit> {
        calls += "connect $serial"
        return Outcome.Success(Unit)
    }

    override suspend fun send(serial: String, command: TalkbackCommand): Outcome<Unit> {
        calls += "send ${command.wireName}"
        if (sendOutcome is Outcome.Success) speechFlow.emit("Wi-Fi")
        return sendOutcome
    }

    override fun speech(serial: String): Flow<String> = speechFlow

    override suspend fun events(serial: String): List<TalkbackEvent> = emptyList()

    override suspend fun clearEvents(serial: String) = Unit

    override suspend fun status(serial: String): TalkbackStatus = status

    override suspend fun setDeveloperTalkbackEnabled(serial: String, enabled: Boolean): Outcome<Unit> {
        calls += "enable $enabled"
        status = status.copy(developerTalkbackEnabled = enabled, stockEnabled = false)
        return Outcome.Success(Unit)
    }

    override suspend fun installDeveloperTalkback(serial: String, apkPath: String): Outcome<Unit> {
        calls += "install $apkPath"
        return Outcome.Success(Unit)
    }
}

class RemoteControlViewModelTest {
    private val devices = FakeDevices(
        listOf(
            Device("phone", "Pixel_9", "unauthorized"),
            Device("emulator-5554", "Pixel_9", "device"),
        ),
    )
    private val talkback = FakeTalkback()
    private val messages = mutableListOf<String>()

    private fun TestScope.createViewModel(): RemoteControlViewModel {
        val resolve = ResolveDevice(devices)
        val viewModel = RemoteControlViewModel(
            getDevices = GetDevices(devices),
            connectDevice = ConnectDevice(talkback),
            performCommand = PerformTalkbackCommand(resolve, talkback),
            getStatus = GetTalkbackStatus(resolve, talkback),
            setDeveloperTalkbackEnabled = SetDeveloperTalkbackEnabled(resolve, talkback),
            installDeveloperTalkback = InstallDeveloperTalkback(resolve, talkback),
            defaultApkPath = "/apk",
            scope = backgroundScope,
        )
        backgroundScope.launch { viewModel.messages.collect { messages += it } }
        runCurrent()
        return viewModel
    }

    private val RemoteControlViewModel.current: RemoteControlViewState get() = state.value

    @Test
    fun initialLoadShowsDevicesAndSelectsFirstReadyOne() = runTest {
        val viewModel = createViewModel()

        assertEquals(listOf("Pixel 9 · unauthorized", "Pixel 9 · emulator-5554"), viewModel.current.devices.map { it.label })
        assertEquals(listOf(false, true), viewModel.current.devices.map { it.isSelectable })
        assertEquals(listOf(false, true), viewModel.current.devices.map { it.isSelected })
        assertTrue(viewModel.current.controlsEnabled)
    }

    @Test
    fun connectsOnlyOnceToTheSelectedDevice() = runTest {
        val viewModel = createViewModel()
        viewModel.onEvent(RemoteControlEvent.RefreshClicked)
        runCurrent()

        assertEquals(1, talkback.calls.count { it == "connect emulator-5554" })
    }

    @Test
    fun setupSummaryWarnsThatEnablingReplacesStockTalkback() = runTest {
        val viewModel = createViewModel()

        assertEquals("Off. Stock TalkBack is on; turning this on replaces it", viewModel.current.setup.summary)
        assertTrue(viewModel.current.setup.canToggle)
        assertEquals("Update", viewModel.current.setup.installLabel)
    }

    @Test
    fun commandRecordsSpeechInHistory() = runTest {
        val viewModel = createViewModel()

        viewModel.onEvent(RemoteControlEvent.CommandClicked(TalkbackCommand.Next))
        advanceTimeBy(SPEECH_SETTLE_TIME)
        runCurrent()

        val entry = viewModel.current.history.single()
        assertEquals(TalkbackCommand.Next, entry.command)
        assertEquals(listOf("Wi-Fi"), entry.lines)
        assertFalse(viewModel.current.isBusy)
    }

    @Test
    fun failedCommandShowsMessageAndKeepsHistoryEmpty() = runTest {
        talkback.sendOutcome = Outcome.Failure("no receiver")
        val viewModel = createViewModel()

        viewModel.onEvent(RemoteControlEvent.CommandClicked(TalkbackCommand.Next))
        advanceTimeBy(SPEECH_SETTLE_TIME)
        runCurrent()

        assertEquals(listOf("no receiver"), messages)
        assertTrue(viewModel.current.history.isEmpty())
    }

    @Test
    fun toggleEnablesDeveloperTalkbackAndRefreshesStatus() = runTest {
        val viewModel = createViewModel()

        viewModel.onEvent(RemoteControlEvent.ToggleDeveloperTalkbackClicked)
        runCurrent()

        assertTrue(viewModel.current.setup.isDeveloperTalkbackOn)
        assertEquals("On", viewModel.current.setup.summary)
    }

    @Test
    fun installUsesEditedApkPathAndReportsSuccess() = runTest {
        val viewModel = createViewModel()

        viewModel.onEvent(RemoteControlEvent.ApkPathChanged("/other.apk"))
        viewModel.onEvent(RemoteControlEvent.InstallClicked)
        runCurrent()

        assertTrue("install /other.apk" in talkback.calls)
        assertEquals(listOf("Developer TalkBack installed."), messages)
    }

    @Test
    fun withoutReadyDeviceControlsStayDisabled() = runTest {
        devices.devices = listOf(Device("phone", null, "unauthorized"))
        val viewModel = createViewModel()

        assertFalse(viewModel.current.controlsEnabled)
        assertEquals("Select a device", viewModel.current.setup.summary)
        assertEquals("phone (unauthorized)", viewModel.current.devices.single().label)
    }

    @Test
    fun clearHistoryEmptiesIt() = runTest {
        val viewModel = createViewModel()
        viewModel.onEvent(RemoteControlEvent.CommandClicked(TalkbackCommand.Next))
        advanceTimeBy(SPEECH_SETTLE_TIME)
        runCurrent()

        viewModel.onEvent(RemoteControlEvent.ClearHistoryClicked)

        assertTrue(viewModel.current.history.isEmpty())
    }
}
