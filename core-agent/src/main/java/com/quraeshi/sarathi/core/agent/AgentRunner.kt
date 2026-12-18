package com.quraeshi.sarathi.core.agent

import com.quraeshi.sarathi.core.agent.safety.SafetyDecision
import com.quraeshi.sarathi.core.agent.safety.SafetyGuard
import com.quraeshi.sarathi.core.common.result.Outcome
import com.quraeshi.sarathi.core.model.action.ActionPlan
import com.quraeshi.sarathi.core.model.action.AgentAction
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Runs one task: plan, validate, execute, observe, repeat.
 *
 * The loop is a single stateful coroutine on purpose, so cancellation, budgets, and step history
 * stay consistent. It is annotated to keep the sequence readable instead of scattering state
 * across helpers.
 */
class AgentRunner(
    private val planner: ActionPlanner,
    private val safetyGuard: SafetyGuard,
    private val executor: ActionExecutor,
    private val observer: ScreenObserver,
    private val cancellation: AgentCancellation = AgentCancellation(),
    private val availability: AgentAvailability? = null,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    @Suppress("LongMethod", "ReturnCount", "CyclomaticComplexMethod", "NestedBlockDepth")
    fun run(
        intent: String,
        config: AgentConfig = AgentConfig(),
        confirmations: ConfirmationGate = ConfirmationGate.DenyAll,
    ): Flow<AgentEvent> =
        flow {
            emit(AgentEvent.Started(intent))
            if (availability != null && !availability.connected.value) {
                emit(AgentEvent.Failed(AVAILABILITY_UNAVAILABLE, 0))
                return@flow
            }
            val history = mutableListOf<StepRecord>()
            var consecutiveFailures = 0
            var lastFailure: String? = null
            val startedAt = clock()

            while (history.size < config.maxSteps) {
                if (cancellation.isCancelled) {
                    emit(AgentEvent.Cancelled)
                    return@flow
                }
                currentCoroutineContext().ensureActive()
                if (clock() - startedAt > config.maxDurationMillis) {
                    emit(AgentEvent.Failed("I stopped because the task took too long.", history.size))
                    return@flow
                }

                val snapshot =
                    when (val captured = observer.capture()) {
                        is Outcome.Success -> captured.value
                        is Outcome.Failure -> {
                            emit(AgentEvent.Failed(captured.error.message, history.size))
                            return@flow
                        }
                    }

                val plan =
                    when (
                        val planned =
                            planner.plan(
                                PlanContext(
                                    intent = intent,
                                    snapshot = snapshot,
                                    completedSteps = history.toList(),
                                    lastFailure = lastFailure,
                                ),
                            )
                    ) {
                        is Outcome.Success -> planned.value
                        is Outcome.Failure -> {
                            emit(AgentEvent.Failed(planned.error.message, history.size))
                            return@flow
                        }
                    }

                emit(AgentEvent.Planned(history.size, plan.action, plan.reason))

                when (val action = plan.action) {
                    is AgentAction.Done -> {
                        emit(AgentEvent.Finished(action.summary, history.size))
                        return@flow
                    }

                    is AgentAction.AskUser -> {
                        emit(AgentEvent.Question(history.size, action.question))
                        return@flow
                    }

                    else -> Unit
                }

                when (val decision = safetyGuard.evaluate(plan.action, snapshot)) {
                    SafetyDecision.Allow -> Unit

                    is SafetyDecision.Block -> {
                        emit(AgentEvent.Blocked(decision.reason, history.size))
                        return@flow
                    }

                    is SafetyDecision.Reject -> {
                        val record = record(history.size, plan, StepStatus.REJECTED, decision.reason, 0L)
                        history += record
                        emit(AgentEvent.Completed(record))
                        consecutiveFailures++
                        lastFailure = decision.reason
                        if (consecutiveFailures >= config.maxConsecutiveFailures) {
                            emit(AgentEvent.Failed(decision.reason, history.size))
                            return@flow
                        }
                        continue
                    }

                    is SafetyDecision.Confirm -> {
                        val request = ConfirmationRequest(history.size, plan.action, decision.reason)
                        emit(AgentEvent.ConfirmationRequired(request))
                        if (!confirmations.confirm(request)) {
                            val record =
                                record(history.size, plan, StepStatus.REJECTED, "Declined by you.", 0L)
                            history += record
                            emit(AgentEvent.Completed(record))
                            emit(AgentEvent.Failed("I did not run that step because you declined it.", history.size))
                            return@flow
                        }
                    }
                }

                if (cancellation.isCancelled) {
                    emit(AgentEvent.Cancelled)
                    return@flow
                }

                val stepStart = clock()
                val result = executor.execute(plan.action)
                val duration = clock() - stepStart

                when (result) {
                    ActionExecutionResult.Success -> {
                        consecutiveFailures = 0
                        lastFailure = null
                        val record =
                            record(history.size, plan, StepStatus.SUCCEEDED, null, duration, stepStart)
                        history += record
                        emit(AgentEvent.Completed(record))
                    }

                    is ActionExecutionResult.Failure -> {
                        consecutiveFailures++
                        lastFailure = result.reason
                        val record =
                            record(
                                history.size,
                                plan,
                                StepStatus.FAILED,
                                result.reason,
                                duration,
                                stepStart,
                            )
                        history += record
                        emit(AgentEvent.Completed(record))
                        if (consecutiveFailures >= config.maxConsecutiveFailures) {
                            emit(
                                AgentEvent.Failed(
                                    "I stopped after ${config.maxConsecutiveFailures} failed steps.",
                                    history.size,
                                ),
                            )
                            return@flow
                        }
                    }

                    is ActionExecutionResult.Unavailable -> {
                        val record =
                            record(
                                history.size,
                                plan,
                                StepStatus.FAILED,
                                result.reason,
                                duration,
                                stepStart,
                            )
                        history += record
                        emit(AgentEvent.Completed(record))
                        emit(AgentEvent.Blocked(result.reason, history.size))
                        return@flow
                    }
                }
            }

            emit(
                AgentEvent.Failed(
                    "I stopped at the ${config.maxSteps}-step limit.",
                    history.size,
                ),
            )
        }

    private fun record(
        index: Int,
        plan: ActionPlan,
        status: StepStatus,
        failureReason: String?,
        durationMillis: Long,
        startedAtMillis: Long = 0L,
    ): StepRecord =
        StepRecord(
            index = index,
            action = plan.action,
            reason = plan.reason,
            status = status,
            failureReason = failureReason,
            startedAtMillis = startedAtMillis,
            durationMillis = durationMillis,
        )

    companion object {
        const val AVAILABILITY_UNAVAILABLE =
            "Turn on the Sarathi accessibility service before starting a task."
    }
}
