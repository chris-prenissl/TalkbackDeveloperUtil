package de.christophprenissl.talkbackdeveloperutil.core.data.talkback

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.DeveloperApkSource
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class BundledDeveloperApkSource(
    private val settingsRepository: SettingsRepository,
    private val extractionDirectory: File = File(System.getProperty("java.io.tmpdir"), "talkback-developer-util"),
) : DeveloperApkSource {
    private companion object {
        const val RESOURCE_PATH = "/talkback/developer-talkback.apk"
        const val EXTRACTED_FILE_NAME = "developer-talkback.apk"
        const val MISSING_BUNDLE_MESSAGE =
            "This app was started without the developer TalkBack build. Start it through Gradle, which builds it from third_party/talkback, or set a custom APK path in the settings menu."
    }

    override suspend fun localPath(): Outcome<String> = withContext(Dispatchers.IO) {
        val override = settingsRepository.settings.value.apkPathOverride.trim()
        if (override.isNotEmpty()) customApk(override) else extractBundledApk()
    }

    private fun customApk(path: String): Outcome<String> =
        if (File(path).isFile) Outcome.Success(path) else Outcome.Failure("Custom APK not found: $path")

    private fun extractBundledApk(): Outcome<String> {
        val bundled = BundledDeveloperApkSource::class.java.getResourceAsStream(RESOURCE_PATH)
            ?: return Outcome.Failure(MISSING_BUNDLE_MESSAGE)
        extractionDirectory.mkdirs()
        val target = File(extractionDirectory, EXTRACTED_FILE_NAME)
        bundled.use { input -> target.outputStream().use { output -> input.copyTo(output) } }
        return Outcome.Success(target.absolutePath)
    }
}
