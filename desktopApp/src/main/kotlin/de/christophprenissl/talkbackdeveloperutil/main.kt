package de.christophprenissl.talkbackdeveloperutil

import androidx.compose.runtime.remember
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import de.christophprenissl.talkbackdeveloperutil.core.data.process.JvmProcessRunner
import de.christophprenissl.talkbackdeveloperutil.core.di.createTalkbackUseCases
import de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol.RemoteControlPresenter

private const val DEVELOPER_APK_RELATIVE_PATH = "Projects/android/talkback/build/outputs/apk/phone/debug/talkback-phone-debug.apk"

fun main() = application {
    val useCases = remember { createTalkbackUseCases(JvmProcessRunner(), System.getenv("ADB_PATH") ?: "adb") }
    val defaultApkPath = "${System.getProperty("user.home")}/$DEVELOPER_APK_RELATIVE_PATH"
    Window(
        onCloseRequest = ::exitApplication,
        title = "TalkBack Remote",
        state = rememberWindowState(size = DpSize(1000.dp, 760.dp)),
    ) {
        App { scope -> RemoteControlPresenter(useCases, scope, defaultApkPath) }
    }
}
