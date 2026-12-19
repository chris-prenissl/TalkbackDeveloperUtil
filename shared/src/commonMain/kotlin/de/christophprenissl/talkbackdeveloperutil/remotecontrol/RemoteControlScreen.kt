package de.christophprenissl.talkbackdeveloperutil.remotecontrol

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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun RemoteControlScreen(model: RemoteControlModel) {
    val state by model.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(model) {
        while (true) {
            model.refreshNow()
            delay(DEVICE_POLL_MILLIS.milliseconds)
        }
    }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            model.dismissMessage()
        }
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("TalkBack Remote") },
                    actions = {
                        IconButton(onClick = model::refresh) {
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
                DevicePanel(state.devices, state.selectedSerial, onSelect = model::select)
                SetupPanel(
                    status = state.status,
                    canControl = state.canControl,
                    isBusy = state.isBusy,
                    apkPath = state.apkPath,
                    onApkPathChange = model::updateApkPath,
                    onToggle = model::toggleDeveloperTalkback,
                    onInstall = model::installDeveloperTalkback,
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
                        ControlPanel(enabled = state.canControl, onCommand = model::send)
                    }
                    SpeechPanel(
                        history = state.history,
                        onClear = model::clearHistory,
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
                    SpeechPanel(history = state.history, onClear = model::clearHistory)
                    ControlPanel(enabled = state.canControl, onCommand = model::send)
                }
            }
        }
    }
}

private const val DEVICE_POLL_MILLIS = 3_000L
private const val WIDE_CONTROLS_WEIGHT = 1.7f
private val WIDE_LAYOUT_MIN_WIDTH = 840.dp
