package de.christophprenissl.talkbackdeveloperutil.ui.remotecontrol

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Accessibility
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol.SetupItem
import de.christophprenissl.talkbackdeveloperutil.ui.theme.Dimens
import de.christophprenissl.talkbackdeveloperutil.ui.theme.Strings

@Composable
fun SetupPanel(
    setup: SetupItem,
    onToggle: () -> Unit,
    onInstall: () -> Unit,
    onUninstall: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Panel(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.PanelSpacing)) {
            Icon(Icons.Rounded.Accessibility, contentDescription = null, modifier = Modifier.size(Dimens.IconLarge))
            Column(modifier = Modifier.weight(1f)) {
                Text(Strings.Setup.TITLE, style = MaterialTheme.typography.titleMedium)
                HelperText(setup.summary)
            }
            Switch(
                checked = setup.isDeveloperTalkbackOn,
                onCheckedChange = { onToggle() },
                enabled = setup.canToggle,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.PanelSpacing)) {
            HelperText(Strings.Setup.installSource(setup.apkSource), modifier = Modifier.weight(1f))
            OutlinedButton(onClick = onUninstall, enabled = setup.canUninstall) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(Dimens.IconSmall))
                Text(Strings.Setup.UNINSTALL, modifier = Modifier.padding(start = Dimens.ItemSpacing))
            }
            FilledTonalButton(onClick = onInstall, enabled = setup.canInstall) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(Dimens.IconSmall))
                Text(setup.installLabel, modifier = Modifier.padding(start = Dimens.ItemSpacing))
            }
        }
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(Dimens.ItemSpacing)) {
            Icon(
                Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(Dimens.IconSmall),
            )
            HelperText(Strings.Setup.DEBUG_ONLY_WARNING)
        }
    }
}
