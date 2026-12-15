package com.quraeshi.sarathi.core.agent

/** Default execution limits enforced by the agent runtime. */
object AgentLimits {
    const val DEFAULT_MAX_STEPS: Int = 20
    const val MAX_TASK_DURATION_MILLIS: Long = 120_000L
    const val MAX_CONSECUTIVE_FAILURES: Int = 3
}
