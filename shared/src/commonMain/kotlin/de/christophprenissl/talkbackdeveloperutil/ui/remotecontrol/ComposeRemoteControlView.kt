package de.christophprenissl.talkbackdeveloperutil.ui.remotecontrol

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol.RemoteControlContract
import de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol.RemoteControlViewState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

class ComposeRemoteControlView : RemoteControlContract.View {
    var state by mutableStateOf(RemoteControlViewState())
        private set

    private val messageChannel = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = messageChannel.receiveAsFlow()

    override fun render(state: RemoteControlViewState) {
        this.state = state
    }

    override fun showMessage(message: String) {
        messageChannel.trySend(message)
    }
}
