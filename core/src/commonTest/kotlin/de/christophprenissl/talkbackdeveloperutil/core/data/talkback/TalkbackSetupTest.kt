package de.christophprenissl.talkbackdeveloperutil.core.data.talkback

import de.christophprenissl.talkbackdeveloperutil.core.data.adb.AdbClient
import de.christophprenissl.talkbackdeveloperutil.core.data.process.ProcessResult
import de.christophprenissl.talkbackdeveloperutil.core.data.process.ProcessRunner
import de.christophprenissl.talkbackdeveloperutil.core.domain.FailureKind
import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackStatus
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

private class SettingsRunner(
    var enabledServices: String,
    var packages: String = "",
    var installsRejectedForSignature: Int = 0,
) : ProcessRunner {
    val shellCommands = mutableListOf<String>()
    val rawCommands = mutableListOf<List<String>>()

    override suspend fun run(command: List<String>, timeoutMillis: Long): ProcessResult {
        val shell = command.dropWhile { it != "shell" }.drop(1).singleOrNull()
        if (shell == null) {
            rawCommands += command
            val rejected = "install" in command && installsRejectedForSignature > 0
            if (rejected) {
                installsRejectedForSignature--
                return ProcessResult(1, "", "Failure [INSTALL_FAILED_UPDATE_INCOMPATIBLE: signatures do not match]")
            }
            return ProcessResult(0, "Performing Streamed Install\nSuccess", "")
        }
        shellCommands += shell
        return when {
            shell.startsWith("settings get secure enabled_accessibility_services") -> ProcessResult(0, enabledServices, "")
            shell.startsWith("pm list packages") -> ProcessResult(0, packages, "")
            else -> ProcessResult(0, "", "")
        }
    }
}

class TalkbackSetupTest {
    private val stock = TalkbackSetup.STOCK_TALKBACK_SERVICE
    private val developer = TalkbackSetup.DEVELOPER_TALKBACK_SERVICE

    private fun setup(runner: SettingsRunner) = TalkbackSetup(AdbClient(runner, serial = "emu"))

    @Test
    fun parsesNullAndColonSeparatedServices() {
        assertEquals(AccessibilityServices.parse("null\n"), emptyList())
        assertEquals(listOf("a/b", "c/d"), AccessibilityServices.parse("a/b:c/d\n"))
    }

    @Test
    fun statusReportsInstalledAndEnabledServices() = runTest {
        val runner = SettingsRunner(enabledServices = "$stock\n", packages = "package:com.android.talkback\n")

        assertEquals(TalkbackStatus(developerTalkbackInstalled = true, developerTalkbackEnabled = false, stockEnabled = true), setup(runner).status())
    }

    @Test
    fun enablingDeveloperTalkbackReplacesStockAndKeepsOtherServices() = runTest {
        val runner = SettingsRunner(enabledServices = "$stock:other/Service")

        setup(runner).setDeveloperTalkbackEnabled(true)

        assertEquals(
            listOf(
                "settings get secure enabled_accessibility_services",
                "settings put secure enabled_accessibility_services other/Service:$developer",
                "settings put secure accessibility_enabled 1",
            ),
            runner.shellCommands,
        )
    }

    @Test
    fun disablingLastServiceClearsSetting() = runTest {
        val runner = SettingsRunner(enabledServices = developer)

        setup(runner).setDeveloperTalkbackEnabled(false)

        assertEquals(
            listOf(
                "settings get secure enabled_accessibility_services",
                "settings delete secure enabled_accessibility_services",
                "settings put secure accessibility_enabled 0",
            ),
            runner.shellCommands,
        )
    }

    @Test
    fun installGrantsPermissionsAndReplaces() = runTest {
        val runner = SettingsRunner(enabledServices = "null")

        val result = setup(runner).installDeveloperTalkback("/tmp/talkback.apk", replaceIfSignedDifferently = false)

        assertEquals(Outcome.Success(Unit), result)
        assertEquals(listOf("adb", "-s", "emu", "install", "-r", "-g", "/tmp/talkback.apk"), runner.rawCommands.single())
    }

    @Test
    fun installReportsASignatureMismatchWithoutReplacingUnlessAsked() = runTest {
        val runner = SettingsRunner(enabledServices = developer, installsRejectedForSignature = 1)

        val result = setup(runner).installDeveloperTalkback("/tmp/talkback.apk", replaceIfSignedDifferently = false)

        assertEquals(FailureKind.SignatureMismatch, (result as Outcome.Failure).kind)
        assertEquals(1, runner.rawCommands.size)
        assertEquals(emptyList(), runner.shellCommands)
    }

    @Test
    fun installReplacesAnApkSignedWithAnotherKeyAndTurnsTheServiceBackOn() = runTest {
        val runner = SettingsRunner(enabledServices = "$developer:other/Service", installsRejectedForSignature = 1)

        val result = setup(runner).installDeveloperTalkback("/tmp/talkback.apk", replaceIfSignedDifferently = true)

        assertEquals(Outcome.Success(Unit), result)
        assertEquals(
            listOf("install", "uninstall", "install"),
            runner.rawCommands.map { command -> command.first { it == "install" || it == "uninstall" } },
        )
        assertEquals(
            "settings put secure enabled_accessibility_services other/Service:$developer",
            runner.shellCommands.single { it.endsWith(developer) },
        )
    }

    @Test
    fun installKeepsTheServiceOffWhenItWasOff() = runTest {
        val runner = SettingsRunner(enabledServices = "null", installsRejectedForSignature = 1)

        val result = setup(runner).installDeveloperTalkback("/tmp/talkback.apk", replaceIfSignedDifferently = true)

        assertEquals(Outcome.Success(Unit), result)
        assertFalse(runner.shellCommands.any { it.endsWith(developer) })
    }

    @Test
    fun uninstallDisablesTheServiceThenRemovesThePackage() = runTest {
        val runner = SettingsRunner(enabledServices = "$developer:other/Service")

        val result = setup(runner).uninstallDeveloperTalkback()

        assertEquals(Outcome.Success(Unit), result)
        assertEquals(
            listOf(
                "settings get secure enabled_accessibility_services",
                "settings put secure enabled_accessibility_services other/Service",
                "settings put secure accessibility_enabled 1",
            ),
            runner.shellCommands,
        )
        assertEquals(listOf("uninstall", "com.android.talkback"), runner.rawCommands.single().takeLast(2))
    }
}
