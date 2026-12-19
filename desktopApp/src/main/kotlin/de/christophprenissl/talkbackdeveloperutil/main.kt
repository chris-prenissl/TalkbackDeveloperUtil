package de.christophprenissl.talkbackdeveloperutil

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import de.christophprenissl.talkbackdeveloperutil.core.di.coreModule
import de.christophprenissl.talkbackdeveloperutil.core.di.jvmProcessModule
import de.christophprenissl.talkbackdeveloperutil.presentation.presentationModule
import org.koin.compose.KoinApplication
import org.koin.dsl.koinConfiguration

private const val DEVELOPER_APK_RELATIVE_PATH = "Projects/android/talkback/build/outputs/apk/phone/debug/talkback-phone-debug.apk"

fun main() = application {
    val adbPath = System.getenv("ADB_PATH") ?: "adb"
    val defaultApkPath = "${System.getProperty("user.home")}/$DEVELOPER_APK_RELATIVE_PATH"
    KoinApplication(
        configuration = koinConfiguration { modules(jvmProcessModule, coreModule(adbPath), presentationModule(defaultApkPath)) },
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
