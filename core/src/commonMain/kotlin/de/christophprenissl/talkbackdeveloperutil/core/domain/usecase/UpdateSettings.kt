package de.christophprenissl.talkbackdeveloperutil.core.domain.usecase

import de.christophprenissl.talkbackdeveloperutil.core.domain.model.AppSettings
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.SettingsRepository

class UpdateSettings(private val settingsRepository: SettingsRepository) {
    operator fun invoke(transform: (AppSettings) -> AppSettings) = settingsRepository.update(transform)
}
