package com.quraeshi.sarathi.core.model.action

import com.quraeshi.sarathi.core.common.result.Outcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ActionParserTest {
    private val parser = ActionParser()

    @Test
    fun `parses tap with node target and envelope`() {
        val plan =
            parseOk(
                """{"action":"tap","target":{"kind":"node","text":"Search"},"reason":"Tap search","confidence":0.9}""",
            )

        val tap = assertInstanceOf(AgentAction.Tap::class.java, plan.action)
        val target = assertInstanceOf(ActionTarget.Node::class.java, tap.target)
        assertEquals("Search", target.text)
        assertEquals("Tap search", plan.reason)
        assertEquals(0.9, plan.confidence)
    }

    @Test
    fun `parses tap with coordinates`() {
        val plan = parseOk("""{"action":"tap","target":{"kind":"coordinates","x":540,"y":1180}}""")

        val tap = assertInstanceOf(AgentAction.Tap::class.java, plan.action)
        val target = assertInstanceOf(ActionTarget.Coordinates::class.java, tap.target)
        assertEquals(540, target.x)
        assertEquals(1180, target.y)
        assertEquals(ActionPlan.DEFAULT_CONFIDENCE, plan.confidence)
    }

    @Test
    fun `parses tap on focused node`() {
        val plan = parseOk("""{"action":"tap","target":{"kind":"focused"}}""")

        val tap = assertInstanceOf(AgentAction.Tap::class.java, plan.action)
        assertEquals(ActionTarget.Focused, tap.target)
    }

    @Test
    fun `parses long press with default duration`() {
        val plan = parseOk("""{"action":"long_press","target":{"kind":"node","text":"Photo"}}""")

        val action = assertInstanceOf(AgentAction.LongPress::class.java, plan.action)
        assertEquals(AgentAction.DEFAULT_LONG_PRESS_MILLIS, action.durationMillis)
    }

    @Test
    fun `parses swipe`() {
        val plan =
            parseOk(
                """{"action":"swipe","from":{"x":100,"y":900},"to":{"x":100,"y":300},"durationMillis":250}""",
            )

        val action = assertInstanceOf(AgentAction.Swipe::class.java, plan.action)
        assertEquals(900, action.from.y)
        assertEquals(300, action.to.y)
        assertEquals(250, action.durationMillis)
    }

    @Test
    fun `parses scroll`() {
        val plan = parseOk("""{"action":"scroll","direction":"down","distancePercent":40}""")

        val action = assertInstanceOf(AgentAction.Scroll::class.java, plan.action)
        assertEquals(ScrollDirection.DOWN, action.direction)
        assertEquals(40, action.distancePercent)
    }

    @Test
    fun `parses type text with submit`() {
        val plan = parseOk("""{"action":"type","text":"battery","submit":true}""")

        val action = assertInstanceOf(AgentAction.TypeText::class.java, plan.action)
        assertEquals("battery", action.text)
        assertTrue(action.submit)
    }

    @Test
    fun `parses key action`() {
        val plan = parseOk("""{"action":"key","key":"back"}""")

        val action = assertInstanceOf(AgentAction.PressKey::class.java, plan.action)
        assertEquals(KeyAction.BACK, action.key)
    }

    @Test
    fun `parses open app`() {
        val plan = parseOk("""{"action":"open_app","packageName":"com.android.settings"}""")

        val action = assertInstanceOf(AgentAction.OpenApp::class.java, plan.action)
        assertEquals("com.android.settings", action.packageName)
    }

    @Test
    fun `parses wait`() {
        val plan = parseOk("""{"action":"wait","durationMillis":1200}""")

        val action = assertInstanceOf(AgentAction.Wait::class.java, plan.action)
        assertEquals(1200, action.durationMillis)
    }

    @Test
    fun `parses ask user`() {
        val plan = parseOk("""{"action":"ask_user","question":"Which account?"}""")

        val action = assertInstanceOf(AgentAction.AskUser::class.java, plan.action)
        assertEquals("Which account?", action.question)
    }

    @Test
    fun `parses done`() {
        val plan = parseOk("""{"action":"done","summary":"Opened Settings"}""")

        val action = assertInstanceOf(AgentAction.Done::class.java, plan.action)
        assertEquals("Opened Settings", action.summary)
    }

    @Test
    fun `rejects unknown action`() {
        assertFailure("""{"action":"press","target":{"kind":"coordinates","x":1,"y":1}}""")
    }

    @Test
    fun `rejects missing action discriminator`() {
        assertFailure("""{"target":{"kind":"coordinates","x":1,"y":1}}""")
    }

    @Test
    fun `rejects missing required field`() {
        assertFailure("""{"action":"tap"}""")
    }

    @Test
    fun `rejects unknown field`() {
        assertFailure("""{"action":"tap","target":{"kind":"coordinates","x":1,"y":1},"speed":3}""")
    }

    @Test
    fun `rejects wrong field type`() {
        assertFailure("""{"action":"type","text":42}""")
    }

    @Test
    fun `rejects unknown enum value`() {
        assertFailure("""{"action":"scroll","direction":"sideways"}""")
    }

    @Test
    fun `rejects non object payload`() {
        assertFailure("""["tap"]""")
    }

    @Test
    fun `rejects blank payload`() {
        assertFailure("   ")
    }

    @Test
    fun `rejects non string reason`() {
        assertFailure("""{"action":"wait","durationMillis":10,"reason":{"text":"why"}}""")
    }

    @Test
    fun `rejects non numeric confidence`() {
        assertFailure("""{"action":"wait","durationMillis":10,"confidence":"high"}""")
    }

    @Test
    fun `rejects out of bounds coordinates`() {
        assertFailure("""{"action":"tap","target":{"kind":"coordinates","x":-1,"y":10}}""")
        assertFailure("""{"action":"tap","target":{"kind":"coordinates","x":10,"y":99999}}""")
    }

    @Test
    fun `rejects node target without selector`() {
        assertFailure("""{"action":"tap","target":{"kind":"node"}}""")
    }

    @Test
    fun `rejects confidence outside the unit range`() {
        assertFailure("""{"action":"wait","durationMillis":10,"confidence":1.5}""")
    }

    @Test
    fun `rejects invalid package name`() {
        assertFailure("""{"action":"open_app","packageName":"not a package"}""")
    }

    @Test
    fun `rejects swipe whose endpoints match`() {
        assertFailure(
            """{"action":"swipe","from":{"x":10,"y":10},"to":{"x":10,"y":10}}""",
        )
    }

    private fun parseOk(raw: String): ActionPlan =
        when (val outcome = parser.parse(raw)) {
            is Outcome.Success -> outcome.value
            is Outcome.Failure -> throw AssertionError("expected success but got ${outcome.error.message}")
        }

    private fun assertFailure(raw: String) {
        val outcome = parser.parse(raw)
        assertTrue(outcome is Outcome.Failure, "expected failure for $raw")
    }
}
