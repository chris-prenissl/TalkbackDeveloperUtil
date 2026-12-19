package de.christophprenissl.talkbackdeveloperutil.core.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TalkbackCommandTest {
    @Test
    fun everyWireNameRoundTrips() {
        TalkbackCommand.entries.forEach { assertEquals(it, TalkbackCommand.fromWireName(it.wireName)) }
        assertNull(TalkbackCommand.fromWireName("bogus"))
        assertEquals(25, TalkbackCommand.entries.size)
    }
}
