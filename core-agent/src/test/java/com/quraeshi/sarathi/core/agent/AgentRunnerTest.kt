package com.quraeshi.sarathi.core.agent

import com.quraeshi.sarathi.core.agent.planner.ScriptedPlanner
import com.quraeshi.sarathi.core.agent.safety.DefaultSafetyGuard
import com.quraeshi.sarathi.core.common.result.AppError
import com.quraeshi.sarathi.core.common.result.ErrorCode
import com.quraeshi.sarathi.core.common.result.Outcome
import com.quraeshi.sarathi.core.model.action.ActionPlan
import com.quraeshi.sarathi.core.model.action.ActionTarget
import com.quraeshi.sarathi.core.model.action.AgentAction
import com.quraeshi.sarathi.core.model.action.NodeBounds
import com.quraeshi.sarathi.core.model.action.NodeSnapshot
import com.quraeshi.sarathi.core.model.action.ScreenSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AgentRunnerTest {
    private val cancellation = AgentCancellation()

    @Test
    fun `planned action runs then the task finishes`() =
        runTest {
            val planner =
                ScriptedPlanner.of(
                    ActionPlan(AgentAction.OpenApp("com.android.settings")),
                    ActionPlan(AgentAction.Done("Opened Settings")),
                )
            val executor = FakeExecutor()

            val events = runner(planner, executor).run("open settings").toList()

            assertEquals(1, executor.executed.size)
            assertInstanceOf(AgentEvent.Finished::class.java, events.last())
            val completed = events.filterIsInstance<AgentEvent.Completed>().single()
            assertEquals(StepStatus.SUCCEEDED, completed.record.status)
        }

    @Test
    fun `a failed step is retried with the failure in context`() =
        runTest {
            val planner =
                ScriptedPlanner.of(
                    ActionPlan(AgentAction.Tap(ActionTarget.Node(text = "Search"))),
                    ActionPlan(AgentAction.Tap(ActionTarget.Node(text = "Search"))),
                    ActionPlan(AgentAction.Done("Finished")),
                )
            val executor =
                FakeExecutor(
                    mutableListOf(
                        ActionExecutionResult.Failure("Target disappeared."),
                        ActionExecutionResult.Success,
                    ),
                )

            val events = runner(planner, executor, nodes = listOf(node("Search"))).run("tap Search").toList()

            assertEquals(2, executor.executed.size)
            val completed = events.filterIsInstance<AgentEvent.Completed>()
            assertEquals(StepStatus.FAILED, completed.first().record.status)
            assertEquals("Target disappeared.", completed.first().record.failureReason)
            assertEquals(StepStatus.SUCCEEDED, completed.last().record.status)
            assertEquals("Target disappeared.", planner.recordedContexts[1].lastFailure)
        }

    @Test
    fun `the step limit stops the task`() =
        runTest {
            val planner =
                ScriptedPlanner(
                    List(5) { Outcome.Success(ActionPlan(AgentAction.Wait(10))) },
                )
            val executor = FakeExecutor()

            val events = runner(planner, executor).run("wait", AgentConfig(maxSteps = 2)).toList()

            assertEquals(2, executor.executed.size)
            val failed = assertInstanceOf(AgentEvent.Failed::class.java, events.last())
            assertTrue(failed.reason.contains("2-step limit"))
        }

    @Test
    fun `consecutive failures stop the task`() =
        runTest {
            val planner =
                ScriptedPlanner(
                    List(4) { Outcome.Success(ActionPlan(AgentAction.Wait(10))) },
                )
            val executor =
                FakeExecutor(
                    MutableList(4) { ActionExecutionResult.Failure("Still failing.") },
                )

            val events =
                runner(planner, executor)
                    .run(
                        "wait",
                        AgentConfig(maxConsecutiveFailures = 2),
                    ).toList()

            assertEquals(2, executor.executed.size)
            assertInstanceOf(AgentEvent.Failed::class.java, events.last())
        }

    @Test
    fun `the kill switch prevents any execution`() =
        runTest {
            cancellation.cancel()
            val planner = ScriptedPlanner.of(ActionPlan(AgentAction.Wait(10)))
            val executor = FakeExecutor()

            val events = runner(planner, executor).run("wait").toList()

            assertTrue(executor.executed.isEmpty())
            assertEquals(AgentEvent.Cancelled, events.last())
        }

    @Test
    fun `approved risky action executes`() =
        runTest {
            val planner =
                ScriptedPlanner.of(
                    ActionPlan(AgentAction.Tap(ActionTarget.Node(text = "Send"))),
                    ActionPlan(AgentAction.Done("Sent")),
                )
            val executor = FakeExecutor()

            val events =
                runner(planner, executor, nodes = listOf(node("Send")))
                    .run("tap Send", confirmations = ConfirmationGate.AllowAll)
                    .toList()

            assertEquals(1, executor.executed.size)
            assertTrue(events.any { it is AgentEvent.ConfirmationRequired })
            assertInstanceOf(AgentEvent.Finished::class.java, events.last())
        }

    @Test
    fun `declined risky action is not executed`() =
        runTest {
            val planner = ScriptedPlanner.of(ActionPlan(AgentAction.Tap(ActionTarget.Node(text = "Send"))))
            val executor = FakeExecutor()

            val events =
                runner(planner, executor, nodes = listOf(node("Send")))
                    .run("tap Send", confirmations = ConfirmationGate.DenyAll)
                    .toList()

            assertTrue(executor.executed.isEmpty())
            val failed = assertInstanceOf(AgentEvent.Failed::class.java, events.last())
            assertTrue(failed.reason.contains("declined"))
        }

    @Test
    fun `protected screens block the task before execution`() =
        runTest {
            val planner = ScriptedPlanner.of(ActionPlan(AgentAction.Wait(10)))
            val executor = FakeExecutor()
            val secureObserver =
                FakeObserver(ScreenSnapshot(isSecure = true))

            val events =
                AgentRunner(
                    planner = planner,
                    safetyGuard = DefaultSafetyGuard(),
                    executor = executor,
                    observer = secureObserver,
                    cancellation = cancellation,
                ).run("wait").toList()

            assertTrue(executor.executed.isEmpty())
            assertInstanceOf(AgentEvent.Blocked::class.java, events.last())
        }

    @Test
    fun `a missing precondition stops with an explanation`() =
        runTest {
            val planner = ScriptedPlanner.of(ActionPlan(AgentAction.Wait(10)))
            val executor =
                FakeExecutor(
                    mutableListOf(ActionExecutionResult.Unavailable("Accessibility service is off.")),
                )

            val events = runner(planner, executor).run("wait").toList()

            val blocked = assertInstanceOf(AgentEvent.Blocked::class.java, events.last())
            assertEquals("Accessibility service is off.", blocked.reason)
            val completed = events.filterIsInstance<AgentEvent.Completed>().single()
            assertEquals(StepStatus.FAILED, completed.record.status)
        }

    @Test
    fun `planner failures are reported`() =
        runTest {
            val events =
                runner(ScriptedPlanner.failing("No provider is configured."), FakeExecutor())
                    .run("open settings")
                    .toList()

            val failed = assertInstanceOf(AgentEvent.Failed::class.java, events.last())
            assertEquals("No provider is configured.", failed.reason)
        }

    @Test
    fun `ask user stops the loop without executing`() =
        runTest {
            val planner = ScriptedPlanner.of(ActionPlan(AgentAction.AskUser("Which account?")))
            val executor = FakeExecutor()

            val events = runner(planner, executor).run("do something").toList()

            assertTrue(executor.executed.isEmpty())
            val question = assertInstanceOf(AgentEvent.Question::class.java, events.last())
            assertEquals("Which account?", question.question)
        }

    @Test
    fun `stale targets are rejected and counted as failures`() =
        runTest {
            val planner =
                ScriptedPlanner.of(
                    ActionPlan(AgentAction.Tap(ActionTarget.Node(text = "Missing"))),
                )
            val executor = FakeExecutor()

            val events =
                runner(planner, executor)
                    .run("tap Missing", AgentConfig(maxConsecutiveFailures = 1))
                    .toList()

            assertTrue(executor.executed.isEmpty())
            val completed = events.filterIsInstance<AgentEvent.Completed>().single()
            assertEquals(StepStatus.REJECTED, completed.record.status)
            assertInstanceOf(AgentEvent.Failed::class.java, events.last())
        }

    @Test
    fun `observer failures stop the task`() =
        runTest {
            val planner = ScriptedPlanner.of(ActionPlan(AgentAction.Wait(10)))
            val executor = FakeExecutor()
            val failingObserver =
                object : ScreenObserver {
                    override suspend fun capture(): Outcome<ScreenSnapshot> =
                        Outcome.Failure(
                            AppError(code = ErrorCode.PERMISSION, message = "Accessibility is off."),
                        )
                }

            val events =
                AgentRunner(
                    planner = planner,
                    safetyGuard = DefaultSafetyGuard(),
                    executor = executor,
                    observer = failingObserver,
                    cancellation = cancellation,
                ).run("wait").toList()

            val failed = assertInstanceOf(AgentEvent.Failed::class.java, events.last())
            assertEquals("Accessibility is off.", failed.reason)
        }

    @Test
    fun `step records capture duration and start time`() =
        runTest {
            var now = 1_000L
            val planner =
                ScriptedPlanner.of(
                    ActionPlan(AgentAction.Wait(10)),
                    ActionPlan(AgentAction.Done("Done")),
                )
            val executor = FakeExecutor()
            val clock = {
                now += 25L
                now
            }

            val events =
                AgentRunner(
                    planner = planner,
                    safetyGuard = DefaultSafetyGuard(),
                    executor = executor,
                    observer = FakeObserver(),
                    cancellation = cancellation,
                    clock = clock,
                ).run("wait").toList()

            val record = events.filterIsInstance<AgentEvent.Completed>().single().record
            assertTrue(record.durationMillis > 0)
            assertTrue(record.startedAtMillis > 0)
        }

    @Test
    fun `preflight refuses to run when accessibility is unavailable`() =
        runTest {
            val planner = ScriptedPlanner.of(ActionPlan(AgentAction.Wait(10)))
            val executor = FakeExecutor()
            val availability =
                object : AgentAvailability {
                    override val connected = MutableStateFlow(false)
                }

            val events =
                AgentRunner(
                    planner = planner,
                    safetyGuard = DefaultSafetyGuard(),
                    executor = executor,
                    observer = FakeObserver(),
                    cancellation = cancellation,
                    availability = availability,
                ).run("wait").toList()

            assertTrue(executor.executed.isEmpty())
            assertTrue(planner.recordedContexts.isEmpty())
            val failed = assertInstanceOf(AgentEvent.Failed::class.java, events.last())
            assertEquals(AgentRunner.AVAILABILITY_UNAVAILABLE, failed.reason)
        }

    @Test
    fun `time budget stops a planner that keeps requesting work`() =
        runTest {
            val planner = ScriptedPlanner(List(50) { Outcome.Success(ActionPlan(AgentAction.Wait(10))) })
            val executor = FakeExecutor()
            var now = 0L
            val clock = {
                now += 1L
                now
            }

            val events =
                AgentRunner(
                    planner = planner,
                    safetyGuard = DefaultSafetyGuard(),
                    executor = executor,
                    observer = FakeObserver(),
                    cancellation = cancellation,
                    clock = clock,
                ).run("wait", AgentConfig(maxSteps = 50, maxDurationMillis = 5L)).toList()

            assertTrue(executor.executed.size < 50)
            val failed = assertInstanceOf(AgentEvent.Failed::class.java, events.last())
            assertTrue(failed.reason.contains("took too long"))
        }

    private fun runner(
        planner: ActionPlanner,
        executor: ActionExecutor,
        nodes: List<NodeSnapshot> = emptyList(),
    ): AgentRunner =
        AgentRunner(
            planner = planner,
            safetyGuard = DefaultSafetyGuard(),
            executor = executor,
            observer = FakeObserver(ScreenSnapshot(nodes = nodes)),
            cancellation = cancellation,
        )

    private fun node(text: String): NodeSnapshot =
        NodeSnapshot(
            index = 0,
            text = text,
            bounds = NodeBounds(0, 0, 200, 100),
        )

    private class FakeObserver(
        private val snapshot: ScreenSnapshot = ScreenSnapshot(),
    ) : ScreenObserver {
        override suspend fun capture(): Outcome<ScreenSnapshot> = Outcome.Success(snapshot)
    }

    private class FakeExecutor(
        private val results: MutableList<ActionExecutionResult> = mutableListOf(),
    ) : ActionExecutor {
        val executed = mutableListOf<AgentAction>()

        override suspend fun execute(action: AgentAction): ActionExecutionResult {
            executed += action
            return results.removeFirstOrNull() ?: ActionExecutionResult.Success
        }
    }
}
