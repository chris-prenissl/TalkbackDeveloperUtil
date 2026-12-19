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
import de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol.SettingsItem
import de.christophprenissl.talkbackdeveloperutil.ui.theme.Dimens
import de.christophprenissl.talkbackdeveloperutil.ui.theme.Strings

@Composable
fun SettingsDrawer(
    settings: SettingsItem,
    onShowTalkbackLogChange: (Boolean) -> Unit,
    onApkPathOverrideChange: (String) -> Unit,
    onExportLog: () -> Unit,
) {
    ModalDrawerSheet {
        Column(
            modifier = Modifier.padding(Dimens.PanelPadding),
            verticalArrangement = Arrangement.spacedBy(Dimens.SectionSpacing),
        ) {
            Text(Strings.Settings.TITLE, style = MaterialTheme.typography.titleLarge)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.PanelSpacing),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(Strings.Settings.SHOW_LOG, style = MaterialTheme.typography.bodyLarge)
                    HelperText(Strings.Settings.SHOW_LOG_HINT)
                }
                Switch(checked = settings.showTalkbackLog, onCheckedChange = onShowTalkbackLogChange)
            }
            OutlinedTextField(
                value = settings.apkPathOverride,
                onValueChange = onApkPathOverrideChange,
                label = { Text(Strings.Settings.CUSTOM_APK_LABEL) },
                supportingText = { Text(Strings.Settings.CUSTOM_APK_HINT) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            HorizontalDivider()
            NavigationDrawerItem(
                label = { Text(Strings.Settings.EXPORT_LOG) },
                icon = { Icon(Icons.Rounded.FileDownload, contentDescription = null) },
                selected = false,
                onClick = onExportLog,
            )
        }
    }
}
