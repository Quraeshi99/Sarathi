package com.quraeshi.sarathi.core.data.repository

import com.quraeshi.sarathi.core.common.text.TokenEstimator
import com.quraeshi.sarathi.core.data.db.MemoryCategory

/** What to recall for one prompt and how much room the caller has. */
data class MemoryQuery(
    /** The user's message; its keywords boost matching memories. */
    val text: String = "",
    /** When set, only memories in this category are considered. */
    val category: MemoryCategory? = null,
    /** Maximum tokens the selected memory lines may cost. */
    val budgetTokens: Int = MemoryRetriever.DEFAULT_BUDGET_TOKENS,
    /** When set, expired memories are filtered out. */
    val now: Long? = null,
)

/** Selected memories in ranked order, plus what did not fit the budget. */
data class RetrievedMemories(
    val items: List<MemoryItem>,
    val usedTokens: Int,
    val omitted: Int,
)

/**
 * Picks the memories worth putting in a prompt, deterministically and offline.
 *
 * Order: category and expiry filter first, then pinned status, keyword overlap with the message,
 * recency and finally id. Selection stops at the first memory that would exceed the token budget,
 * matching the prompt assembler's rule so the caller can predict what fits. Keyword matching is
 * deliberately simple substring matching over lower-cased words; no language model is involved.
 */
object MemoryRetriever {
    /** Default budget for memory lines in one prompt. */
    const val DEFAULT_BUDGET_TOKENS = 300

    private const val LINE_PREFIX = "- "
    private const val MIN_KEYWORD_LENGTH = 2

    private val WORD = Regex("[a-z0-9]+")

    private val STOP_WORDS =
        setOf(
            "a",
            "about",
            "am",
            "an",
            "and",
            "are",
            "as",
            "at",
            "be",
            "can",
            "do",
            "does",
            "for",
            "from",
            "i",
            "in",
            "is",
            "it",
            "me",
            "my",
            "of",
            "on",
            "or",
            "that",
            "the",
            "this",
            "to",
            "was",
            "what",
            "where",
            "who",
            "you",
            "your",
        )

    /** Selects memories for [query] within its token budget. */
    fun retrieve(
        memories: List<MemoryItem>,
        query: MemoryQuery,
    ): RetrievedMemories {
        val keywords = keywordsOf(query.text)
        val ranked =
            memories
                .filter { item -> query.category == null || item.category == query.category }
                .filter { item -> query.now == null || item.expiresAt == null || item.expiresAt > query.now }
                .map { item -> Ranked(item, hits = keywordHits(item.text, keywords)) }
                .sortedWith(
                    compareByDescending<Ranked> { ranked -> ranked.item.pinned }
                        .thenByDescending { ranked -> ranked.hits }
                        .thenByDescending { ranked -> ranked.item.createdAt }
                        .thenByDescending { ranked -> ranked.item.id },
                )
        val kept = mutableListOf<MemoryItem>()
        var used = 0
        for (entry in ranked) {
            val cost = TokenEstimator.estimate(LINE_PREFIX + entry.item.text)
            if (used + cost > query.budgetTokens) {
                break
            }
            kept += entry.item
            used += cost
        }
        return RetrievedMemories(
            items = kept,
            usedTokens = used,
            omitted = ranked.size - kept.size,
        )
    }

    private fun keywordsOf(text: String): Set<String> =
        WORD
            .findAll(text.lowercase())
            .map { match -> match.value }
            .filter { word -> word.length >= MIN_KEYWORD_LENGTH && word !in STOP_WORDS }
            .toSet()

    private fun keywordHits(
        text: String,
        keywords: Set<String>,
    ): Int = keywords.count { keyword -> text.contains(keyword, ignoreCase = true) }

    private data class Ranked(
        val item: MemoryItem,
        val hits: Int,
    )
}
