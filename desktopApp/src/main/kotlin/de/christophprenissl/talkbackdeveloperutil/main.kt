package de.christophprenissl.talkbackdeveloperutil

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import de.christophprenissl.talkbackdeveloperutil.core.JvmProcessRunner
import de.christophprenissl.talkbackdeveloperutil.core.remote.TalkbackController

private const val DEVELOPER_APK_RELATIVE_PATH = "Projects/android/talkback/build/outputs/apk/phone/debug/talkback-phone-debug.apk"

fun main() = application {
    val controller = TalkbackController(JvmProcessRunner(), System.getenv("ADB_PATH") ?: "adb")
    val defaultApkPath = "${System.getProperty("user.home")}/$DEVELOPER_APK_RELATIVE_PATH"
    Window(
        onCloseRequest = ::exitApplication,
        title = "TalkBack Remote",
        state = rememberWindowState(size = DpSize(1000.dp, 760.dp)),
    ) {
        App(controller, defaultApkPath)
    }
}
