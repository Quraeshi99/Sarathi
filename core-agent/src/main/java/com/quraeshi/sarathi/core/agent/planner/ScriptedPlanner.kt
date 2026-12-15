package com.quraeshi.sarathi.core.agent.planner

import com.quraeshi.sarathi.core.agent.ActionPlanner
import com.quraeshi.sarathi.core.agent.PlanContext
import com.quraeshi.sarathi.core.common.result.AppError
import com.quraeshi.sarathi.core.common.result.ErrorCode
import com.quraeshi.sarathi.core.common.result.Outcome
import com.quraeshi.sarathi.core.model.action.ActionPlan

/**
 * Deterministic planner used by tests and by the instrumentation harness. It replays a fixed
 * script and records every context it was given, so the runtime loop can be asserted exactly.
 */
class ScriptedPlanner(
    private val script: List<Outcome<ActionPlan>>,
) : ActionPlanner {
    private val contexts = mutableListOf<PlanContext>()
    private var cursor = 0

    val recordedContexts: List<PlanContext>
        get() = contexts.toList()

    override suspend fun plan(context: PlanContext): Outcome<ActionPlan> {
        contexts += context
        if (cursor >= script.size) {
            return Outcome.Failure(
                AppError(code = ErrorCode.PROVIDER, message = "scripted planner ran out of steps"),
            )
        }
        val next = script[cursor]
        cursor++
        return next
    }

    companion object {
        fun of(vararg plans: ActionPlan): ScriptedPlanner = ScriptedPlanner(plans.map { Outcome.Success(it) })

        fun failing(message: String): ScriptedPlanner =
            ScriptedPlanner(
                listOf(Outcome.Failure(AppError(code = ErrorCode.PROVIDER, message = message))),
            )
    }
}
