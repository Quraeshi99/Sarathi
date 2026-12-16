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
 * outcome, the screen always shows the exact text that reached the database plus the sentence that
 * belongs in the conversation.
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
                is RememberResult.Stored ->
                    Outcome(
                        notice = MemoryNotice(result.item.id, result.item.text, result.redacted),
                        reply = strings.memorySaved(result.redacted),
                    )

                RememberResult.Rejected ->
                    Outcome(
                        notice = MemoryNotice(memoryId = null, text = "", redacted = false),
                        reply = strings.memoryRejected(),
                    )

                null ->
                    Outcome(
                        notice = MemoryNotice(memoryId = null, text = "", redacted = false),
                        reply = strings.memoryFailed(),
                    )
            }
        }

        /** Removes one memory, which is what the confirmation card's undo does. */
        suspend fun forget(id: Long) {
            memories.forget(id)
        }

        /** What the screen needs after a save attempt. */
        data class Outcome(
            val notice: MemoryNotice,
            val reply: String,
        )
    }
