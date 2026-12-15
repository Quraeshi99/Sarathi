package com.quraeshi.sarathi.feature.chat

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
)
