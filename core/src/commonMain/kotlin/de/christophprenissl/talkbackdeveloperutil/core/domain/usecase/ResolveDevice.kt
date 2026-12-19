package de.christophprenissl.talkbackdeveloperutil.core.domain.usecase

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.DeviceRepository

class ResolveDevice(private val deviceRepository: DeviceRepository) {
    suspend operator fun invoke(requestedSerial: String? = null): Outcome<String> {
        val ready = deviceRepository.devices().filter { it.isReady }
        if (requestedSerial != null) {
            return if (ready.any { it.serial == requestedSerial }) {
                Outcome.Success(requestedSerial)
            } else {
                Outcome.Failure("Device $requestedSerial is not connected and ready.")
            }
        }
        return when (ready.size) {
            0 -> Outcome.Failure("No adb device is connected and ready.")
            1 -> Outcome.Success(ready.single().serial)
            else -> Outcome.Failure("Several devices are connected, pass a serial: ${ready.joinToString { it.serial }}")
        }
    }
}
