package de.christophprenissl.talkbackdeveloperutil

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import de.christophprenissl.talkbackdeveloperutil.core.data.adb.AdbLocator
import de.christophprenissl.talkbackdeveloperutil.core.di.coreModule
import de.christophprenissl.talkbackdeveloperutil.core.di.jvmPlatformModule
import de.christophprenissl.talkbackdeveloperutil.presentation.presentationModule
import de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol.ClipboardWriter
import de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol.LogExporter
import de.christophprenissl.talkbackdeveloperutil.ui.theme.Strings
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.KoinApplication
import org.koin.dsl.koinConfiguration
import org.koin.dsl.module
import talkbackdeveloperutil.desktopapp.generated.resources.Res
import talkbackdeveloperutil.desktopapp.generated.resources.app_icon

private val desktopModule = module {
    single<LogExporter> { AwtLogExporter() }
    single<ClipboardWriter> { AwtClipboardWriter() }
}

fun main() = application {
    val adbPath = AdbLocator().locate()
    KoinApplication(
        configuration = koinConfiguration { modules(jvmPlatformModule, coreModule(adbPath), presentationModule, desktopModule) },
    ) {
        Window(
            onCloseRequest = ::exitApplication,
            title = Strings.App.TITLE,
            icon = painterResource(Res.drawable.app_icon),
            state = rememberWindowState(size = DpSize(1000.dp, 760.dp)),
        ) {
            App()
        }
    }
}
