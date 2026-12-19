package de.christophprenissl.talkbackdeveloperutil.remotecontrol

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Accessibility
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.christophprenissl.talkbackdeveloperutil.core.remote.TalkbackStatus

@Composable
fun SetupPanel(
    status: TalkbackStatus?,
    canControl: Boolean,
    isBusy: Boolean,
    apkPath: String,
    onApkPathChange: (String) -> Unit,
    onToggle: () -> Unit,
    onInstall: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Rounded.Accessibility, contentDescription = null, modifier = Modifier.size(28.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Developer TalkBack", style = MaterialTheme.typography.titleMedium)
                    Text(
                        status.summary(canControl),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = status?.developerTalkbackEnabled == true,
                    onCheckedChange = { onToggle() },
                    enabled = canControl && status?.developerTalkbackInstalled == true && !isBusy,
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = apkPath,
                    onValueChange = onApkPathChange,
                    label = { Text("Developer APK") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).widthIn(min = 240.dp),
                )
                FilledTonalButton(
                    onClick = onInstall,
                    enabled = canControl && apkPath.isNotBlank() && !isBusy,
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(if (status?.developerTalkbackInstalled == true) "Update" else "Install", modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

private fun TalkbackStatus?.summary(canControl: Boolean): String = when {
    !canControl -> "Select a device"
    this == null -> "Checking"
    !developerTalkbackInstalled -> "Not installed"
    developerTalkbackEnabled -> "On"
    stockEnabled -> "Off. Stock TalkBack is on; turning this on replaces it"
    else -> "Off"
}
