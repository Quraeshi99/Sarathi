package com.quraeshi.sarathi.feature.chat

import com.quraeshi.sarathi.core.agent.ConfirmationGate
import com.quraeshi.sarathi.core.agent.ConfirmationRequest
import kotlinx.coroutines.CompletableDeferred
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Bridges the agent's confirmation hook to the on-screen dialog.
 *
 * The agent suspends inside [confirm] until the user answers, so a declined step never runs. If
 * the task is cancelled the pending decision is dropped instead of blocking the conversation.
 */
@Singleton
class UiConfirmationGate
    @Inject
    constructor() : ConfirmationGate {
        private var pending: CompletableDeferred<Boolean>? = null

        override suspend fun confirm(request: ConfirmationRequest): Boolean {
            val decision = CompletableDeferred<Boolean>()
            pending = decision
            return try {
                decision.await()
            } finally {
                pending = null
            }
        }

        /** Settles the pending prompt. Answering twice is harmless. */
        fun resolve(approved: Boolean) {
            pending?.complete(approved)
        }

        /** Drops a prompt that the user can no longer answer. */
        fun cancel() {
            pending?.cancel()
        }
    }
