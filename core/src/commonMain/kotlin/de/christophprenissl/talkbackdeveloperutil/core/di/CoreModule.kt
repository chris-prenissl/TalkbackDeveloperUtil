package de.christophprenissl.talkbackdeveloperutil.core.di

import de.christophprenissl.talkbackdeveloperutil.core.data.adb.AdbClient
import de.christophprenissl.talkbackdeveloperutil.core.data.adb.AdbDeviceRepository
import de.christophprenissl.talkbackdeveloperutil.core.data.talkback.AdbTalkbackRepository
import de.christophprenissl.talkbackdeveloperutil.core.data.talkback.TalkbackDevices
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.DeviceRepository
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
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.ResolveDevice
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.SetDeveloperTalkbackEnabled
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.SetSpeechMuted
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.TakeScreenshot
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.UninstallDeveloperTalkback
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.UpdateSettings
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.dsl.onClose

fun coreModule(adbPath: String = "adb"): Module = module {
    single { AdbClient(get(), adbPath) }
    single<DeviceRepository> { AdbDeviceRepository(get()) }
    single { TalkbackDevices(get()) }
    single<TalkbackRepository> { AdbTalkbackRepository(get(), get(), adbPath) } onClose { (it as? AutoCloseable)?.close() }

    factory { ResolveDevice(get()) }
    factory { GetDevices(get()) }
    factory { ConnectDevice(get()) }
    factory { PerformTalkbackCommand(get(), get()) }
    factory { GetTalkbackStatus(get(), get()) }
    factory { SetDeveloperTalkbackEnabled(get(), get()) }
    factory { SetSpeechMuted(get(), get()) }
    factory { InstallDeveloperTalkback(get(), get(), get()) }
    factory { UninstallDeveloperTalkback(get(), get()) }
    factory { ObserveSettings(get()) }
    factory { UpdateSettings(get()) }
    factory { GetFocusedNode(get(), get()) }
    factory { ReadTalkbackEvents(get(), get()) }
    factory { GetScreenReport(get(), get()) }
    factory { TakeScreenshot(get(), get()) }
    factory { GetMcpServerStatus(get()) }
    factory { InstallMcpServer(get()) }
}
