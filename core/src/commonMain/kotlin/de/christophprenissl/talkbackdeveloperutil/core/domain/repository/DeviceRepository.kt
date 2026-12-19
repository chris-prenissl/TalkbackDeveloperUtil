package de.christophprenissl.talkbackdeveloperutil.core.domain.repository

import de.christophprenissl.talkbackdeveloperutil.core.domain.model.Device

interface DeviceRepository {
    suspend fun devices(): List<Device>
}
