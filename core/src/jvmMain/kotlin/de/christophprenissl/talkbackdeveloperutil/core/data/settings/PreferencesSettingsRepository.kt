package de.christophprenissl.talkbackdeveloperutil.core.data.settings

import de.christophprenissl.talkbackdeveloperutil.core.domain.model.AppSettings
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.prefs.Preferences

class PreferencesSettingsRepository(
    private val preferences: Preferences = Preferences.userRoot().node(DEFAULT_NODE),
) : SettingsRepository {
    private companion object {
        const val DEFAULT_NODE = "de/christophprenissl/talkbackdeveloperutil"
        const val SHOW_TALKBACK_LOG_KEY = "showTalkbackLog"
        const val APK_PATH_OVERRIDE_KEY = "apkPathOverride"
    }

    private val mutableSettings = MutableStateFlow(load())

    override val settings: StateFlow<AppSettings> = mutableSettings.asStateFlow()

    override fun update(transform: (AppSettings) -> AppSettings) {
        val updated = transform(mutableSettings.value)
        preferences.putBoolean(SHOW_TALKBACK_LOG_KEY, updated.showTalkbackLog)
        preferences.put(APK_PATH_OVERRIDE_KEY, updated.apkPathOverride)
        mutableSettings.value = updated
    }

    private fun load() = AppSettings(
        showTalkbackLog = preferences.getBoolean(SHOW_TALKBACK_LOG_KEY, true),
        apkPathOverride = preferences.get(APK_PATH_OVERRIDE_KEY, ""),
    )
}
