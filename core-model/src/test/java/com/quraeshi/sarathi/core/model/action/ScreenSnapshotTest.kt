package com.quraeshi.sarathi.core.model.action

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ScreenSnapshotTest {
    @Test
    fun `password nodes are marked sensitive and excluded from compact text`() {
        val snapshot =
            ScreenSnapshot(
                packageName = "com.example.bank",
                nodes =
                    listOf(
                        node(index = 0, text = "Sign in"),
                        node(index = 1, text = "hunter2", password = true),
                        node(index = 2, text = "Continue", clickable = true),
                    ),
            )

        assertTrue(snapshot.isSensitive)
        assertTrue(snapshot.hasPasswordField)
        val compact = snapshot.toCompactText()
        assertFalse(compact.contains("hunter2"))
        assertTrue(compact.contains("Sign in"))
        assertTrue(compact.contains("Continue"))
    }

    @Test
    fun `secure windows are sensitive even without password fields`() {
        val snapshot = ScreenSnapshot(isSecure = true, nodes = listOf(node(index = 0, text = "Pay")))
        assertTrue(snapshot.isSensitive)
        assertFalse(snapshot.hasPasswordField)
    }

    @Test
    fun `compact text respects the character budget`() {
        val nodes = (0 until 200).map { index -> node(index = index, text = "Row $index with a longer label") }

        val compact = ScreenSnapshot(nodes = nodes).toCompactText(maxChars = 300)

        assertTrue(compact.length <= 300, "compact text was ${compact.length} characters")
    }

    @Test
    fun `empty snapshots render a stable message`() {
        assertEquals("No visible nodes.", ScreenSnapshot().toCompactText())
    }

    @Test
    fun `node labels fall back from text to description to view id`() {
        assertEquals("Search", node(index = 0, text = "Search").label())
        assertEquals(
            "Search",
            node(index = 0, text = null, contentDescription = "Search").label(),
        )
        assertEquals(
            "com.app:id/search",
            node(index = 0, text = null, contentDescription = null, viewId = "com.app:id/search").label(),
        )
    }

    @Test
    fun `bounds expose centres and reject inverted sizes`() {
        val bounds = NodeBounds(left = 100, top = 200, right = 300, bottom = 400)

        assertEquals(200, bounds.width)
        assertEquals(200, bounds.height)
        assertEquals(200, bounds.centerX)
        assertEquals(300, bounds.centerY)
        assertFalse(bounds.isEmpty)
        assertTrue(NodeBounds(10, 10, 10, 10).isEmpty)
    }

    private fun node(
        index: Int,
        text: String? = null,
        contentDescription: String? = null,
        viewId: String? = null,
        clickable: Boolean = false,
        password: Boolean = false,
    ): NodeSnapshot =
        NodeSnapshot(
            index = index,
            text = text,
            contentDescription = contentDescription,
            viewId = viewId,
            clickable = clickable,
            password = password,
            bounds = NodeBounds(0, 0, 100, 100),
        )
}
