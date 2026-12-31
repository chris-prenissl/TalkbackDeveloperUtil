package de.christophprenissl.talkbackdeveloperutil.core.di

import de.christophprenissl.talkbackdeveloperutil.core.data.process.ProcessResult
import de.christophprenissl.talkbackdeveloperutil.core.data.process.ProcessRunner
import de.christophprenissl.talkbackdeveloperutil.core.data.process.ProcessStreamer
import de.christophprenissl.talkbackdeveloperutil.core.data.talkback.TalkbackDevices
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.DeveloperApkSource
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.McpServerInstaller
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.SettingsRepository
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.TalkbackRepository
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.ConnectDevice
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.GetDevices
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.GetFocusedNode
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.GetMcpServerStatus
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.GetScreenReport
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.GetTalkbackStatus
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.InstallDeveloperTalkback
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.InstallMcpServer
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.ObserveSettings
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.PerformTalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.ReadTalkbackEvents
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.SetDeveloperTalkbackEnabled
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.SetSpeechMuted
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.TakeScreenshot
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.UninstallDeveloperTalkback
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.UpdateSettings
import de.christophprenissl.talkbackdeveloperutil.core.testing.FakeAdbDevice
import de.christophprenissl.talkbackdeveloperutil.core.testing.FakeDeveloperApkSource
import de.christophprenissl.talkbackdeveloperutil.core.testing.FakeMcpServerInstaller
import de.christophprenissl.talkbackdeveloperutil.core.testing.FakeSettingsRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest
import org.koin.dsl.koinApplication
import org.koin.dsl.module

private class ListedDevicesRunner : ProcessRunner {
    val commands = mutableListOf<List<String>>()

    override suspend fun run(command: List<String>, timeoutMillis: Long): ProcessResult {
        commands += command
        return ProcessResult(0, "List of devices attached\nemu\tdevice model:Pixel_9\n", "")
    }
}

class CoreModuleTest {
    private val runner = ListedDevicesRunner()
    private val koin = koinApplication {
        modules(
            module {
                single<ProcessRunner> { runner }
                single<ProcessStreamer> { FakeAdbDevice() }
                single<SettingsRepository> { FakeSettingsRepository() }
                single<DeveloperApkSource> { FakeDeveloperApkSource() }
                single<McpServerInstaller> { FakeMcpServerInstaller() }
            },
            coreModule(adbPath = "custom-adb"),
        )
    }.koin

    @Test
    fun resolvesEveryUseCaseAndTheRepository() {
        koin.get<TalkbackRepository>()
        koin.get<TalkbackDevices>()
        koin.get<GetDevices>()
        koin.get<ConnectDevice>()
        koin.get<PerformTalkbackCommand>()
        koin.get<GetTalkbackStatus>()
        koin.get<SetDeveloperTalkbackEnabled>()
        koin.get<SetSpeechMuted>()
        koin.get<InstallDeveloperTalkback>()
        koin.get<GetFocusedNode>()
        koin.get<ReadTalkbackEvents>()
        koin.get<GetScreenReport>()
        koin.get<TakeScreenshot>()
        koin.get<ObserveSettings>()
        koin.get<GetMcpServerStatus>()
        koin.get<InstallMcpServer>()
        koin.get<UninstallDeveloperTalkback>()
        koin.get<UpdateSettings>()
    }

    @Test
    fun usesTheConfiguredAdbPath() = runTest {
        val devices = koin.get<GetDevices>()()

        assertEquals(listOf("emu"), devices.map { it.serial })
        assertEquals(listOf("custom-adb", "devices", "-l"), runner.commands.single())
    }
}
