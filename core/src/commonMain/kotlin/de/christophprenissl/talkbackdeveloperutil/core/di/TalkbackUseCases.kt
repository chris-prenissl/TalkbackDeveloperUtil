package de.christophprenissl.talkbackdeveloperutil.core.di

import de.christophprenissl.talkbackdeveloperutil.core.data.adb.AdbClient
import de.christophprenissl.talkbackdeveloperutil.core.data.adb.AdbDeviceRepository
import de.christophprenissl.talkbackdeveloperutil.core.data.process.ProcessRunner
import de.christophprenissl.talkbackdeveloperutil.core.data.talkback.AdbTalkbackRepository
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.GetDevices
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.GetTalkbackStatus
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.InstallDeveloperTalkback
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.PerformTalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.ReadTalkbackEvents
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.ResolveDevice
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.SetDeveloperTalkbackEnabled

class TalkbackUseCases(
    val getDevices: GetDevices,
    val performCommand: PerformTalkbackCommand,
    val getStatus: GetTalkbackStatus,
    val setDeveloperTalkbackEnabled: SetDeveloperTalkbackEnabled,
    val installDeveloperTalkback: InstallDeveloperTalkback,
    val readEvents: ReadTalkbackEvents,
)

fun createTalkbackUseCases(runner: ProcessRunner, adbPath: String = "adb"): TalkbackUseCases {
    val adb = AdbClient(runner, adbPath)
    val deviceRepository = AdbDeviceRepository(adb)
    val talkbackRepository = AdbTalkbackRepository(adb)
    val resolveDevice = ResolveDevice(deviceRepository)
    return TalkbackUseCases(
        getDevices = GetDevices(deviceRepository),
        performCommand = PerformTalkbackCommand(resolveDevice, talkbackRepository),
        getStatus = GetTalkbackStatus(resolveDevice, talkbackRepository),
        setDeveloperTalkbackEnabled = SetDeveloperTalkbackEnabled(resolveDevice, talkbackRepository),
        installDeveloperTalkback = InstallDeveloperTalkback(resolveDevice, talkbackRepository),
        readEvents = ReadTalkbackEvents(resolveDevice, talkbackRepository),
    )
}
