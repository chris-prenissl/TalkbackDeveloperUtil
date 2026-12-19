package de.christophprenissl.talkbackdeveloperutil

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import de.christophprenissl.talkbackdeveloperutil.core.remote.TalkbackController
import de.christophprenissl.talkbackdeveloperutil.remotecontrol.RemoteControlModel
import de.christophprenissl.talkbackdeveloperutil.remotecontrol.RemoteControlScreen

@Composable
fun App(controller: TalkbackController, defaultApkPath: String) {
    val colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
    MaterialTheme(colorScheme = colorScheme) {
        val scope = rememberCoroutineScope()
        val model = remember(controller) { RemoteControlModel(controller, scope, defaultApkPath) }
        RemoteControlScreen(model)
    }
}
