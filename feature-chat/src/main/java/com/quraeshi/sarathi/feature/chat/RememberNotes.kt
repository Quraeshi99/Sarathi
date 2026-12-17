package com.quraeshi.sarathi.feature.chat

import com.quraeshi.sarathi.core.data.repository.MemoryRepository
import com.quraeshi.sarathi.core.data.repository.RememberDestination
import com.quraeshi.sarathi.core.data.repository.RememberIntentParser
import com.quraeshi.sarathi.core.data.repository.RememberRequest
import com.quraeshi.sarathi.core.data.repository.RememberResult
import com.quraeshi.sarathi.core.data.repository.SoulRepository
import com.quraeshi.sarathi.core.data.repository.SoulResult
import javax.inject.Inject

/**
 * Turns a "remember ..." message into either a soul rule or a memory, plus the reply the transcript
 * records.
 *
 * The parser decides the destination, so the user never has to think about it: anything about how
 * the assistant itself should behave becomes a soul rule, and anything about the user becomes a
 * memory. Keeping this out of the view model makes the routing testable without Android.
 */
class RememberNotes
    @Inject
    constructor(
        private val memories: MemoryRepository,
        private val soul: SoulRepository,
        private val parser: RememberIntentParser,
        private val strings: ChatStrings,
    ) {
        /** The instruction inside [message], or null when the message is a regular command. */
        fun requestIn(message: String): RememberRequest? = parser.parse(message)

        /** Stores the instruction where it belongs and returns what the conversation should say. */
        suspend fun save(
            request: RememberRequest,
            sessionId: Long?,
        ): Outcome =
            when (request.destination) {
                RememberDestination.SOUL -> saveSoul(request.text)
                RememberDestination.MEMORY -> saveMemory(request, sessionId)
            }

        private suspend fun saveSoul(text: String): Outcome {
            val result = runCatching { soul.add(text) }.getOrNull()
            return when (result) {
                is SoulResult.Stored -> Outcome(saved = true, reply = strings.soulSaved(result.redacted))
                SoulResult.Rejected -> Outcome(saved = false, reply = strings.memoryRejected())
                null -> Outcome(saved = false, reply = strings.soulFailed())
            }
        }

        private suspend fun saveMemory(
            request: RememberRequest,
            sessionId: Long?,
        ): Outcome {
            val result =
                runCatching {
                    memories.remember(request.text, request.category, sessionId)
                }.getOrNull()
            return when (result) {
                is RememberResult.Stored -> Outcome(saved = true, reply = strings.memorySaved(result.redacted))
                RememberResult.Rejected -> Outcome(saved = false, reply = strings.memoryRejected())
                is RememberResult.Conflict -> {
                    Outcome(saved = false, reply = strings.memoryConflict(result.kept.text))
                }

                null -> Outcome(saved = false, reply = strings.memoryFailed())
            }
        }

        /** What the conversation records after a save attempt. */
        data class Outcome(
            val saved: Boolean,
            val reply: String,
        )
    }
