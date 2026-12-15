package com.quraeshi.sarathi.core.agent.planner

import com.quraeshi.sarathi.core.agent.PlanContext
import com.quraeshi.sarathi.core.agent.StepRecord
import com.quraeshi.sarathi.core.agent.StepStatus
import com.quraeshi.sarathi.core.common.result.Outcome
import com.quraeshi.sarathi.core.model.action.ActionPlan
import com.quraeshi.sarathi.core.model.action.ActionTarget
import com.quraeshi.sarathi.core.model.action.AgentAction
import com.quraeshi.sarathi.core.model.action.KeyAction
import com.quraeshi.sarathi.core.model.action.ScreenSnapshot
import com.quraeshi.sarathi.core.model.action.ScrollDirection
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class RuleBasedPlannerTest {
    private val planner = RuleBasedPlanner()

    @Test
    fun `open maps a known app name to a package`() =
        runTest {
            val action = actionOf("open youtube")
            val open = assertInstanceOf(AgentAction.OpenApp::class.java, action)
            assertEquals("com.google.android.youtube", open.packageName)
        }

    @Test
    fun `open ignores articles and the word app`() =
        runTest {
            assertEquals("com.android.settings", packageOf("open the settings app"))
        }

    @Test
    fun `open accepts the singular form of an app name`() =
        runTest {
            assertEquals("com.android.settings", packageOf("open setting"))
        }

    @Test
    fun `open corrects a small typo and says so`() =
        runTest {
            val outcome = planner.plan(context("open youtub"))
            val plan = successPlan(outcome)
            assertEquals(
                "com.google.android.youtube",
                assertInstanceOf(AgentAction.OpenApp::class.java, plan.action).packageName,
            )
            assertTrue(plan.reason.contains("you wrote"))
        }

    @Test
    fun `open suggests valid commands when the app is unknown`() =
        runTest {
            val outcome = planner.plan(context("open foobar"))
            val failure = assertInstanceOf(Outcome.Failure::class.java, outcome)
            assertTrue(failure.error.message.contains("open settings"))
        }

    @Test
    fun `open accepts a raw package name`() =
        runTest {
            assertEquals("com.example.custom", packageOf("launch com.example.custom"))
        }

    @Test
    fun `open rejects an unknown app`() =
        runTest {
            val outcome = planner.plan(context("open unknownapp"))
            val failure = assertInstanceOf(Outcome.Failure::class.java, outcome)
            assertTrue(failure.error.message.contains("unknownapp"))
        }

    @Test
    fun `open without a name asks for one`() =
        runTest {
            assertTrue(planner.plan(context("open")) is Outcome.Failure)
        }

    @Test
    fun `tap builds a semantic node target`() =
        runTest {
            val tap = assertInstanceOf(AgentAction.Tap::class.java, actionOf("tap Search"))
            val target = assertInstanceOf(ActionTarget.Node::class.java, tap.target)
            assertEquals("Search", target.text)
        }

    @Test
    fun `search types with submit enabled`() =
        runTest {
            val typed = assertInstanceOf(AgentAction.TypeText::class.java, actionOf("search battery"))
            assertEquals("battery", typed.text)
            assertTrue(typed.submit)
        }

    @Test
    fun `type does not submit`() =
        runTest {
            val typed = assertInstanceOf(AgentAction.TypeText::class.java, actionOf("type hello"))
            assertEquals("hello", typed.text)
            assertTrue(!typed.submit)
        }

    @Test
    fun `system navigation commands map to key presses`() =
        runTest {
            assertEquals(KeyAction.BACK, keyOf("back"))
            assertEquals(KeyAction.HOME, keyOf("go home"))
            assertEquals(KeyAction.RECENTS, keyOf("recent apps"))
        }

    @Test
    fun `scroll defaults to down and honours a direction`() =
        runTest {
            assertEquals(ScrollDirection.DOWN, scrollOf("scroll"))
            assertEquals(ScrollDirection.UP, scrollOf("scroll up"))
        }

    @Test
    fun `wait uses the default duration`() =
        runTest {
            assertInstanceOf(AgentAction.Wait::class.java, actionOf("wait"))
        }

    @Test
    fun `stop finishes the task`() =
        runTest {
            assertInstanceOf(AgentAction.Done::class.java, actionOf("stop"))
        }

    @Test
    fun `unsupported commands fail with guidance`() =
        runTest {
            val outcome = planner.plan(context("book me a flight to Delhi"))
            val failure = assertInstanceOf(Outcome.Failure::class.java, outcome)
            assertTrue(failure.error.message.contains("open <app>"))
        }

    @Test
    fun `a successful previous step finishes the task`() =
        runTest {
            val outcome =
                planner.plan(
                    context(
                        "open youtube",
                        history =
                            listOf(
                                StepRecord(
                                    index = 0,
                                    action = AgentAction.OpenApp("com.google.android.youtube"),
                                    reason = "",
                                    status = StepStatus.SUCCEEDED,
                                ),
                            ),
                    ),
                )
            val done = assertInstanceOf(AgentAction.Done::class.java, successAction(outcome))
            assertEquals("Opened com.google.android.youtube", done.summary)
        }

    @Test
    fun `a chained command runs one part per step`() =
        runTest {
            val intent = "open settings and search battery"
            val first = successPlan(planner.plan(context(intent)))
            assertEquals(
                "com.android.settings",
                assertInstanceOf(AgentAction.OpenApp::class.java, first.action).packageName,
            )

            val second =
                successPlan(
                    planner.plan(
                        context(
                            intent,
                            history =
                                listOf(
                                    StepRecord(
                                        index = 0,
                                        action = first.action,
                                        reason = first.reason,
                                        status = StepStatus.SUCCEEDED,
                                    ),
                                ),
                        ),
                    ),
                )
            val typed = assertInstanceOf(AgentAction.TypeText::class.java, second.action)
            assertEquals("battery", typed.text)
            assertTrue(typed.submit)

            val third =
                successPlan(
                    planner.plan(
                        context(
                            intent,
                            history =
                                listOf(
                                    StepRecord(0, first.action, first.reason, StepStatus.SUCCEEDED),
                                    StepRecord(1, second.action, second.reason, StepStatus.SUCCEEDED),
                                ),
                        ),
                    ),
                )
            assertInstanceOf(AgentAction.Done::class.java, third.action)
        }

    @Test
    fun `tap falls back to a partial label match`() =
        runTest {
            val snapshot =
                ScreenSnapshot(
                    nodes =
                        listOf(
                            com.quraeshi.sarathi.core.model.action.NodeSnapshot(
                                index = 0,
                                text = "Battery saver",
                            ),
                        ),
                )

            val plan = successPlan(planner.plan(context("tap battery", snapshot = snapshot)))
            val tap = assertInstanceOf(AgentAction.Tap::class.java, plan.action)
            val target = assertInstanceOf(ActionTarget.Node::class.java, tap.target)

            assertEquals("Battery saver", target.text)
            assertTrue(plan.reason.contains("matched"))
        }

    @Test
    fun `a failed previous step reports the failure`() =
        runTest {
            val outcome =
                planner.plan(
                    context(
                        "tap Search",
                        history =
                            listOf(
                                StepRecord(
                                    index = 0,
                                    action = AgentAction.Tap(ActionTarget.Node(text = "Search")),
                                    reason = "",
                                    status = StepStatus.FAILED,
                                    failureReason = "The target is not visible on the current screen.",
                                ),
                            ),
                    ),
                )
            val failure = assertInstanceOf(Outcome.Failure::class.java, outcome)
            assertEquals("The target is not visible on the current screen.", failure.error.message)
        }

    private fun context(
        intent: String,
        history: List<StepRecord> = emptyList(),
        snapshot: ScreenSnapshot = ScreenSnapshot(),
    ): PlanContext = PlanContext(intent = intent, snapshot = snapshot, completedSteps = history)

    private suspend fun actionOf(intent: String): AgentAction = successAction(planner.plan(context(intent)))

    private suspend fun packageOf(intent: String): String =
        assertInstanceOf(AgentAction.OpenApp::class.java, actionOf(intent)).packageName

    private suspend fun keyOf(intent: String): KeyAction =
        assertInstanceOf(AgentAction.PressKey::class.java, actionOf(intent)).key

    private suspend fun scrollOf(intent: String): ScrollDirection =
        assertInstanceOf(AgentAction.Scroll::class.java, actionOf(intent)).direction

    private fun successPlan(outcome: Outcome<ActionPlan>): ActionPlan =
        when (outcome) {
            is Outcome.Success -> outcome.value
            is Outcome.Failure -> throw AssertionError("expected success but got ${outcome.error.message}")
        }

    private fun successAction(outcome: Outcome<ActionPlan>): AgentAction =
        when (outcome) {
            is Outcome.Success -> outcome.value.action
            is Outcome.Failure -> throw AssertionError("expected success but got ${outcome.error.message}")
        }
}
