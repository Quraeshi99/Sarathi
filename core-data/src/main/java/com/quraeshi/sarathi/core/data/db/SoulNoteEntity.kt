package com.quraeshi.sarathi.core.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One rule about how the assistant itself should behave.
 *
 * A soul note is not a fact about the user. It describes the assistant: its name, tone, language or
 * a standing instruction, so it shapes every reply and is kept apart from the memory store.
 */
@Entity(
    tableName = "soul_notes",
    indices = [Index(value = ["createdAt"])],
)
data class SoulNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val content: String,
    val createdAt: Long,
)
