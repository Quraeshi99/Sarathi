package com.quraeshi.sarathi.core.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** How a conversation ended. */
enum class SessionOutcome {
    /** Still running or resumed later. */
    OPEN,

    /** The last task completed without an error. */
    COMPLETED,

    /** The last task failed. */
    FAILED,

    /** The user stopped the task. */
    CANCELLED,
}

/** Main chat or a side thread, kept separate so side context can stay isolated. */
enum class ThreadType {
    MAIN,
    SIDE,
}

/** Who wrote a stored message. */
enum class MessageAuthor {
    USER,
    ASSISTANT,
    SYSTEM,
}

/** Result of one stored agent step. */
enum class StepOutcome {
    SUCCEEDED,
    FAILED,
    SKIPPED,
}

/** One conversation. Titles stay blank until the first user message names them. */
@Entity(tableName = "sessions", indices = [Index("startedAt")])
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val threadType: ThreadType = ThreadType.MAIN,
    val title: String = "",
    val summary: String? = null,
    val providerId: String? = null,
    val modelId: String? = null,
    val startedAt: Long,
    val endedAt: Long? = null,
    val outcome: SessionOutcome = SessionOutcome.OPEN,
)

/** One message inside a conversation. Deleting the session deletes its messages. */
@Entity(
    tableName = "messages",
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["sessionId", "createdAt"])],
)
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val author: MessageAuthor,
    val content: String,
    val createdAt: Long,
)

/** One executed agent step, stored for the history view without screen contents. */
@Entity(
    tableName = "steps",
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["sessionId", "stepIndex"])],
)
data class StepEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val stepIndex: Int,
    val actionType: String,
    val summary: String,
    val outcome: StepOutcome,
    val failureReason: String?,
    val createdAt: Long,
)

/**
 * Row returned by the conversation list query.
 *
 * The preview and count come from correlated subqueries, so one query fills the whole list and
 * the screen never runs a query per conversation.
 */
data class SessionSummaryRow(
    val id: Long,
    val title: String,
    val startedAt: Long,
    val threadType: ThreadType,
    val preview: String?,
    val messageCount: Int,
)
