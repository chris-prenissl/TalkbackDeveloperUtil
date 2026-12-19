package de.christophprenissl.talkbackdeveloperutil.ui.remotecontrol

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol.McpClientItem
import de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol.McpSetupItem
import de.christophprenissl.talkbackdeveloperutil.ui.theme.Dimens
import de.christophprenissl.talkbackdeveloperutil.ui.theme.Strings

@Composable
fun McpSetupDialog(
    mcp: McpSetupItem,
    onInstall: () -> Unit,
    onCopy: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = Dimens.DialogMaxWidth),
        title = { Text(Strings.Mcp.TITLE) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = Dimens.DialogContentMaxHeight).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Dimens.SectionSpacing),
            ) {
                InstallSection(mcp, onInstall)
                HorizontalDivider()
                Text(Strings.Mcp.INTRO, style = MaterialTheme.typography.bodyMedium)
                mcp.clients.forEach { client ->
                    ClientConfig(client, canCopy = mcp.isInstalled, onCopy = { onCopy(client.id) })
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(Strings.Mcp.CLOSE) } },
    )
}

@Composable
private fun InstallSection(mcp: McpSetupItem, onInstall: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.ItemSpacing)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.PanelSpacing)) {
            if (mcp.isInstalled) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = Strings.Mcp.INSTALLED, tint = MaterialTheme.colorScheme.primary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (mcp.isInstalled) Strings.Mcp.INSTALLED else Strings.Mcp.NOT_INSTALLED,
                    style = MaterialTheme.typography.titleSmall,
                )
                HelperText(mcp.launcherPath, fontFamily = FontFamily.Monospace)
            }
            FilledTonalButton(onClick = onInstall, enabled = !mcp.isInstalling) {
                if (mcp.isInstalling) {
                    CircularProgressIndicator(modifier = Modifier.size(Dimens.IconSmall), strokeWidth = Dimens.ProgressStroke)
                } else {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(Dimens.IconSmall))
                }
                Text(mcp.installLabel, modifier = Modifier.padding(start = Dimens.ItemSpacing))
            }
        }
        HelperText(Strings.Mcp.JAVA_HINT)
    }
}

@Composable
private fun ClientConfig(client: McpClientItem, canCopy: Boolean, onCopy: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(Dimens.CompactPadding),
            verticalArrangement = Arrangement.spacedBy(Dimens.ItemSpacing),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(client.name, style = MaterialTheme.typography.titleSmall)
                    HelperText(client.location)
                }
                client.deepLink?.let { link ->
                    TextButton(onClick = { uriHandler.openUri(link) }, enabled = canCopy) {
                        Text(Strings.Mcp.addTo(client.name))
                    }
                }
            }
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceSmall)) {
                SelectionContainer(modifier = Modifier.weight(1f)) {
                    Text(client.snippet, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                }
                IconButton(onClick = onCopy, enabled = canCopy) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = Strings.Mcp.copyConfig(client.name))
                }
            }
        }
    }
}
