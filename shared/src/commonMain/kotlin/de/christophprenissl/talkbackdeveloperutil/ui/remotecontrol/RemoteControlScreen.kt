package de.christophprenissl.talkbackdeveloperutil.ui.remotecontrol

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol.RemoteControlEvent
import de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol.RemoteControlViewState
import de.christophprenissl.talkbackdeveloperutil.ui.theme.Dimens
import de.christophprenissl.talkbackdeveloperutil.ui.theme.McpIcon
import de.christophprenissl.talkbackdeveloperutil.ui.theme.Strings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch


@Composable
fun RemoteControlScreen(
    state: RemoteControlViewState,
    messages: Flow<String>,
    onEvent: (RemoteControlEvent) -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    LaunchedEffect(messages) {
        messages.collect { snackbarHostState.showSnackbar(it) }
    }

    if (state.mcp.isVisible) {
        McpSetupDialog(
            mcp = state.mcp,
            onInstall = { onEvent(RemoteControlEvent.InstallMcpServerClicked) },
            onCopy = { onEvent(RemoteControlEvent.CopyMcpConfigClicked(it)) },
            onDismiss = { onEvent(RemoteControlEvent.McpSetupDismissed) },
        )
    }

    if (state.isReplaceInstallConfirmationVisible) {
        ReplaceInstallDialog(
            onConfirm = { onEvent(RemoteControlEvent.ReplaceInstallConfirmed) },
            onDismiss = { onEvent(RemoteControlEvent.ReplaceInstallDismissed) },
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            SettingsDrawer(
                settings = state.settings,
                onShowTalkbackLogChange = { onEvent(RemoteControlEvent.ShowTalkbackLogChanged(it)) },
                onApkPathOverrideChange = { onEvent(RemoteControlEvent.ApkPathOverrideChanged(it)) },
                onExportLog = {
                    scope.launch { drawerState.close() }
                    onEvent(RemoteControlEvent.ExportLogClicked)
                },
            )
        },
    ) {
        RemoteControlContent(
            state = state,
            snackbarHostState = snackbarHostState,
            onOpenMenu = { scope.launch { drawerState.open() } },
            onEvent = onEvent,
        )
    }
}

@Composable
private fun RemoteControlContent(
    state: RemoteControlViewState,
    snackbarHostState: SnackbarHostState,
    onOpenMenu: () -> Unit,
    onEvent: (RemoteControlEvent) -> Unit,
) {
    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(Strings.App.TITLE) },
                    navigationIcon = {
                        IconButton(onClick = onOpenMenu) {
                            Icon(Icons.Rounded.Menu, contentDescription = Strings.App.OPEN_MENU)
                        }
                    },
                    actions = {
                        IconToggleButton(
                            checked = state.speechMute.isMuted,
                            onCheckedChange = { onEvent(RemoteControlEvent.ToggleSpeechMuteClicked) },
                            enabled = state.speechMute.canToggle,
                        ) {
                            Icon(
                                imageVector = if (state.speechMute.isMuted) {
                                    Icons.AutoMirrored.Rounded.VolumeOff
                                } else {
                                    Icons.AutoMirrored.Rounded.VolumeUp
                                },
                                contentDescription = Strings.App.MUTE_SPEECH,
                            )
                        }
                        IconButton(onClick = { onEvent(RemoteControlEvent.McpSetupOpened) }) {
                            Icon(McpIcon, contentDescription = Strings.App.OPEN_MCP_SETUP)
                        }
                        IconButton(onClick = { onEvent(RemoteControlEvent.RefreshClicked) }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = Strings.App.REFRESH_DEVICES)
                        }
                    },
                )
                if (state.isBusy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        BoxWithConstraints(modifier = Modifier.padding(padding).fillMaxSize()) {
            val showLog = state.isSpeechLogVisible
            val deviceAndSetup: @Composable () -> Unit = {
                DevicePanel(state.devices, onSelect = { onEvent(RemoteControlEvent.DeviceSelected(it)) })
                SetupPanel(
                    setup = state.setup,
                    onToggle = { onEvent(RemoteControlEvent.ToggleDeveloperTalkbackClicked) },
                    onInstall = { onEvent(RemoteControlEvent.InstallClicked) },
                    onUninstall = { onEvent(RemoteControlEvent.UninstallClicked) },
                )
            }
            val speechPanel: @Composable (Modifier, Boolean) -> Unit = { modifier, scrollable ->
                SpeechPanel(
                    history = state.history,
                    onClear = { onEvent(RemoteControlEvent.ClearHistoryClicked) },
                    onExport = { onEvent(RemoteControlEvent.ExportLogClicked) },
                    scrollable = scrollable,
                    modifier = modifier,
                )
            }
            if (maxWidth >= Dimens.WideLayoutMinWidth) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(Dimens.ScreenPadding),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.SectionSpacing),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(if (showLog) Dimens.WIDE_CONTROLS_WEIGHT else 1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(Dimens.SectionSpacing),
                    ) {
                        deviceAndSetup()
                        ControlPanel(enabled = state.controlsEnabled, onCommand = { onEvent(RemoteControlEvent.CommandClicked(it)) })
                    }
                    if (showLog) speechPanel(Modifier.weight(1f).fillMaxHeight(), true)
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Dimens.ScreenPadding),
                    verticalArrangement = Arrangement.spacedBy(Dimens.SectionSpacing),
                ) {
                    deviceAndSetup()
                    ControlPanel(enabled = state.controlsEnabled, onCommand = { onEvent(RemoteControlEvent.CommandClicked(it)) })
                    if (showLog) speechPanel(Modifier, false)
                }
            }
        }
    }
}
