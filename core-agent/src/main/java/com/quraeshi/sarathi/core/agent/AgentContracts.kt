package com.quraeshi.sarathi.core.agent

import com.quraeshi.sarathi.core.common.result.Outcome
import com.quraeshi.sarathi.core.model.action.ActionPlan
import com.quraeshi.sarathi.core.model.action.AgentAction
import com.quraeshi.sarathi.core.model.action.ScreenSnapshot

/** Context handed to the planner on every step. */
data class PlanContext(
    val intent: String,
    val snapshot: ScreenSnapshot,
    val completedSteps: List<StepRecord> = emptyList(),
    val lastFailure: String? = null,
)

/** Result of planning the next step. */
interface ActionPlanner {
    suspend fun plan(context: PlanContext): Outcome<ActionPlan>
}

/** Captures the current screen for the planner and the safety guard. */
interface ScreenObserver {
    suspend fun capture(): Outcome<ScreenSnapshot>
}

/** Executes one validated action on the device. */
interface ActionExecutor {
    suspend fun execute(action: AgentAction): ActionExecutionResult
}

/** Outcome of executing one action. */
sealed interface ActionExecutionResult {
    data object Success : ActionExecutionResult

    /** The action ran but did not achieve its goal; the planner may retry. */
    data class Failure(
        val reason: String,
    ) : ActionExecutionResult

    /** A precondition is missing, so the task must stop with an explanation. */
    data class Unavailable(
        val reason: String,
    ) : ActionExecutionResult
}

/** Asks the user to approve a risky action. Implementations must be safe under cancellation. */
interface ConfirmationGate {
    suspend fun confirm(request: ConfirmationRequest): Boolean

    companion object {
        /** Gate used by tests and by unattended runs: everything risky is declined. */
        val DenyAll: ConfirmationGate =
            object : ConfirmationGate {
                override suspend fun confirm(request: ConfirmationRequest): Boolean = false
            }

        /** Gate used by tests that exercise the approving path. */
        val AllowAll: ConfirmationGate =
            object : ConfirmationGate {
                override suspend fun confirm(request: ConfirmationRequest): Boolean = true
            }
    }
}

/** Confirmation prompt raised before a risky action runs. */
data class ConfirmationRequest(
    val step: Int,
    val action: AgentAction,
    val reason: String,
)

/** Status of one executed step. */
enum class StepStatus {
    SUCCEEDED,
    FAILED,
    REJECTED,
}

/** One persisted step of a task. */
data class StepRecord(
    val index: Int,
    val action: AgentAction,
    val reason: String,
    val status: StepStatus,
    val failureReason: String? = null,
    val startedAtMillis: Long = 0L,
    val durationMillis: Long = 0L,
)

/** Events emitted by [AgentRunner] for the UI and the step log. */
sealed interface AgentEvent {
    data class Started(
        val intent: String,
    ) : AgentEvent

    data class Planned(
        val step: Int,
        val action: AgentAction,
        val reason: String,
    ) : AgentEvent

    data class Completed(
        val record: StepRecord,
    ) : AgentEvent

    data class ConfirmationRequired(
        val request: ConfirmationRequest,
    ) : AgentEvent

    data class Question(
        val step: Int,
        val question: String,
    ) : AgentEvent

    data class Finished(
        val summary: String,
        val steps: Int,
    ) : AgentEvent

    data class Blocked(
        val reason: String,
        val steps: Int,
    ) : AgentEvent

    data class Failed(
        val reason: String,
        val steps: Int,
    ) : AgentEvent

    data object Cancelled : AgentEvent
}

/** Cooperative kill switch shared by the runtime and the executor. */
class AgentCancellation {
    @Volatile
    private var cancelled: Boolean = false

    val isCancelled: Boolean
        get() = cancelled

    fun cancel() {
        cancelled = true
    }

    /** Rearms the switch before a new task; a cancelled switch never runs anything. */
    fun reset() {
        cancelled = false
    }
}
