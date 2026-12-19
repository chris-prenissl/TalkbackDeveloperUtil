package de.christophprenissl.talkbackdeveloperutil.core.data.talkback

import de.christophprenissl.talkbackdeveloperutil.core.data.settings.PreferencesSettingsRepository
import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import kotlinx.coroutines.test.runTest
import java.io.File
import java.nio.file.Files
import java.util.UUID
import java.util.prefs.Preferences
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class BundledDeveloperApkSourceTest {
    private val node: Preferences = Preferences.userRoot().node("talkback-developer-util-test-${UUID.randomUUID()}")
    private val settings = PreferencesSettingsRepository(node)
    private val directory: File = Files.createTempDirectory("apk-source-test").toFile()
    private val source = BundledDeveloperApkSource(settings, directory)

    @AfterTest
    fun cleanUp() {
        node.removeNode()
        directory.deleteRecursively()
    }

    @Test
    fun existingCustomApkWinsOverTheBundledOne() = runTest {
        val custom = File(directory, "custom.apk").apply { writeText("apk") }
        settings.update { it.copy(apkPathOverride = custom.absolutePath) }

        assertEquals(Outcome.Success(custom.absolutePath), source.localPath())
    }

    @Test
    fun missingCustomApkFails() = runTest {
        settings.update { it.copy(apkPathOverride = "/does/not/exist.apk") }

        val outcome = source.localPath()

        assertIs<Outcome.Failure>(outcome)
        assertTrue(outcome.message.contains("/does/not/exist.apk"))
    }

    @Test
    fun bundledApkIsExtractedWhenPresentOtherwiseTheFailureSaysHowToFixIt() = runTest {
        when (val outcome = source.localPath()) {
            is Outcome.Success -> assertTrue(File(outcome.value).length() > 0)
            is Outcome.Failure -> assertTrue(outcome.message.contains("settings menu"))
        }
    }
}
