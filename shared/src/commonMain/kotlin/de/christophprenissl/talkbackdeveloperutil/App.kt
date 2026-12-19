package de.christophprenissl.talkbackdeveloperutil

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol.RemoteControlViewModel
import de.christophprenissl.talkbackdeveloperutil.ui.remotecontrol.RemoteControlScreen
import de.christophprenissl.talkbackdeveloperutil.ui.theme.TalkbackTheme
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun App() {
    TalkbackTheme {
        val viewModel = koinViewModel<RemoteControlViewModel>()
        val state by viewModel.state.collectAsState()
        RemoteControlScreen(state = state, messages = viewModel.messages, onEvent = viewModel::onEvent)
    }
}
