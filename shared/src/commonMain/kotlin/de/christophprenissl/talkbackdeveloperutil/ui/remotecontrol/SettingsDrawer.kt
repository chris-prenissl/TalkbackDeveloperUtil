package de.christophprenissl.talkbackdeveloperutil.ui.remotecontrol

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol.SettingsItem

@Composable
fun SettingsDrawer(
    settings: SettingsItem,
    onShowTalkbackLogChange: (Boolean) -> Unit,
    onApkPathOverrideChange: (String) -> Unit,
    onExportLog: () -> Unit,
) {
    ModalDrawerSheet {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Settings", style = MaterialTheme.typography.titleLarge)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Show TalkBack log", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Hiding it keeps recording, so you can still export.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = settings.showTalkbackLog, onCheckedChange = onShowTalkbackLogChange)
            }
            OutlinedTextField(
                value = settings.apkPathOverride,
                onValueChange = onApkPathOverrideChange,
                label = { Text("Custom developer APK") },
                supportingText = { Text("Leave empty to install the bundled build.") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            HorizontalDivider()
            NavigationDrawerItem(
                label = { Text("Export TalkBack log") },
                icon = { Icon(Icons.Rounded.FileDownload, contentDescription = null) },
                selected = false,
                onClick = onExportLog,
            )
        }
    }
}
