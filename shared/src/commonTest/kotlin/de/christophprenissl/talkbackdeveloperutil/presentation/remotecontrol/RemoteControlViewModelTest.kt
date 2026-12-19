package de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.AppSettings
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.Device
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.McpServerStatus
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackEvent
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackStatus
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.DeveloperApkSource
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.DeviceRepository
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.McpServerInstaller
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.SettingsRepository
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.TalkbackRepository
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.ConnectDevice
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.GetDevices
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.GetMcpServerStatus
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.GetTalkbackStatus
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.InstallDeveloperTalkback
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.InstallMcpServer
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.ObserveSettings
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.PerformTalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.ResolveDevice
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.SetDeveloperTalkbackEnabled
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.UninstallDeveloperTalkback
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.UpdateSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

private class FakeSettings : SettingsRepository {
    private val mutableSettings = MutableStateFlow(AppSettings())

    override val settings: StateFlow<AppSettings> = mutableSettings.asStateFlow()

    override fun update(transform: (AppSettings) -> AppSettings) {
        mutableSettings.value = transform(mutableSettings.value)
    }
}

private class FakeApkSource : DeveloperApkSource {
    override suspend fun localPath(): Outcome<String> = Outcome.Success("/bundled.apk")
}

private class FakeLogExporter(var result: ExportResult = ExportResult.Saved("/exported.txt")) : LogExporter {
    val exports = mutableListOf<Pair<String, String>>()

    override suspend fun export(suggestedFileName: String, content: String): ExportResult {
        exports += suggestedFileName to content
        return result
    }
}

private class FakeMcpInstaller : McpServerInstaller {
    var installed = false

    override fun status() = McpServerStatus("/mcp/talkback-mcp", installed)

    override suspend fun install(): Outcome<McpServerStatus> {
        installed = true
        return Outcome.Success(status())
    }
}

private class FakeClipboard : ClipboardWriter {
    val copied = mutableListOf<String>()

