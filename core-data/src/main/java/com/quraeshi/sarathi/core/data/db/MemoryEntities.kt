package com.quraeshi.sarathi.core.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** The kinds of durable facts Sarathi is allowed to remember about the user. */
enum class MemoryCategory {
    /** Name, language, city, and other stable facts about the user. */
    IDENTITY,

    /** Likes, dislikes, and preferred ways of working. */
    PREFERENCE,

    /** People the user mentions, and how they relate to the user. */
    RELATIONSHIP,

    /** Repeating routines such as a morning alarm or a weekly call. */
    ROUTINE,

    /** Open tasks the user asked Sarathi to keep track of. */
    TASK,

    /** Anything else worth recalling, such as a saved address. */
    FACT,
}

/**
 * One durable memory item, stored only on this phone.
 *
 * A memory item outlives the conversation that produced it, so deleting a chat clears
 * [sourceSessionId] instead of deleting the memory itself.
 */
@Entity(
    tableName = "memory_items",
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sourceSessionId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["category", "createdAt"]),
        Index(value = ["sourceSessionId"]),
    ],
)
data class MemoryItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: MemoryCategory,
    val content: String,
    val pinned: Boolean = false,
    val sourceSessionId: Long? = null,
    val createdAt: Long,
    /** Optional expiry, used for time-bound memories such as a trip. Null means it never expires. */
    val expiresAt: Long? = null,
)
