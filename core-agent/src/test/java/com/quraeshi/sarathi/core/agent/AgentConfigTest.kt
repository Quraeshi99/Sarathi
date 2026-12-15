package com.quraeshi.sarathi.core.agent

import com.quraeshi.sarathi.core.model.settings.SafetyLimits
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class AgentConfigTest {
    @Test
    fun `defaults come from the agent limits`() {
        val config = AgentConfig()

        assertEquals(AgentLimits.DEFAULT_MAX_STEPS, config.maxSteps)
        assertEquals(AgentLimits.MAX_TASK_DURATION_MILLIS, config.maxDurationMillis)
        assertEquals(AgentLimits.MAX_CONSECUTIVE_FAILURES, config.maxConsecutiveFailures)
    }

    @Test
    fun `user safety limits are converted to a runtime config`() {
        val config = AgentConfig.from(SafetyLimits(maxStepsPerTask = 8, maxSessionMinutes = 3))

        assertEquals(8, config.maxSteps)
        assertEquals(180_000L, config.maxDurationMillis)
    }

    @Test
    fun `invalid safety limits are clamped instead of violating the invariant`() {
        val config = AgentConfig.from(SafetyLimits(maxStepsPerTask = 0, maxSessionMinutes = 0))

        assertEquals(1, config.maxSteps)
        assertEquals(60_000L, config.maxDurationMillis)
    }

    @Test
    fun `invalid configuration is rejected`() {
        assertThrows(IllegalArgumentException::class.java) { AgentConfig(maxSteps = 0) }
        assertThrows(IllegalArgumentException::class.java) { AgentConfig(maxDurationMillis = 0) }
        assertThrows(IllegalArgumentException::class.java) { AgentConfig(maxConsecutiveFailures = 0) }
    }
}
