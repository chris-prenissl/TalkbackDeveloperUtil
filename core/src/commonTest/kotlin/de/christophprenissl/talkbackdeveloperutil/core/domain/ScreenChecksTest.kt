package de.christophprenissl.talkbackdeveloperutil.core.domain

import de.christophprenissl.talkbackdeveloperutil.core.domain.model.FocusedNode
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.NodeBounds
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.ScreenIssue
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.ScreenSnapshot
import kotlin.test.Test
import kotlin.test.assertEquals

class ScreenChecksTest {
    private val large = NodeBounds(100, 100, 300, 300)

    private fun button(label: String?, bounds: NodeBounds = large) =
        FocusedNode(contentDescription = label, bounds = bounds, isClickable = true)

    private fun issuesOf(vararg nodes: FocusedNode): List<Set<ScreenIssue>> =
        ScreenChecks.check(ScreenSnapshot(nodes.toList(), density = 2f, bounds = NodeBounds(0, 0, 1000, 2000)))
            .nodes.map { it.issues }

    @Test
    fun clickableWithoutAnyLabelIsReported() {
        assertEquals(listOf(setOf(ScreenIssue.MissingLabel)), issuesOf(button(null)))
    }

    @Test
    fun labelFromChildrenOrAHintIsEnough() {
        assertEquals(
            listOf(emptySet(), emptySet()),
            issuesOf(button(null).copy(descendantText = "Card"), button(null).copy(hint = "Game title")),
        )
    }

    @Test
    fun targetBelow48DpIsReportedUnlessTheScreenCutsItOff() {
        assertEquals(
            listOf(setOf(ScreenIssue.SmallTarget), emptySet(), emptySet()),
            issuesOf(
                button("A", NodeBounds(100, 100, 190, 300)),
                button("B", NodeBounds(100, 100, 196, 196)),
                button("C", NodeBounds(100, 1950, 300, 2000)),
            ),
        )
    }

    @Test
    fun repeatedLabelsOfClickablesAreReported() {
        assertEquals(
            listOf(setOf(ScreenIssue.DuplicateLabel), setOf(ScreenIssue.DuplicateLabel), emptySet()),
            issuesOf(button("Favorite"), button("Favorite"), FocusedNode(text = "Favorite")),
        )
    }

    @Test
    fun staticTextIsNotChecked() {
        assertEquals(listOf(emptySet()), issuesOf(FocusedNode(bounds = NodeBounds(10, 10, 12, 12))))
    }
}
