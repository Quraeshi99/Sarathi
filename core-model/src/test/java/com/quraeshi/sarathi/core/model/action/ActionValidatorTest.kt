package com.quraeshi.sarathi.core.model.action

import com.quraeshi.sarathi.core.common.result.Outcome
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ActionValidatorTest {
    private val validator = ActionValidator(ActionBounds(maxX = 1080, maxY = 2400, maxDurationMillis = 5_000))

    @Test
    fun `accepts a valid plan`() {
        assertValid(ActionPlan(AgentAction.Tap(ActionTarget.Coordinates(500, 1200))))
    }

    @Test
    fun `rejects negative coordinates`() {
        assertInvalid(ActionPlan(AgentAction.Tap(ActionTarget.Coordinates(-5, 100))))
    }

    @Test
    fun `rejects coordinates beyond the display bounds`() {
        assertInvalid(ActionPlan(AgentAction.Tap(ActionTarget.Coordinates(1081, 100))))
        assertInvalid(ActionPlan(AgentAction.Tap(ActionTarget.Coordinates(100, 2401))))
    }

    @Test
    fun `accepts the exact display edge`() {
        assertValid(ActionPlan(AgentAction.Tap(ActionTarget.Coordinates(1080, 2400))))
    }

    @Test
    fun `rejects a duration beyond the configured maximum`() {
        assertInvalid(
            ActionPlan(AgentAction.LongPress(ActionTarget.Coordinates(10, 10), durationMillis = 5_001)),
        )
    }

    @Test
    fun `rejects a negative duration`() {
        assertInvalid(ActionPlan(AgentAction.Wait(durationMillis = -1)))
    }

    @Test
    fun `accepts a zero duration wait`() {
        assertValid(ActionPlan(AgentAction.Wait(durationMillis = 0)))
    }

    @Test
    fun `rejects blank typed text`() {
        assertInvalid(ActionPlan(AgentAction.TypeText(text = "   ")))
    }

    @Test
    fun `rejects typed text beyond the maximum length`() {
        assertInvalid(ActionPlan(AgentAction.TypeText(text = "a".repeat(2_001))))
    }

    @Test
    fun `rejects a scroll distance outside the percentage range`() {
        assertInvalid(ActionPlan(AgentAction.Scroll(ScrollDirection.DOWN, distancePercent = 0)))
        assertInvalid(ActionPlan(AgentAction.Scroll(ScrollDirection.DOWN, distancePercent = 101)))
    }

    @Test
    fun `rejects a node target without any selector`() {
        assertInvalid(ActionPlan(AgentAction.Tap(ActionTarget.Node())))
    }

    @Test
    fun `rejects a negative node index`() {
        assertInvalid(ActionPlan(AgentAction.Tap(ActionTarget.Node(text = "Search", index = -1))))
    }

    @Test
    fun `accepts a node target selected by view id only`() {
        assertValid(ActionPlan(AgentAction.Tap(ActionTarget.Node(viewId = "com.app:id/search"))))
    }

    @Test
    fun `rejects a package name without a domain`() {
        assertInvalid(ActionPlan(AgentAction.OpenApp("settings")))
    }

    @Test
    fun `rejects a package name that starts with a digit`() {
        assertInvalid(ActionPlan(AgentAction.OpenApp("1com.example")))
    }

    @Test
    fun `rejects a confidence outside the unit range`() {
        assertInvalid(ActionPlan(AgentAction.Wait(10), confidence = -0.1))
        assertInvalid(ActionPlan(AgentAction.Wait(10), confidence = 2.0))
    }

    @Test
    fun `rejects an over long reason`() {
        assertInvalid(ActionPlan(AgentAction.Wait(10), reason = "r".repeat(281)))
    }

    @Test
    fun `rejects blank done summary and blank question`() {
        assertInvalid(ActionPlan(AgentAction.Done(" ")))
        assertInvalid(ActionPlan(AgentAction.AskUser("")))
    }

    @Test
    fun `rejects a swipe with identical endpoints`() {
        assertInvalid(
            ActionPlan(
                AgentAction.Swipe(
                    from = Point(10, 10),
                    to = Point(10, 10),
                ),
            ),
        )
    }

    @Test
    fun `accepts every key action`() {
        KeyAction.entries.forEach { key ->
            assertValid(ActionPlan(AgentAction.PressKey(key)))
        }
    }

    private fun assertValid(plan: ActionPlan) {
        assertInstanceOf(Outcome.Success::class.java, validator.validate(plan))
    }

    private fun assertInvalid(plan: ActionPlan) {
        val outcome = validator.validate(plan)
        assertTrue(outcome is Outcome.Failure, "expected validation failure for $plan")
    }
}
