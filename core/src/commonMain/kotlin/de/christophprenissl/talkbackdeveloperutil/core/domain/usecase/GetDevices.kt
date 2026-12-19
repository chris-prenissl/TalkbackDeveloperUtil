package de.christophprenissl.talkbackdeveloperutil.core.domain.usecase

import de.christophprenissl.talkbackdeveloperutil.core.domain.model.Device
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.DeviceRepository

class GetDevices(private val deviceRepository: DeviceRepository) {
    suspend operator fun invoke(): List<Device> = deviceRepository.devices()
}
