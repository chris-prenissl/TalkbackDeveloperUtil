package de.christophprenissl.talkbackdeveloperutil.ui.remotecontrol

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol.RemoteControlEvent
import de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol.RemoteControlViewState
import kotlinx.coroutines.flow.Flow

private const val WIDE_CONTROLS_WEIGHT = 1.7f
private val WIDE_LAYOUT_MIN_WIDTH = 840.dp

@Composable
fun RemoteControlScreen(
    state: RemoteControlViewState,
    messages: Flow<String>,
    onEvent: (RemoteControlEvent) -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(messages) {
        messages.collect { snackbarHostState.showSnackbar(it) }
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("TalkBack Remote") },
                    actions = {
                        IconButton(onClick = { onEvent(RemoteControlEvent.RefreshClicked) }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh devices")
                        }
                    },
                )
                if (state.isBusy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        BoxWithConstraints(modifier = Modifier.padding(padding).fillMaxSize()) {
            val deviceAndSetup: @Composable () -> Unit = {
                DevicePanel(state.devices, onSelect = { onEvent(RemoteControlEvent.DeviceSelected(it)) })
                SetupPanel(
                    setup = state.setup,
                    apkPath = state.apkPath,
                    onApkPathChange = { onEvent(RemoteControlEvent.ApkPathChanged(it)) },
                    onToggle = { onEvent(RemoteControlEvent.ToggleDeveloperTalkbackClicked) },
                    onInstall = { onEvent(RemoteControlEvent.InstallClicked) },
                )
            }
            if (maxWidth >= WIDE_LAYOUT_MIN_WIDTH) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(WIDE_CONTROLS_WEIGHT).fillMaxHeight().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        deviceAndSetup()
                        ControlPanel(enabled = state.controlsEnabled, onCommand = { onEvent(RemoteControlEvent.CommandClicked(it)) })
                    }
                    SpeechPanel(
                        history = state.history,
                        onClear = { onEvent(RemoteControlEvent.ClearHistoryClicked) },
                        scrollable = true,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(PaddingValues(12.dp)),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    deviceAndSetup()
                    SpeechPanel(history = state.history, onClear = { onEvent(RemoteControlEvent.ClearHistoryClicked) })
                    ControlPanel(enabled = state.controlsEnabled, onCommand = { onEvent(RemoteControlEvent.CommandClicked(it)) })
                }
            }
        }
    }
}
