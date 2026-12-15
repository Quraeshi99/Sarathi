package com.quraeshi.sarathi.core.agent

import com.quraeshi.sarathi.core.model.settings.SafetyLimits

/** Limits enforced for one agent task. */
data class AgentConfig(
    val maxSteps: Int = AgentLimits.DEFAULT_MAX_STEPS,
    val maxDurationMillis: Long = AgentLimits.MAX_TASK_DURATION_MILLIS,
    val maxConsecutiveFailures: Int = AgentLimits.MAX_CONSECUTIVE_FAILURES,
) {
    init {
        require(maxSteps > 0) { "maxSteps must be positive" }
        require(maxDurationMillis > 0) { "maxDurationMillis must be positive" }
        require(maxConsecutiveFailures > 0) { "maxConsecutiveFailures must be positive" }
    }

    companion object {
        /** Builds a runtime configuration from the user's persisted safety limits. */
        fun from(limits: SafetyLimits): AgentConfig =
            AgentConfig(
                maxSteps = limits.maxStepsPerTask.coerceAtLeast(1),
                maxDurationMillis = limits.maxSessionMinutes.coerceAtLeast(1) * 60_000L,
            )
    }
}
