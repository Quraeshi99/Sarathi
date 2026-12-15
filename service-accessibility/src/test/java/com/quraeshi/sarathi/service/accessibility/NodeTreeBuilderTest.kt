package com.quraeshi.sarathi.service.accessibility

import com.quraeshi.sarathi.core.model.action.NodeBounds
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NodeTreeBuilderTest {
    @Test
    fun `flattens the tree breadth first and assigns indexes`() {
        val root =
            FakeNode(
                text = "root",
                children =
                    listOf(
                        FakeNode(text = "first", children = listOf(FakeNode(text = "first-child"))),
                        FakeNode(text = "second"),
                    ),
            )

        val snapshot = NodeTreeBuilder().build(root)

        assertEquals(listOf("root", "first", "second", "first-child"), snapshot.map { node -> node.text })
        assertEquals(listOf(0, 1, 2, 3), snapshot.map { node -> node.index })
    }

    @Test
    fun `invisible nodes and their subtrees are skipped`() {
        val root =
            FakeNode(
                text = "root",
                children =
                    listOf(
                        FakeNode(
                            text = "hidden",
                            isVisibleToUser = false,
                            children = listOf(FakeNode(text = "ghost")),
                        ),
                        FakeNode(text = "shown"),
                    ),
            )

        val snapshot = NodeTreeBuilder().build(root)

        assertEquals(listOf("root", "shown"), snapshot.map { node -> node.text })
    }

    @Test
    fun `the node count is capped`() {
        val root = FakeNode(text = "root", children = List(10) { index -> FakeNode(text = "child-$index") })

        val snapshot = NodeTreeBuilder(maxNodes = 4).build(root)

        assertEquals(4, snapshot.size)
    }

    @Test
    fun `password fields keep the flag and drop their text`() {
        val root =
            FakeNode(
                text = "Password",
                contentDescription = "Account password",
                isPassword = true,
                children = listOf(FakeNode(text = "nested", isPassword = true)),
            )

        val snapshot = NodeTreeBuilder().build(root)

        assertTrue(snapshot.all { node -> node.password })
        assertNull(snapshot.first().text)
        assertNull(snapshot.first().contentDescription)
    }

    @Test
    fun `long labels are truncated`() {
        val root = FakeNode(text = "a".repeat(500))

        val snapshot = NodeTreeBuilder(maxLabelChars = 50).build(root)

        assertEquals(50, snapshot.single().text?.length)
    }

    @Test
    fun `blank labels become null`() {
        val root = FakeNode(text = "   ")

        assertNull(NodeTreeBuilder().build(root).single().text)
    }

    @Test
    fun `flags and bounds are preserved`() {
        val root =
            FakeNode(
                text = "Search",
                viewIdResourceName = "com.example:id/search",
                className = "android.widget.Button",
                bounds = NodeBounds(10, 20, 110, 120),
                isClickable = true,
                isEnabled = false,
                isFocused = true,
            )

        val node = NodeTreeBuilder().build(root).single()

        assertEquals("com.example:id/search", node.viewId)
        assertEquals("android.widget.Button", node.className)
        assertEquals(NodeBounds(10, 20, 110, 120), node.bounds)
        assertTrue(node.clickable)
        assertTrue(node.focused)
        assertTrue(!node.enabled)
    }

    /** Test double for a framework node; every visual flag is opt-in. */
    private data class FakeNode(
        override val text: String? = null,
        override val contentDescription: String? = null,
        override val viewIdResourceName: String? = null,
        override val className: String? = null,
        override val isPassword: Boolean = false,
        override val isClickable: Boolean = false,
        override val isEditable: Boolean = false,
        override val isScrollable: Boolean = false,
        override val isFocused: Boolean = false,
        override val isEnabled: Boolean = true,
        override val isVisibleToUser: Boolean = true,
        override val bounds: NodeBounds = NodeBounds(0, 0, 10, 10),
        val children: List<FakeNode> = emptyList(),
    ) : AccessibilityNode {
        override val childCount: Int
            get() = children.size

        override fun childAt(index: Int): AccessibilityNode? = children.getOrNull(index)
    }
}
