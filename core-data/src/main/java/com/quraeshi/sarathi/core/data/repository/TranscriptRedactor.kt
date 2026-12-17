package com.quraeshi.sarathi.core.data.repository

import javax.inject.Inject

/**
 * Masks secrets in a chat message before it is written to the transcript.
 *
 * Unlike [MemoryRedactor] this never rejects text and never cuts it to the memory limit: a
 * conversation turn is stored as written apart from masked secrets, and a short reply such as "ok"
 * is a real message. The status is [RedactionStatus.REDACTED] when at least one secret was masked.
 */
class TranscriptRedactor
    @Inject
    constructor() {
        /** Returns the message with any secret-shaped part replaced by a placeholder. */
        fun redact(raw: String): RedactionResult {
            val masked = maskSecrets(raw)
            return RedactionResult(
                text = masked.text,
                status = if (masked.changed) RedactionStatus.REDACTED else RedactionStatus.CLEAN,
            )
        }
    }
