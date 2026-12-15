package com.quraeshi.sarathi.core.model.action

/**
 * Version marker for the shared action schema. The schema types are shared by providers, the
 * safety guard, the executor, and the logger.
 */
object ActionSchema {
    const val VERSION: Int = 1
}

/** Limits applied to every parsed action before execution. */
data class ActionBounds(
    val maxX: Int = DEFAULT_MAX_COORDINATE,
    val maxY: Int = DEFAULT_MAX_COORDINATE,
    val maxDurationMillis: Int = DEFAULT_MAX_DURATION_MILLIS,
    val maxTextLength: Int = DEFAULT_MAX_TEXT_LENGTH,
    val maxReasonLength: Int = DEFAULT_MAX_REASON_LENGTH,
) {
    companion object {
        const val DEFAULT_MAX_COORDINATE = 10_000
        const val DEFAULT_MAX_DURATION_MILLIS = 10_000
        const val DEFAULT_MAX_TEXT_LENGTH = 2_000
        const val DEFAULT_MAX_REASON_LENGTH = 280
    }
}
