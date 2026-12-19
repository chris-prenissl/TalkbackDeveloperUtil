package de.christophprenissl.talkbackdeveloperutil.core.domain.usecase

import de.christophprenissl.talkbackdeveloperutil.core.domain.model.AppSettings
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.StateFlow

class ObserveSettings(private val settingsRepository: SettingsRepository) {
    operator fun invoke(): StateFlow<AppSettings> = settingsRepository.settings
}
