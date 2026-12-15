package com.quraeshi.sarathi.core.agent

import kotlinx.coroutines.flow.StateFlow

/**
 * Reports whether the automation backend (the accessibility service) is available.
 *
 * The runtime does not depend on the Android service directly, so the chat UI can explain a
 * missing permission before a task starts instead of failing on the first step.
 */
interface AgentAvailability {
    val connected: StateFlow<Boolean>
}
