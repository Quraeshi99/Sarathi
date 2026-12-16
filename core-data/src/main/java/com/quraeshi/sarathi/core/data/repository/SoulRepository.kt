package com.quraeshi.sarathi.core.data.repository

import kotlinx.coroutines.flow.Flow

/** One standing rule about the assistant itself. */
data class SoulNote(
    val id: Long,
    val text: String,
    val createdAt: Long,
)

/** Outcome of adding a rule to the assistant's soul. */
sealed interface SoulResult {
    /** The rule was stored, possibly with secret-looking parts replaced by placeholders. */
    data class Stored(
        val note: SoulNote,
        val redacted: Boolean,
    ) : SoulResult

    /** Nothing was stored because the text was empty or entirely sensitive. */
    data object Rejected : SoulResult
}

/**
 * The assistant's own rules: how it should speak, what it should call itself, and standing
 * instructions.
 *
 * A soul note describes the assistant, not the user, so it is stored apart from [MemoryRepository]
 * and is meant to reach every prompt. Like memory, it never leaves the phone and passes through
 * [MemoryRedactor] before it is written.
 */
interface SoulRepository {
    /** Every rule, newest first. */
    fun observeNotes(): Flow<List<SoulNote>>

    /** Cleans and stores one rule, rejecting text that is empty or entirely sensitive. */
    suspend fun add(text: String): SoulResult

    /** Removes one rule from the device. */
    suspend fun forget(id: Long)

    /** Removes every rule from the device. */
    suspend fun forgetAll()

    suspend fun count(): Int

    companion object {
        /** Rules are short by nature; anything longer is cut down. */
        const val MAX_CONTENT_LENGTH = 300
    }
}
