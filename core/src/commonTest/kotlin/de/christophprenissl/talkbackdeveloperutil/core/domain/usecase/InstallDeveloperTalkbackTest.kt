package de.christophprenissl.talkbackdeveloperutil.core.domain.usecase

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.testing.FakeDeveloperApkSource
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class InstallDeveloperTalkbackTest {
    private val devices = FakeDeviceRepository(listOf(readyDevice("emu")))
    private val apkSource = FakeDeveloperApkSource()

    private fun useCase(talkback: FakeTalkbackRepository) =
        InstallDeveloperTalkback(ResolveDevice(devices), talkback, apkSource)

    @Test
    fun installsTheApkFromTheSourceOnTheResolvedDevice() = runTest {
        val talkback = FakeTalkbackRepository(backgroundScope)

        val outcome = useCase(talkback)()

        assertEquals(Outcome.Success(Unit), outcome)
        assertEquals(listOf("installDeveloperTalkback emu /bundled.apk replace=false"), talkback.calls)
    }

    @Test
    fun replacementIsOnlyRequestedWhenAsked() = runTest {
        val talkback = FakeTalkbackRepository(backgroundScope)

        useCase(talkback)(replaceIfSignedDifferently = true)

        assertEquals(listOf("installDeveloperTalkback emu /bundled.apk replace=true"), talkback.calls)
    }

    @Test
    fun missingApkFailsWithoutInstalling() = runTest {
        apkSource.outcome = Outcome.Failure("No developer TalkBack build is bundled.")
        val talkback = FakeTalkbackRepository(backgroundScope)

        val outcome = useCase(talkback)("emu")

        assertEquals(Outcome.Failure("No developer TalkBack build is bundled."), outcome)
        assertEquals(emptyList(), talkback.calls)
    }
}
