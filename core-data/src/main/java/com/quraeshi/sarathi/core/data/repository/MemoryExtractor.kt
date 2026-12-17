package com.quraeshi.sarathi.core.data.repository

import com.quraeshi.sarathi.core.data.db.MemoryCategory
import javax.inject.Inject

/** A durable fact pulled out of a natural message, ready to be stored. */
data class ExtractedMemory(
    val text: String,
    val category: MemoryCategory,
)

/**
 * Conservative, offline extraction of durable facts from ordinary chat messages.
 *
 * There is no language model yet, so the extractor only reacts to explicit first-person patterns
 * ("I live in ...", "my wife is ...", "I go to the gym every morning"). Commands, questions,
 * greetings and anything long or ambiguous are left alone: a missed memory is harmless, while a
 * noisy one would clutter the store and the prompt budget. The text is stored as the user wrote
 * it and still passes through [MemoryRedactor] in the repository.
 */
class MemoryExtractor
    @Inject
    constructor() {
        /** Returns the memory described by [message], or null when nothing durable is stated. */
        fun extract(message: String): ExtractedMemory? {
            val statement = normalize(message)
            val usable =
                statement.length in MIN_LENGTH..MAX_LENGTH &&
                    !statement.contains('?')
            return if (usable) classify(statement)?.let { category -> ExtractedMemory(statement, category) } else null
        }

        /** Lower-cased classification only; the stored text keeps the user's casing. */
        private fun classify(statement: String): MemoryCategory? {
            val lower = statement.lowercase()
            return PATTERN_RULES.firstOrNull { (_, pattern) -> pattern.containsMatchIn(lower) }?.first
                ?: remainingCategory(lower)
        }

        /** Categories that depend on a keyword anywhere in a first-person sentence. */
        private fun remainingCategory(lower: String): MemoryCategory? {
            val firstPerson = FIRST_PERSON.containsMatchIn(lower)
            return when {
                firstPerson && ROUTINE_CUE.containsMatchIn(lower) -> MemoryCategory.ROUTINE
                firstPerson && FACT_CUE.containsMatchIn(lower) -> MemoryCategory.FACT
                RELATIONSHIP.containsMatchIn(lower) -> MemoryCategory.RELATIONSHIP
                else -> null
            }
        }

        private fun normalize(message: String): String =
            message.replace(WHITESPACE, " ").trim().trimEnd('.', '!', ';', ',')

        companion object {
            /** Anything shorter than this cannot carry a usable fact. */
            const val MIN_LENGTH = 8

            /** Longer messages are paragraphs or commands, not a single durable fact. */
            const val MAX_LENGTH = 180

            private val WHITESPACE = Regex("\\s+")

            private const val IDENTITY_PATTERNS =
                """^(?:i\s+(?:live|stay|am\s+living)\s+in|i(?:'m|\s+am)\s+from|i\s+work\s+(?:as|at)|my\s+name\s+is|""" +
                    """my\s+birthday\s+is|mera\s+naam|meri\s+janamdin|main\s+.+\s+(?:mein|me)\s+rehta\s+hoon|""" +
                    """main\s+.+\s+(?:mein|me)\s+rehti\s+hoon|main\s+.+\s+(?:mein|me)\s+kaam\s+karta|""" +
                    """main\s+.+\s+(?:mein|me)\s+kaam\s+karti)\b"""

            private const val PREFERENCE_PATTERNS =
                """^(?:i\s+(?:really\s+|usually\s+)?(?:like|love|prefer|enjoy|hate|dislike)\s+""" +
                    """(?!it\b|this\b|that\b|them\b|him\b|her\b|you\b).{2,}|""" +
                    """my\s+(?:favourite|favorite)\s+.{2,}|mujhe\s+.+\s+pasand\s+hai)$"""

            private const val RELATIONSHIP_PATTERNS =
                """^my\s+(wife|husband|partner|mother|mom|mum|father|dad|brother|sister|son|daughter|""" +
                    """friend|boss|colleague|fianc[eé])\b"""

            private const val TASK_PATTERNS =
                """^i\s+(?:have|'ve\s+got)\s+(?:an?\s+)?(?:\w+\s+){0,3}""" +
                    """(?:appointment|meeting|deadline|exam|interview|flight|trip|class|payment|bill)\b"""

            private val IDENTITY = Regex(IDENTITY_PATTERNS)
            private val PREFERENCE = Regex(PREFERENCE_PATTERNS)
            private val RELATIONSHIP = Regex(RELATIONSHIP_PATTERNS)
            private val TASK = Regex(TASK_PATTERNS)

            private val PATTERN_RULES: List<Pair<MemoryCategory, Regex>> =
                listOf(
                    MemoryCategory.IDENTITY to IDENTITY,
                    MemoryCategory.PREFERENCE to PREFERENCE,
                    MemoryCategory.TASK to TASK,
                )

            private val FIRST_PERSON = Regex("""^(?:i|we|main|hum)\b""")

            private val ROUTINE_CUE =
                Regex(
                    """\b(?:every\s+(?:day|morning|evening|night|week|weekend|month)|""" +
                        """daily|weekly|monthly|roz|har\s+(?:din|subah|raat))\b""",
                )

            private val FACT_CUE =
                Regex(
                    """\b(?:allergic\s+to|i\s+have\s+(?:a|an)\s+""" +
                        """(?:dog|cat|pet|car|bike|house|flat|apartment)|i\s+own\s+(?:a|an)\s+)\b""",
                )
        }
    }
