package de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol

import de.christophprenissl.talkbackdeveloperutil.core.di.TalkbackUseCases
import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.Device
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackEvent
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackStatus
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.DeviceRepository
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.TalkbackRepository
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.GetDevices
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.GetTalkbackStatus
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.InstallDeveloperTalkback
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.PerformTalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.ReadTalkbackEvents
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.ResolveDevice
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.SetDeveloperTalkbackEnabled
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration

private class FakeDevices(var devices: List<Device>) : DeviceRepository {
    override suspend fun devices(): List<Device> = devices
}

private class FakeTalkback : TalkbackRepository {
    val calls = mutableListOf<String>()
    var spoken = listOf("Wi-Fi")
    var sendOutcome: Outcome<Unit> = Outcome.Success(Unit)
    var status = TalkbackStatus(developerTalkbackInstalled = true, developerTalkbackEnabled = false, stockEnabled = true)

    override suspend fun send(serial: String, command: TalkbackCommand): Outcome<Unit> {
        calls += "send ${command.wireName}"
        return sendOutcome
    }

    override suspend fun awaitSpeech(serial: String, timeout: Duration): List<String> = spoken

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

private class RecordingView : RemoteControlContract.View {
    var state = RemoteControlViewState()
    val messages = mutableListOf<String>()

    override fun render(state: RemoteControlViewState) {
        this.state = state
    }

    override fun showMessage(message: String) {
        messages += message
    }
}

class RemoteControlPresenterTest {
    private val devices = FakeDevices(
        listOf(
            Device("phone", "Pixel_9", "unauthorized"),
            Device("emulator-5554", "Pixel_9", "device"),
        ),
    )
    private val talkback = FakeTalkback()
    private val view = RecordingView()

    private fun TestScope.attachedPresenter(): RemoteControlPresenter {
        val resolve = ResolveDevice(devices)
        val useCases = TalkbackUseCases(
            getDevices = GetDevices(devices),
            performCommand = PerformTalkbackCommand(resolve, talkback),
            getStatus = GetTalkbackStatus(resolve, talkback),
            setDeveloperTalkbackEnabled = SetDeveloperTalkbackEnabled(resolve, talkback),
            installDeveloperTalkback = InstallDeveloperTalkback(resolve, talkback),
            readEvents = ReadTalkbackEvents(resolve, talkback),
        )
        return RemoteControlPresenter(useCases, backgroundScope, defaultApkPath = "/apk").also {
            it.attach(view)
            runCurrent()
        }
    }

    @Test
    fun attachRendersDevicesAndSelectsFirstReadyOne() = runTest {
        attachedPresenter()

        assertEquals(listOf("Pixel 9 · unauthorized", "Pixel 9 · emulator-5554"), view.state.devices.map { it.label })
        assertEquals(listOf(false, true), view.state.devices.map { it.isSelectable })
        assertEquals(listOf(false, true), view.state.devices.map { it.isSelected })
        assertTrue(view.state.controlsEnabled)
    }

    @Test
    fun setupSummaryWarnsThatEnablingReplacesStockTalkback() = runTest {
        attachedPresenter()

        assertEquals("Off. Stock TalkBack is on; turning this on replaces it", view.state.setup.summary)
        assertTrue(view.state.setup.canToggle)
        assertEquals("Update", view.state.setup.installLabel)
    }

    @Test
    fun commandRecordsSpeechInHistory() = runTest {
        val presenter = attachedPresenter()

        presenter.onCommandClicked(TalkbackCommand.Next)
        runCurrent()

        val entry = view.state.history.single()
        assertEquals(TalkbackCommand.Next, entry.command)
        assertEquals(listOf("Wi-Fi"), entry.lines)
        assertFalse(view.state.isBusy)
    }

    @Test
    fun failedCommandShowsMessageAndKeepsHistoryEmpty() = runTest {
        talkback.sendOutcome = Outcome.Failure("no receiver")
        val presenter = attachedPresenter()

        presenter.onCommandClicked(TalkbackCommand.Next)
        runCurrent()

        assertEquals(listOf("no receiver"), view.messages)
        assertTrue(view.state.history.isEmpty())
    }

    @Test
    fun toggleEnablesDeveloperTalkbackAndRefreshesStatus() = runTest {
        val presenter = attachedPresenter()

        presenter.onToggleDeveloperTalkbackClicked()
        runCurrent()

        assertTrue(view.state.setup.isDeveloperTalkbackOn)
        assertEquals("On", view.state.setup.summary)
    }

    @Test
    fun installUsesEditedApkPathAndReportsSuccess() = runTest {
        val presenter = attachedPresenter()

        presenter.onApkPathChanged("/other.apk")
        presenter.onInstallClicked()
        runCurrent()

        assertEquals(listOf("install /other.apk"), talkback.calls)
        assertEquals(listOf("Developer TalkBack installed."), view.messages)
    }

    @Test
    fun withoutReadyDeviceControlsStayDisabled() = runTest {
        devices.devices = listOf(Device("phone", null, "unauthorized"))
        attachedPresenter()

        assertFalse(view.state.controlsEnabled)
        assertEquals("Select a device", view.state.setup.summary)
        assertEquals("phone (unauthorized)", view.state.devices.single().label)
    }

    @Test
    fun clearHistoryEmptiesIt() = runTest {
        val presenter = attachedPresenter()
        presenter.onCommandClicked(TalkbackCommand.Next)
        runCurrent()

        presenter.onClearHistoryClicked()

        assertTrue(view.state.history.isEmpty())
    }
}
