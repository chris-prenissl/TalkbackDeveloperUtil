package de.christophprenissl.talkbackdeveloperutil

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol.RemoteControlContract
import de.christophprenissl.talkbackdeveloperutil.ui.remotecontrol.ComposeRemoteControlView
import de.christophprenissl.talkbackdeveloperutil.ui.remotecontrol.RemoteControlScreen
import kotlinx.coroutines.CoroutineScope

@Composable
fun App(createPresenter: (CoroutineScope) -> RemoteControlContract.Presenter) {
    val colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
    MaterialTheme(colorScheme = colorScheme) {
        val scope = rememberCoroutineScope()
        val view = remember { ComposeRemoteControlView() }
        val presenter = remember(scope) { createPresenter(scope) }
        DisposableEffect(presenter) {
            presenter.attach(view)
            onDispose { presenter.detach() }
        }
        RemoteControlScreen(state = view.state, messages = view.messages, presenter = presenter)
    }
}
