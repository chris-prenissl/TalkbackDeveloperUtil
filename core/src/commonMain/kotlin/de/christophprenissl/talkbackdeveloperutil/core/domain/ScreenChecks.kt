package de.christophprenissl.talkbackdeveloperutil.core.domain

import de.christophprenissl.talkbackdeveloperutil.core.domain.model.CheckedNode
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.FocusedNode
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.NodeBounds
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.ScreenIssue
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.ScreenReport
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.ScreenSnapshot

object ScreenChecks {
    private const val MIN_TARGET_DP = 48
    private const val ROUNDING_TOLERANCE_DP = 0.5f

    fun check(snapshot: ScreenSnapshot): ScreenReport {
        val duplicates = duplicateLabels(snapshot.nodes)
        return ScreenReport(
            nodes = snapshot.nodes.map { CheckedNode(it, issuesOf(it, snapshot, duplicates)) },
            canScrollForward = snapshot.canScrollForward,
        )
    }

    private fun issuesOf(node: FocusedNode, snapshot: ScreenSnapshot, duplicates: Set<String>): Set<ScreenIssue> =
        buildSet {
            if (!node.isClickable) return@buildSet
            if (node.label == null && node.hint == null) add(ScreenIssue.MissingLabel)
            if (isSmall(node.bounds, snapshot)) add(ScreenIssue.SmallTarget)
            if (node.label in duplicates) add(ScreenIssue.DuplicateLabel)
        }

    private fun duplicateLabels(nodes: List<FocusedNode>): Set<String> =
        nodes.filter { it.isClickable }.mapNotNull { it.label }.groupingBy { it }.eachCount().filterValues { it > 1 }.keys

    private fun isSmall(bounds: NodeBounds?, snapshot: ScreenSnapshot): Boolean {
        if (bounds == null || touchesEdge(bounds, snapshot.bounds)) return false
        val minimumPixels = (MIN_TARGET_DP - ROUNDING_TOLERANCE_DP) * snapshot.density
        return bounds.width < minimumPixels || bounds.height < minimumPixels
    }

    private fun touchesEdge(bounds: NodeBounds, screen: NodeBounds?): Boolean =
        screen != null && (
            bounds.left <= screen.left || bounds.top <= screen.top ||
                bounds.right >= screen.right || bounds.bottom >= screen.bottom
            )
}
