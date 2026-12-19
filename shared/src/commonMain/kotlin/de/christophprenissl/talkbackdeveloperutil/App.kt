package de.christophprenissl.talkbackdeveloperutil

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol.RemoteControlViewModel
import de.christophprenissl.talkbackdeveloperutil.ui.remotecontrol.RemoteControlScreen
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun App() {
    val colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
    MaterialTheme(colorScheme = colorScheme) {
        val viewModel = koinViewModel<RemoteControlViewModel>()
        val state by viewModel.state.collectAsState()
        RemoteControlScreen(state = state, messages = viewModel.messages, onEvent = viewModel::onEvent)
    }
}
