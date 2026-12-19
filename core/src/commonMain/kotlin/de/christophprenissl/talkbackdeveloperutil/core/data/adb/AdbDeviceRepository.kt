package de.christophprenissl.talkbackdeveloperutil.core.data.adb

import de.christophprenissl.talkbackdeveloperutil.core.domain.model.Device
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.DeviceRepository

class AdbDeviceRepository(private val adb: AdbClient) : DeviceRepository {
    override suspend fun devices(): List<Device> =
        adb.devices().map { Device(serial = it.serial, model = it.details["model"], state = it.state) }
}
