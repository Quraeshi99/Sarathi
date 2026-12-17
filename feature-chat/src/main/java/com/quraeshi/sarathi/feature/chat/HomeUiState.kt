package com.quraeshi.sarathi.feature.chat

import com.quraeshi.sarathi.core.model.schedule.TaskRecurrence

/** A single conversation message. */
data class ChatMessage(
    val id: Long,
    val text: String,
    val fromUser: Boolean,
)

/** Status of one agent step shown in the step log. */
enum class StepStatus {
    DONE,
    FAILED,
    PENDING,
}

/** One entry in the ordered agent step log. */
data class StepEntry(
    val label: String,
    val status: StepStatus = StepStatus.PENDING,
)

/** One chat thread shown in the thread switcher. */
data class ThreadSummary(
    val id: Long,
    val title: String,
    val isSideThread: Boolean,
)

/** A parsed reminder waiting for the user to confirm before anything is saved. */
data class PendingReminder(
    val title: String,
    val triggerAt: Long,
    val recurrence: TaskRecurrence,
)

/** A risky action waiting for the user's approval. */
data class PendingConfirmation(
    val step: Int,
    val reason: String,
)

/** Everything the home screen renders. */
data class HomeUiState(
    val input: String = "",
    val messages: List<ChatMessage> = emptyList(),
    val steps: List<StepEntry> = emptyList(),
    val running: Boolean = false,
    val listening: Boolean = false,
    val accessibilityEnabled: Boolean = false,
    val pendingConfirmation: PendingConfirmation? = null,
    val threads: List<ThreadSummary> = emptyList(),
    val currentThreadId: Long? = null,
    val currentThreadTitle: String = "",
    val currentThreadIsSide: Boolean = false,
    val switcherOpen: Boolean = false,
    val threadQuery: String = "",
    val pendingRename: ThreadSummary? = null,
    val renameText: String = "",
    val mergeOpen: Boolean = false,
    val mergeSelected: Set<Long> = emptySet(),
    val pendingReminder: PendingReminder? = null,
)
