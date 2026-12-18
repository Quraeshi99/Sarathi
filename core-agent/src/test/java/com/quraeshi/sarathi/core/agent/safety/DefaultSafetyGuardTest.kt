package com.quraeshi.sarathi.core.agent.safety

import com.quraeshi.sarathi.core.model.action.ActionTarget
import com.quraeshi.sarathi.core.model.action.AgentAction
import com.quraeshi.sarathi.core.model.action.KeyAction
import com.quraeshi.sarathi.core.model.action.NodeBounds
import com.quraeshi.sarathi.core.model.action.NodeSnapshot
import com.quraeshi.sarathi.core.model.action.ScreenSnapshot
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class DefaultSafetyGuardTest {
    private val guard = DefaultSafetyGuard()

    @Test
    fun `secure screens are blocked`() {
        val decision = guard.evaluate(AgentAction.Wait(10), snapshot(isSecure = true))
        assertInstanceOf(SafetyDecision.Block::class.java, decision)
    }

    @Test
    fun `targeting a password field is blocked`() {
        val decision =
            guard.evaluate(
                AgentAction.Tap(ActionTarget.Node(text = "Password")),
                snapshot(nodes = listOf(node(text = "Password", password = true))),
            )
        assertInstanceOf(SafetyDecision.Block::class.java, decision)
    }

    @Test
    fun `typing while a password field is visible is blocked`() {
        val decision =
            guard.evaluate(
                AgentAction.TypeText("secret"),
                snapshot(nodes = listOf(node(text = "", password = true))),
            )
        assertInstanceOf(SafetyDecision.Block::class.java, decision)
    }

    @Test
    fun `sending typed text requires confirmation`() {
        val decision =
            guard.evaluate(
                AgentAction.TypeText("hello", submit = true),
                snapshot(nodes = listOf(node(text = "Message"))),
            )
        assertInstanceOf(SafetyDecision.Confirm::class.java, decision)
    }

    @Test
    fun `typing without submit is allowed`() {
        assertEquals(SafetyDecision.Allow, guard.evaluate(AgentAction.TypeText("hello"), snapshot()))
    }

    @Test
    fun `risky tap labels require confirmation`() {
        val decision =
            guard.evaluate(
                AgentAction.Tap(ActionTarget.Node(text = "Send")),
                snapshot(nodes = listOf(node(text = "Send"))),
            )
        assertInstanceOf(SafetyDecision.Confirm::class.java, decision)
    }

    @Test
    fun `benign tap labels are allowed`() {
        assertEquals(
            SafetyDecision.Allow,
            guard.evaluate(
                AgentAction.Tap(ActionTarget.Node(text = "Search")),
                snapshot(nodes = listOf(node(text = "Search"))),
            ),
        )
    }

    @Test
    fun `tapping a node that is not visible is rejected for replanning`() {
        val decision = guard.evaluate(AgentAction.Tap(ActionTarget.Node(text = "Search")), snapshot())
        assertInstanceOf(SafetyDecision.Reject::class.java, decision)
    }

    @Test
    fun `coordinates inside a risky button require confirmation`() {
        val risky = node(text = "Buy now", bounds = NodeBounds(0, 0, 400, 200))
        val decision =
            guard.evaluate(
                AgentAction.Tap(ActionTarget.Coordinates(100, 100)),
                snapshot(nodes = listOf(risky)),
            )

        assertInstanceOf(SafetyDecision.Confirm::class.java, decision)
    }

    @Test
    fun `delete key requires confirmation`() {
        assertInstanceOf(
            SafetyDecision.Confirm::class.java,
            guard.evaluate(AgentAction.PressKey(KeyAction.DELETE), snapshot()),
        )
    }

    @Test
    fun `back key is allowed`() {
        assertEquals(
            SafetyDecision.Allow,
            guard.evaluate(AgentAction.PressKey(KeyAction.BACK), snapshot()),
        )
    }

    @Test
    fun `done and ask user are always allowed`() {
        assertEquals(SafetyDecision.Allow, guard.evaluate(AgentAction.Done("Finished"), snapshot()))
        assertEquals(
            SafetyDecision.Allow,
            guard.evaluate(AgentAction.AskUser("Which account?"), snapshot()),
        )
    }

    @Test
    fun `out of bounds tap and swipe coordinates are rejected`() {
        assertInstanceOf(
            SafetyDecision.Reject::class.java,
            guard.evaluate(AgentAction.Tap(ActionTarget.Coordinates(-1, 10)), snapshot()),
        )
        assertInstanceOf(
            SafetyDecision.Reject::class.java,
            guard.evaluate(AgentAction.Tap(ActionTarget.Coordinates(10, 99_999)), snapshot()),
        )
        assertInstanceOf(
            SafetyDecision.Reject::class.java,
            guard.evaluate(
                AgentAction.Swipe(
                    from =
                        com.quraeshi.sarathi.core.model.action
                            .Point(-5, 10),
                    to =
                        com.quraeshi.sarathi.core.model.action
                            .Point(100, 100),
                ),
                snapshot(),
            ),
        )
    }

    @Test
    fun `risky action classes require confirmation`() {
        listOf(
            "Pay now",
            "UPI transfer",
            "Delete account",
            "Erase data",
            "Uninstall app",
            "Allow permission",
            "Grant access",
            "Sign in",
            "Change password",
            "Install update",
            "Call mom",
            "Report user",
            "Place order",
            "Subscribe",
        ).forEach { label ->
            val decision =
                guard.evaluate(
                    AgentAction.Tap(ActionTarget.Node(text = label)),
                    snapshot(nodes = listOf(node(text = label))),
                )
            assertInstanceOf(SafetyDecision.Confirm::class.java, decision, "label: $label")
        }
    }

    @Test
    fun `safe labels stay allowed`() {
        listOf("Search", "Next", "Open", "Back", "System settings", "Weekend plans").forEach { label ->
            val decision =
                guard.evaluate(
                    AgentAction.Tap(ActionTarget.Node(text = label)),
                    snapshot(nodes = listOf(node(text = label))),
                )
            assertEquals(SafetyDecision.Allow, decision, "label: $label")
        }
    }

    @Test
    fun `risky intent matching ignores unrelated words`() {
        val risky = RiskyIntent()

        assertNull(risky.match("Weekend plans"))
        assertEquals("send", risky.match("Send message"))
        assertEquals("sign out", risky.match("Sign out"))
    }

    private fun snapshot(
        isSecure: Boolean = false,
        nodes: List<NodeSnapshot> = emptyList(),
    ): ScreenSnapshot = ScreenSnapshot(isSecure = isSecure, nodes = nodes)

    private fun node(
        text: String,
        password: Boolean = false,
        bounds: NodeBounds = NodeBounds(0, 0, 100, 100),
    ): NodeSnapshot = NodeSnapshot(index = 0, text = text, password = password, bounds = bounds)
}
