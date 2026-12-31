package de.christophprenissl.talkbackdeveloperutil.core.domain.usecase

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.CheckedNode
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.FocusedNode
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.ScreenIssue
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.ScreenReport
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.ScreenSnapshot
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.Screenshot
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ScreenUseCasesTest {
    private val resolveDevice = ResolveDevice(FakeDeviceRepository(listOf(readyDevice("emu"))))

    @Test
    fun screenReportHoldsTheCheckedNodes() = runTest {
        val unlabeled = FocusedNode(isClickable = true)
        val talkback = FakeTalkbackRepository(backgroundScope)
        talkback.screenOutcome =
            Outcome.Success(ScreenSnapshot(listOf(unlabeled), density = 1f, canScrollForward = true))

        val expected = ScreenReport(listOf(CheckedNode(unlabeled, setOf(ScreenIssue.MissingLabel))), canScrollForward = true)
        assertEquals(Outcome.Success(expected), GetScreenReport(resolveDevice, talkback)())
    }

    @Test
    fun failedScreenIsPassedOn() = runTest {
        val talkback = FakeTalkbackRepository(backgroundScope)
        talkback.screenOutcome = Outcome.Failure("no window")

        assertEquals(Outcome.Failure("no window"), GetScreenReport(resolveDevice, talkback)())
    }

    @Test
    fun screenshotComesFromTheResolvedDevice() = runTest {
        val talkback = FakeTalkbackRepository(backgroundScope)

        assertEquals(Outcome.Success(Screenshot("cG5n")), TakeScreenshot(resolveDevice, talkback)())
        assertEquals(listOf("screenshot emu"), talkback.calls)
    }
}
