package de.christophprenissl.talkbackdeveloperutil.ui.remotecontrol

import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackCommand
import kotlin.test.Test
import kotlin.test.assertEquals

class CommandPresentationTest {
    @Test
    fun everyCommandHasExactlyOneButton() {
        val presented = commandGroups.flatMap { it.commands }
        assertEquals(TalkbackCommand.entries.toSet(), presented.toSet())
        assertEquals(presented.size, presented.toSet().size)
    }
}
