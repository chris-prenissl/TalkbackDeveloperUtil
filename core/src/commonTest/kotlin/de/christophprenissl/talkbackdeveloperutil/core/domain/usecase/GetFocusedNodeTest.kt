package de.christophprenissl.talkbackdeveloperutil.core.domain.usecase

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.FocusedNode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class GetFocusedNodeTest {
    private val devices = FakeDeviceRepository(listOf(readyDevice("emu")))

    @Test
    fun returnsTheFocusedNodeOfTheOnlyReadyDevice() = runTest {
        val node = FocusedNode(resourceId = "checkout_pay")
        val talkback = FakeTalkbackRepository(backgroundScope).apply { focusAfterSend = node }

        val outcome = GetFocusedNode(ResolveDevice(devices), talkback)()

        assertEquals(Outcome.Success(node), outcome)
        assertEquals(listOf("focusedNode emu 1"), talkback.calls)
    }

    @Test
    fun ancestorDepthStaysWithinItsLimits() = runTest {
        val talkback = FakeTalkbackRepository(backgroundScope)
        val getFocusedNode = GetFocusedNode(ResolveDevice(devices), talkback)

        getFocusedNode(ancestorDepth = -1)
        getFocusedNode(ancestorDepth = 1000)

        assertEquals(listOf("focusedNode emu 0", "focusedNode emu 50"), talkback.calls)
    }
}
