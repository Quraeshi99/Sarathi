package com.quraeshi.sarathi.feature.chat

import com.quraeshi.sarathi.core.data.repository.MemoryExtractor
import com.quraeshi.sarathi.core.data.repository.MemoryRepository
import com.quraeshi.sarathi.core.data.repository.RememberResult
import com.quraeshi.sarathi.core.data.repository.SettingsRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Saves durable facts mentioned in ordinary chat when automatic memory is enabled.
 *
 * Explicit "remember ..." notes go through [RememberNotes] and always work, even with automatic
 * memory turned off. This recorder is silent: it never changes the assistant reply, and a failed
 * extraction or database write can never break the chat turn. The stored text still passes through
 * the redactor inside [MemoryRepository].
 */
class AutoMemoryRecorder
    @Inject
    constructor(
        private val extractor: MemoryExtractor,
        private val memories: MemoryRepository,
        private val settings: SettingsRepository,
    ) {
        /** Returns true when a memory was stored; never throws. */
        suspend fun record(
            message: String,
            sessionId: Long?,
        ): Boolean {
            val enabled = runCatching { settings.settings.first().automaticMemory }.getOrDefault(false)
            val extracted = if (enabled) extractor.extract(message) else null
            val result =
                extracted?.let { found ->
                    runCatching {
                        memories.remember(found.text, found.category, sessionId)
                    }.getOrNull()
                }
            return result is RememberResult.Stored
        }
    }
