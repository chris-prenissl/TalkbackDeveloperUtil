package de.christophprenissl.talkbackdeveloperutil.core.remote

import de.christophprenissl.talkbackdeveloperutil.core.CommandResult
import de.christophprenissl.talkbackdeveloperutil.core.adb.AdbClient

data class TalkbackStatus(val developerTalkbackInstalled: Boolean, val developerTalkbackEnabled: Boolean, val stockEnabled: Boolean)

object AccessibilityServices {
    fun parse(settingsOutput: String): List<String> =
        settingsOutput.trim()
            .takeUnless { it == "null" }
            .orEmpty()
            .split(SEPARATOR)
            .filter { it.isNotBlank() }

    fun serialize(services: List<String>): String = services.joinToString(SEPARATOR)

    private const val SEPARATOR = ":"
}

class TalkbackSetup(private val adb: AdbClient) {
    suspend fun status(): TalkbackStatus {
        val services = enabledServices()
        return TalkbackStatus(
            developerTalkbackInstalled = isDeveloperTalkbackInstalled(),
            developerTalkbackEnabled = DEVELOPER_TALKBACK_SERVICE in services,
            stockEnabled = STOCK_TALKBACK_SERVICE in services,
        )
    }

    suspend fun setDeveloperTalkbackEnabled(enabled: Boolean): CommandResult {
        val current = enabledServices()
        val updated = if (enabled) (current - STOCK_TALKBACK_SERVICE - DEVELOPER_TALKBACK_SERVICE) + DEVELOPER_TALKBACK_SERVICE else current - DEVELOPER_TALKBACK_SERVICE
        return writeEnabledServices(updated)
    }

    suspend fun installDeveloperTalkback(apkPath: String): CommandResult {
        val result = adb.execute("install", "-r", "-g", apkPath, timeoutMillis = INSTALL_TIMEOUT_MILLIS)
        val installed = result.isSuccess && result.stdout.contains("Success")
        return if (installed) CommandResult.Success("Installed $apkPath")
        else CommandResult.Failure(result.stderr.ifBlank { result.stdout }.trim().ifBlank { "adb install failed" })
    }

    private suspend fun isDeveloperTalkbackInstalled(): Boolean =
        adb.shell("pm list packages $DEVELOPER_TALKBACK_PACKAGE").stdout.lineSequence().any { it.trim() == "package:$DEVELOPER_TALKBACK_PACKAGE" }

    private suspend fun enabledServices(): List<String> =
        AccessibilityServices.parse(adb.shell("settings get secure $ENABLED_SERVICES_KEY").stdout)

    private suspend fun writeEnabledServices(services: List<String>): CommandResult {
        val serviceSetting = if (services.isEmpty()) "settings delete secure $ENABLED_SERVICES_KEY"
        else "settings put secure $ENABLED_SERVICES_KEY ${AccessibilityServices.serialize(services)}"
        val accessibilityFlag = if (services.isEmpty()) 0 else 1
        val results = listOf(serviceSetting, "settings put secure $ACCESSIBILITY_ENABLED_KEY $accessibilityFlag")
            .map { adb.shell(it) }
        val failed = results.firstOrNull { !it.isSuccess }
        return if (failed == null) CommandResult.Success("ok")
        else CommandResult.Failure(failed.stderr.ifBlank { "adb exited with ${failed.exitCode}" }.trim())
    }

    companion object {
        const val DEVELOPER_TALKBACK_PACKAGE = "com.android.talkback"
        const val DEVELOPER_TALKBACK_SERVICE = "com.android.talkback/com.google.android.marvin.talkback.TalkBackService"
        const val STOCK_TALKBACK_SERVICE = "com.google.android.marvin.talkback/com.google.android.marvin.talkback.TalkBackService"
        private const val ENABLED_SERVICES_KEY = "enabled_accessibility_services"
        private const val ACCESSIBILITY_ENABLED_KEY = "accessibility_enabled"
        private const val INSTALL_TIMEOUT_MILLIS = 180_000L
    }
}
