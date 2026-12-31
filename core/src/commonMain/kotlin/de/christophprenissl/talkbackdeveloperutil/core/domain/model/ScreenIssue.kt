package de.christophprenissl.talkbackdeveloperutil.core.domain.model

enum class ScreenIssue { MissingLabel, SmallTarget, DuplicateLabel }

data class CheckedNode(val node: FocusedNode, val issues: Set<ScreenIssue> = emptySet())

data class ScreenReport(val nodes: List<CheckedNode>, val canScrollForward: Boolean = false)
