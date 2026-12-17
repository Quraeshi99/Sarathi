package com.quraeshi.sarathi.core.data.repository

/**
 * Condenses a finished conversation into a short summary.
 *
 * The summary is stored on the session row and never leaves the phone. It is an interface so a
 * provider-written summary can be added later, with the local implementation kept as the fallback
 * when the provider is missing or fails.
 */
fun interface SessionSummarizer {
    /** Returns a bounded summary, or null when the conversation has nothing worth summarizing. */
    fun summarize(messages: List<StoredMessage>): String?
}
