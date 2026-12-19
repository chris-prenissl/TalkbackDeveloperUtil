package de.christophprenissl.talkbackdeveloperutil.core.adb

sealed interface DeviceSelection {
    data class Selected(val serial: String) : DeviceSelection
    data class Unavailable(val reason: String) : DeviceSelection
}

object DeviceSelector {
    fun select(devices: List<AdbDevice>, requestedSerial: String?): DeviceSelection {
        val ready = devices.filter { it.isReady }
        if (requestedSerial != null) {
            return if (ready.any { it.serial == requestedSerial }) {
                DeviceSelection.Selected(requestedSerial)
            } else {
                DeviceSelection.Unavailable("Device $requestedSerial is not connected and ready.")
            }
        }
        return when (ready.size) {
            0 -> DeviceSelection.Unavailable("No adb device is connected and ready.")
            1 -> DeviceSelection.Selected(ready.single().serial)
            else -> DeviceSelection.Unavailable(
                "Several devices are connected, pass a serial: ${ready.joinToString { it.serial }}"
            )
        }
    }
}
