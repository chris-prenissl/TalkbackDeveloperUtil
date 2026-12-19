package de.christophprenissl.talkbackdeveloperutil

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import de.christophprenissl.talkbackdeveloperutil.core.di.coreModule
import de.christophprenissl.talkbackdeveloperutil.core.di.jvmPlatformModule
import de.christophprenissl.talkbackdeveloperutil.presentation.presentationModule
import de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol.ClipboardWriter
import de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol.LogExporter
import org.koin.compose.KoinApplication
import org.koin.dsl.koinConfiguration
import org.koin.dsl.module

private val desktopModule = module {
    single<LogExporter> { AwtLogExporter() }
    single<ClipboardWriter> { AwtClipboardWriter() }
}

fun main() = application {
    val adbPath = System.getenv("ADB_PATH") ?: "adb"
    KoinApplication(
        configuration = koinConfiguration { modules(jvmPlatformModule, coreModule(adbPath), presentationModule, desktopModule) },
    ) {
        Window(
            onCloseRequest = ::exitApplication,
            title = "TalkBack Remote",
            state = rememberWindowState(size = DpSize(1000.dp, 760.dp)),
        ) {
            App()
        }
    }
}
