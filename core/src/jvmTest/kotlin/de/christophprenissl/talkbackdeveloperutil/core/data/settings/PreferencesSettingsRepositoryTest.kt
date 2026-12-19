package de.christophprenissl.talkbackdeveloperutil.core.data.settings

import de.christophprenissl.talkbackdeveloperutil.core.domain.model.AppSettings
import java.util.UUID
import java.util.prefs.Preferences
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class PreferencesSettingsRepositoryTest {
    private val node: Preferences = Preferences.userRoot().node("talkback-developer-util-test-${UUID.randomUUID()}")

    @AfterTest
    fun removeNode() {
        node.removeNode()
    }

    @Test
    fun startsWithDefaults() {
        assertEquals(AppSettings(), PreferencesSettingsRepository(node).settings.value)
    }

    @Test
    fun updatesAreExposedAndPersisted() {
        val repository = PreferencesSettingsRepository(node)

        repository.update { it.copy(showTalkbackLog = false, apkPathOverride = "/custom.apk") }

        val expected = AppSettings(showTalkbackLog = false, apkPathOverride = "/custom.apk")
        assertEquals(expected, repository.settings.value)
        assertEquals(expected, PreferencesSettingsRepository(node).settings.value)
    }
}
