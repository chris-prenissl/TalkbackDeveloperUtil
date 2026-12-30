package de.christophprenissl.talkbackdeveloperutil.core.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals

class FocusedNodeTest {
    @Test
    fun attributesListOnlyWhatTheNodeProvides() {
        val node = FocusedNode(
            className = "android.widget.Button",
            ancestorIds = listOf("checkout_pay", "checkout"),
            contentDescription = "Pay\nnow",
            bounds = NodeBounds(1, 2, 3, 4),
            isClickable = true,
        )

        assertEquals("Button", node.simpleClassName)
        assertEquals(
            listOf(
                NodeAttribute("ancestorIds", "checkout_pay < checkout"),
                NodeAttribute("contentDescription", "Pay\\nnow"),
                NodeAttribute("clickable", "true"),
                NodeAttribute("isPassword", "false"),
                NodeAttribute("heading", "false"),
                NodeAttribute("enabled", "true"),
                NodeAttribute("bounds", "[1,2][3,4]"),
            ),
            node.attributes,
        )
    }
}
