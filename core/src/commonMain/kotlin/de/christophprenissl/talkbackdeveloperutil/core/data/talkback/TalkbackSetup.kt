package de.christophprenissl.talkbackdeveloperutil.core.data.talkback

import de.christophprenissl.talkbackdeveloperutil.core.data.adb.AdbClient
import de.christophprenissl.talkbackdeveloperutil.core.domain.FailureKind
import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackStatus

object AccessibilityServices {
    private const val SEPARATOR = ":"

    fun parse(settingsOutput: String): List<String> =
        settingsOutput.trim()
            .takeUnless { it == "null" }
            .orEmpty()
            .split(SEPARATOR)
            .filter { it.isNotBlank() }

    fun serialize(services: List<String>): String = services.joinToString(SEPARATOR)
}

class TalkbackSetup(private val adb: AdbClient) {
    companion object {
        const val DEVELOPER_TALKBACK_PACKAGE = "com.android.talkback"
        const val DEVELOPER_TALKBACK_SERVICE =
            "com.android.talkback/com.google.android.marvin.talkback.TalkBackService"
        const val STOCK_TALKBACK_SERVICE =
            "com.google.android.marvin.talkback/com.google.android.marvin.talkback.TalkBackService"
        private const val ENABLED_SERVICES_KEY = "enabled_accessibility_services"
        private const val ACCESSIBILITY_ENABLED_KEY = "accessibility_enabled"
        private const val INSTALL_TIMEOUT_MILLIS = 180_000L
        private const val UNINSTALL_TIMEOUT_MILLIS = 60_000L
        private const val SIGNATURE_MISMATCH = "INSTALL_FAILED_UPDATE_INCOMPATIBLE"
    }

    suspend fun status(): TalkbackStatus {
        val services = enabledServices()
        return TalkbackStatus(
            developerTalkbackInstalled = isDeveloperTalkbackInstalled(),
            developerTalkbackEnabled = DEVELOPER_TALKBACK_SERVICE in services,
            stockEnabled = STOCK_TALKBACK_SERVICE in services,
        )
    }

    suspend fun setDeveloperTalkbackEnabled(enabled: Boolean): Outcome<Unit> {
        val current = enabledServices()
        val updated =
            if (enabled) (current - STOCK_TALKBACK_SERVICE - DEVELOPER_TALKBACK_SERVICE) + DEVELOPER_TALKBACK_SERVICE
            else current - DEVELOPER_TALKBACK_SERVICE
        return writeEnabledServices(updated)
    }

    suspend fun installDeveloperTalkback(apkPath: String, replaceIfSignedDifferently: Boolean): Outcome<Unit> {
        val first = runInstall(apkPath)
        val mismatched = first is Outcome.Failure && first.kind == FailureKind.SignatureMismatch
        return if (mismatched && replaceIfSignedDifferently) reinstallWithNewSignature(apkPath, first) else first
    }

    private suspend fun reinstallWithNewSignature(apkPath: String, mismatch: Outcome<Unit>): Outcome<Unit> {
        val wasEnabled = DEVELOPER_TALKBACK_SERVICE in enabledServices()
        if (uninstallDeveloperTalkback() is Outcome.Failure) return mismatch
        val reinstalled = runInstall(apkPath)
        if (reinstalled is Outcome.Success && wasEnabled) return setDeveloperTalkbackEnabled(true)
        return reinstalled
    }

    private suspend fun runInstall(apkPath: String): Outcome<Unit> {
        val result = adb.execute("install", "-r", "-g", apkPath, timeoutMillis = INSTALL_TIMEOUT_MILLIS)
        val installed = result.isSuccess && result.stdout.contains("Success")
        if (installed) return Outcome.Success(Unit)
        val reason = result.stderr.ifBlank { result.stdout }.trim().ifBlank { "adb install failed" }
        val kind = if (SIGNATURE_MISMATCH in reason) FailureKind.SignatureMismatch else FailureKind.Other
        return Outcome.Failure(reason, kind)
    }

    suspend fun uninstallDeveloperTalkback(): Outcome<Unit> {
        val disabled = setDeveloperTalkbackEnabled(false)
        if (disabled is Outcome.Failure) return disabled
        val result = adb.execute("uninstall", DEVELOPER_TALKBACK_PACKAGE, timeoutMillis = UNINSTALL_TIMEOUT_MILLIS)
        val uninstalled = result.isSuccess && result.stdout.contains("Success")
        return if (uninstalled) Outcome.Success(Unit)
        else Outcome.Failure(result.stderr.ifBlank { result.stdout }.trim().ifBlank { "adb uninstall failed" })
    }

    private suspend fun isDeveloperTalkbackInstalled(): Boolean =
        adb.shell("pm list packages $DEVELOPER_TALKBACK_PACKAGE").stdout.lineSequence()
            .any { it.trim() == "package:$DEVELOPER_TALKBACK_PACKAGE" }

    private suspend fun enabledServices(): List<String> =
        AccessibilityServices.parse(adb.shell("settings get secure $ENABLED_SERVICES_KEY").stdout)

    private suspend fun writeEnabledServices(services: List<String>): Outcome<Unit> {
        val serviceSetting = if (services.isEmpty()) "settings delete secure $ENABLED_SERVICES_KEY"
        else "settings put secure $ENABLED_SERVICES_KEY ${AccessibilityServices.serialize(services)}"
        val accessibilityFlag = if (services.isEmpty()) 0 else 1
        val results = listOf(serviceSetting, "settings put secure $ACCESSIBILITY_ENABLED_KEY $accessibilityFlag")
            .map { adb.shell(it) }
        val failed = results.firstOrNull { !it.isSuccess }
        return if (failed == null) Outcome.Success(Unit)
        else Outcome.Failure(failed.stderr.ifBlank { "adb exited with ${failed.exitCode}" }.trim())
    }
}
