package de.christophprenissl.talkbackdeveloperutil.ui.remotecontrol

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol.DeviceItem
import de.christophprenissl.talkbackdeveloperutil.ui.theme.Dimens
import de.christophprenissl.talkbackdeveloperutil.ui.theme.Strings

@Composable
fun DevicePanel(
    devices: List<DeviceItem>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Panel(modifier = modifier) {
        Text(Strings.Devices.TITLE, style = MaterialTheme.typography.titleMedium)
        if (devices.isEmpty()) {
            HelperText(Strings.Devices.EMPTY)
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Dimens.ItemSpacing),
                verticalArrangement = Arrangement.spacedBy(Dimens.ItemSpacing),
            ) {
                devices.forEach { device ->
                    FilterChip(
                        selected = device.isSelected,
                        onClick = { onSelect(device.serial) },
                        enabled = device.isSelectable,
                        label = { Text(device.label) },
                        leadingIcon = {
                            Icon(
                                if (device.isEmulator) Icons.Rounded.DeveloperMode else Icons.Rounded.PhoneAndroid,
                                contentDescription = null,
                                modifier = Modifier.size(FilterChipDefaults.IconSize),
                            )
                        },
                    )
                }
            }
        }
    }
}