    override fun copy(text: String) {
        copied += text
    }
}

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

    override suspend fun uninstallDeveloperTalkback(serial: String): Outcome<Unit> {
        calls += "uninstall $serial"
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
    private val settings = FakeSettings()
    private val exporter = FakeLogExporter()
    private val mcpInstaller = FakeMcpInstaller()
    private val clipboard = FakeClipboard()
    private val messages = mutableListOf<String>()

    private fun TestScope.createViewModel(): RemoteControlViewModel {
        val resolve = ResolveDevice(devices)
        val viewModel = RemoteControlViewModel(
            getDevices = GetDevices(devices),
            connectDevice = ConnectDevice(talkback),
            performCommand = PerformTalkbackCommand(resolve, talkback),
            getStatus = GetTalkbackStatus(resolve, talkback),
            setDeveloperTalkbackEnabled = SetDeveloperTalkbackEnabled(resolve, talkback),
            installDeveloperTalkback = InstallDeveloperTalkback(resolve, talkback, FakeApkSource()),
            uninstallDeveloperTalkback = UninstallDeveloperTalkback(resolve, talkback),
            observeSettings = ObserveSettings(settings),
            updateSettings = UpdateSettings(settings),
            logExporter = exporter,
            getMcpServerStatus = GetMcpServerStatus(mcpInstaller),
            installMcpServer = InstallMcpServer(mcpInstaller),
            clipboardWriter = clipboard,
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
    fun installUsesBundledApkWithoutAnyPathAndReportsSuccess() = runTest {
        val viewModel = createViewModel()

        viewModel.onEvent(RemoteControlEvent.InstallClicked)
        runCurrent()

        assertTrue("install /bundled.apk" in talkback.calls)
        assertEquals(listOf("Developer TalkBack installed."), messages)
        assertTrue(viewModel.current.setup.canInstall)
        assertEquals(BUNDLED_APK_SOURCE, viewModel.current.setup.apkSource)
    }

    @Test
    fun customApkPathIsReportedAsInstallSource() = runTest {
        val viewModel = createViewModel()

        viewModel.onEvent(RemoteControlEvent.ApkPathOverrideChanged("/custom.apk"))
        runCurrent()

        assertEquals("/custom.apk", viewModel.current.settings.apkPathOverride)
        assertEquals(CUSTOM_APK_SOURCE, viewModel.current.setup.apkSource)
    }

    @Test
    fun hidingTheLogKeepsRecordingSpeech() = runTest {
        val viewModel = createViewModel()
        assertTrue(viewModel.current.settings.showTalkbackLog)

        viewModel.onEvent(RemoteControlEvent.ShowTalkbackLogChanged(false))
        viewModel.onEvent(RemoteControlEvent.CommandClicked(TalkbackCommand.Next))
        advanceTimeBy(SPEECH_SETTLE_TIME)
        runCurrent()

        assertFalse(viewModel.current.settings.showTalkbackLog)
        assertEquals(1, viewModel.current.history.size)
    }

    @Test
    fun exportWritesEveryEntryOldestFirstWithCommandName() = runTest {
        val viewModel = createViewModel()
        viewModel.onEvent(RemoteControlEvent.CommandClicked(TalkbackCommand.Next))
        advanceTimeBy(SPEECH_SETTLE_TIME)
        runCurrent()

        viewModel.onEvent(RemoteControlEvent.ExportLogClicked)
        runCurrent()

        val [fileName, content] = exporter.exports.single()
        assertTrue(fileName.startsWith("talkback-log-") && fileName.endsWith(".txt"))
        assertTrue(content.contains("| ${TalkbackCommand.Next.wireName} |"))
        assertEquals(listOf("Exported to /exported.txt"), messages)
    }

    @Test
    fun exportWithoutHistoryOnlyTellsTheUser() = runTest {
        val viewModel = createViewModel()

        viewModel.onEvent(RemoteControlEvent.ExportLogClicked)
        runCurrent()

        assertTrue(exporter.exports.isEmpty())
        assertEquals(listOf("Nothing to export yet."), messages)
    }

    @Test
    fun cancelledExportStaysSilent() = runTest {
        exporter.result = ExportResult.Cancelled
        val viewModel = createViewModel()
        viewModel.onEvent(RemoteControlEvent.CommandClicked(TalkbackCommand.Next))
        advanceTimeBy(SPEECH_SETTLE_TIME)
        runCurrent()

        viewModel.onEvent(RemoteControlEvent.ExportLogClicked)
        runCurrent()

        assertTrue(messages.isEmpty())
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

    @Test
    fun openingMcpSetupShowsClientsAndInstallState() = runTest {
        val viewModel = createViewModel()

        viewModel.onEvent(RemoteControlEvent.McpSetupOpened)

        assertTrue(viewModel.current.mcp.isVisible)
        assertFalse(viewModel.current.mcp.isInstalled)
        assertEquals("Install MCP server", viewModel.current.mcp.installLabel)
        assertEquals(8, viewModel.current.mcp.clients.size)
        assertTrue(viewModel.current.mcp.clients.all { it.snippet.contains("/mcp/talkback-mcp") })
    }

    @Test
    fun installingMcpServerMarksItInstalled() = runTest {
        val viewModel = createViewModel()
        viewModel.onEvent(RemoteControlEvent.McpSetupOpened)

        viewModel.onEvent(RemoteControlEvent.InstallMcpServerClicked)
        runCurrent()

        assertTrue(viewModel.current.mcp.isInstalled)
        assertFalse(viewModel.current.mcp.isInstalling)
        assertEquals("Reinstall MCP server", viewModel.current.mcp.installLabel)
        assertEquals(listOf("MCP server installed."), messages)
    }

    @Test
    fun copyBeforeInstallOnlyTellsTheUser() = runTest {
        val viewModel = createViewModel()
        viewModel.onEvent(RemoteControlEvent.McpSetupOpened)

        viewModel.onEvent(RemoteControlEvent.CopyMcpConfigClicked("cursor"))
        runCurrent()

        assertTrue(clipboard.copied.isEmpty())
        assertEquals(listOf("Install the MCP server first."), messages)
    }

    @Test
    fun copyPutsTheClientSnippetOnTheClipboard() = runTest {
        mcpInstaller.installed = true
        val viewModel = createViewModel()
        viewModel.onEvent(RemoteControlEvent.McpSetupOpened)

        viewModel.onEvent(RemoteControlEvent.CopyMcpConfigClicked("claude-code"))
        runCurrent()

        assertEquals(listOf("claude mcp add --scope user talkback -- '/mcp/talkback-mcp'"), clipboard.copied)
        assertEquals(listOf("Copied Claude Code config."), messages)
    }

    @Test
    fun dismissingHidesTheMcpDialog() = runTest {
        val viewModel = createViewModel()
        viewModel.onEvent(RemoteControlEvent.McpSetupOpened)

        viewModel.onEvent(RemoteControlEvent.McpSetupDismissed)

        assertFalse(viewModel.current.mcp.isVisible)
    }

    @Test
    fun uninstallRemovesTheDeveloperTalkbackAndReportsSuccess() = runTest {
        val viewModel = createViewModel()
        assertTrue(viewModel.current.setup.canUninstall)

        viewModel.onEvent(RemoteControlEvent.UninstallClicked)
        runCurrent()

        assertTrue("uninstall emulator-5554" in talkback.calls)
        assertEquals(listOf("Developer TalkBack uninstalled."), messages)
    }

    @Test
    fun uninstallIsUnavailableWithoutDevice() = runTest {
        devices.devices = listOf(Device("phone", null, "unauthorized"))
        val viewModel = createViewModel()

        assertFalse(viewModel.current.setup.canUninstall)
    }
}
