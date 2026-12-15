package com.quraeshi.sarathi.core.model.action

import kotlinx.serialization.Serializable

/**
 * One planned step: the action itself plus the planner's reason and confidence.
 *
 * The wire format is flat, matching `docs/ARCHITECTURE.md`:
 * `{"action":"tap","target":{...},"reason":"...","confidence":0.9}`.
 */
@Serializable
data class ActionPlan(
    val action: AgentAction,
    val reason: String = "",
    val confidence: Double = DEFAULT_CONFIDENCE,
) {
    companion object {
        const val DEFAULT_CONFIDENCE = 1.0
    }
}
