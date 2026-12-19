package de.christophprenissl.talkbackdeveloperutil.presentation

import de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol.RemoteControlViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

fun presentationModule(defaultApkPath: String): Module = module {
    viewModel {
        RemoteControlViewModel(
            getDevices = get(),
            connectDevice = get(),
            performCommand = get(),
            getStatus = get(),
            setDeveloperTalkbackEnabled = get(),
            installDeveloperTalkback = get(),
            defaultApkPath = defaultApkPath,
        )
    }
}
