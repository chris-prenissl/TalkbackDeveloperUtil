package de.christophprenissl.talkbackdeveloperutil.presentation

import de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol.RemoteControlViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val presentationModule: Module = module {
    viewModel {
        RemoteControlViewModel(
            getDevices = get(),
            connectDevice = get(),
            performCommand = get(),
            getStatus = get(),
            setDeveloperTalkbackEnabled = get(),
            setSpeechMuted = get(),
            installDeveloperTalkback = get(),
            uninstallDeveloperTalkback = get(),
            observeSettings = get(),
            updateSettings = get(),
            logExporter = get(),
            getMcpServerStatus = get(),
            installMcpServer = get(),
            clipboardWriter = get(),
        )
    }
}
