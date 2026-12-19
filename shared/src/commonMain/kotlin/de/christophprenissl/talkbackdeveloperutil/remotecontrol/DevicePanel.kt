package de.christophprenissl.talkbackdeveloperutil.remotecontrol

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.christophprenissl.talkbackdeveloperutil.core.adb.AdbDevice

@Composable
fun DevicePanel(
    devices: List<AdbDevice>,
    selectedSerial: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Devices", style = MaterialTheme.typography.titleMedium)
            if (devices.isEmpty()) {
                Text(
                    "No devices found. Connect one over USB or start an emulator.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    devices.forEach { device ->
                        FilterChip(
                            selected = device.serial == selectedSerial,
                            onClick = { onSelect(device.serial) },
                            enabled = device.isReady,
                            label = { Text(device.chipLabel()) },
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
}

private val AdbDevice.isEmulator: Boolean get() = serial.startsWith("emulator-")

private fun AdbDevice.chipLabel(): String {
    val name = details["model"]?.replace('_', ' ') ?: serial
    val suffix = if (isReady) serial else state
    return if (name == serial) suffix.takeIf { !isReady } ?.let { "$serial ($it)" } ?: serial else "$name · $suffix"
}
