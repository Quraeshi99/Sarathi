package com.quraeshi.sarathi.core.data.repository

import com.quraeshi.sarathi.core.data.db.MessageAuthor
import javax.inject.Inject

/**
 * Deterministic, offline summary of a conversation.
 *
 * It lists the user's distinct requests in order, bounded in both count and length, so the result
 * is predictable and fits in a single row. Assistant replies are skipped because they are status
 * lines rather than requests. This is the fallback path for the provider-written summary planned
 * for the provider phase.
 */
class LocalSessionSummarizer
    @Inject
    constructor() : SessionSummarizer {
        override fun summarize(messages: List<StoredMessage>): String? {
            val requests =
                messages
                    .filter { message -> message.author == MessageAuthor.USER }
                    .map { message -> message.text.replace(WHITESPACE, " ").trim() }
                    .filter { text -> text.isNotEmpty() }
                    .distinct()
            if (requests.isEmpty()) return null
            val shown = requests.take(MAX_REQUESTS).map { request -> request.take(REQUEST_MAX_LENGTH).trim() }
            val hidden = requests.size - shown.size
            val body = shown.joinToString(separator = "; ")
            val withMore = if (hidden > 0) "$body (+$hidden more)" else body
            return bound("User asked: $withMore")
        }

        private fun bound(text: String): String =
            if (text.length <= MAX_SUMMARY_LENGTH) {
                text
            } else {
                text.take(MAX_SUMMARY_LENGTH - ELLIPSIS.length).trimEnd() + ELLIPSIS
            }

        companion object {
            /** Hard limit for the stored summary, small enough for a single list row. */
            const val MAX_SUMMARY_LENGTH = 180

            /** How many distinct user requests are listed before the rest are counted. */
            const val MAX_REQUESTS = 3

            /** Each listed request is cut to this length so three of them still fit. */
            const val REQUEST_MAX_LENGTH = 60

            private const val ELLIPSIS = "…"
            private val WHITESPACE = Regex("\\s+")
        }
    }
