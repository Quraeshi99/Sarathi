package com.quraeshi.sarathi.feature.chat

import com.quraeshi.sarathi.core.data.repository.MemoryRepository
import com.quraeshi.sarathi.core.data.repository.RememberIntentParser
import com.quraeshi.sarathi.core.data.repository.RememberRequest
import com.quraeshi.sarathi.core.data.repository.RememberResult
import javax.inject.Inject

/**
 * Turns a "remember ..." chat message into a stored memory and the reply the transcript records.
 *
 * Keeping this out of the view model makes the mapping testable without Android: given a repository
 * outcome, the conversation records the sentence that says whether anything was saved.
 */
class MemoryNotes
    @Inject
    constructor(
        private val memories: MemoryRepository,
        private val parser: RememberIntentParser,
        private val strings: ChatStrings,
    ) {
        /** The memory request inside [message], or null when the message is a regular command. */
        fun requestIn(message: String): RememberRequest? = parser.parse(message)

        /** Stores [request] and returns what the screen should show and say. */
        suspend fun save(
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

                null -> Outcome(saved = false, reply = strings.memoryFailed())
            }
        }

        /** What the conversation records after a save attempt. */
        data class Outcome(
            val saved: Boolean,
            val reply: String,
        )
    }
