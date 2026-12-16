package com.quraeshi.sarathi.core.data.repository

import com.quraeshi.sarathi.core.data.db.MemoryCategory
import javax.inject.Inject

/** Where a "remember" instruction belongs. */
enum class RememberDestination {
    /** How the assistant itself should behave: its name, tone, language or standing rules. */
    SOUL,

    /** A fact about the user or the world. */
    MEMORY,
}

/** A message that asks Sarathi to keep something for later. */
data class RememberRequest(
    val text: String,
    val category: MemoryCategory,
    val destination: RememberDestination,
)

/**
 * Recognises "remember ..." style messages and turns them into a memory request.
 *
 * The rules are small and deterministic: the parser runs offline, it cannot invent a memory, and
 * anything it does not recognise falls through to the normal command path. Trigger phrases exist
 * for English and for the Hinglish that people type on this phone; they are input patterns, not
 * user-facing copy.
 */
class RememberIntentParser
    @Inject
    constructor() {
        /** Returns the request, or null when the message is not a "remember" instruction. */
        fun parse(message: String): RememberRequest? {
            val trimmed = message.trim()
            val match = TRIGGER.find(trimmed).takeIf { trimmed.isNotEmpty() }
            return match?.let { found ->
                val text = trimmed.substring(found.range.last + 1).trim()
                val connector = found.groupValues[CONNECTOR_GROUP].lowercase()
                val destination = destinationOf(text)
                val category =
                    if (destination == RememberDestination.SOUL) {
                        MemoryCategory.FACT
                    } else {
                        categoryOf(text, connector)
                    }
                RememberRequest(text = text, category = category, destination = destination)
            }
        }

        /**
         * Guesses the category from the wording.
         *
         * Order matters: "my name is ..." is an identity fact even though it also reads like a
         * preference, and a routine mentions a day without being a task.
         */
        private fun categoryOf(
            text: String,
            connector: String,
        ): MemoryCategory {
            val lower = text.lowercase()
            val byHint =
                CATEGORY_HINTS.entries.firstOrNull { (_, hints) ->
                    hints.any { hint -> lower.contains(hint) }
                }
            return byHint?.key ?: if (connector == TASK_CONNECTOR) MemoryCategory.TASK else MemoryCategory.FACT
        }

        /**
         * Decides whether a note is about the assistant or about the user.
         *
         * A note that talks to or about the assistant ("your name", "you are", "reply in Hindi")
         * becomes a soul rule, because it changes how every reply is produced. Everything else is a
         * memory about the user. The lists are checked against lower-cased text.
         */
        private fun destinationOf(text: String): RememberDestination {
            val lower = text.lowercase()
            val aboutAssistant = SOUL_HINTS.any { hint -> lower.contains(hint) }
            return if (aboutAssistant) RememberDestination.SOUL else RememberDestination.MEMORY
        }

        private companion object {
            /**
             * Matches a trigger at the start of the message and consumes an optional connector.
             *
             * Group 1 is the connector: "remember to ..." is a task, while "remember that ..." is
             * usually a fact.
             */
            const val TRIGGER_PATTERN =
                """^(?:please\s+)?""" +
                    """(?:remember|note\s+down|note\s+kar\s+(?:lo|le|lena)|note|save|keep\s+in\s+mind""" +
                    """|don'?t\s+forget|yaad\s+rakh(?:o|na|e|ke)?)""" +
                    """\b\s*(?:(that|this|to|ki|ke)\b)?\s*[:\-]?\s*"""

            val TRIGGER = Regex(TRIGGER_PATTERN, RegexOption.IGNORE_CASE)

            const val CONNECTOR_GROUP = 1

            const val TASK_CONNECTOR = "to"

            /**
             * Phrases that talk about the assistant itself, including the Hinglish second person
             * ("tum" and "aap") that people use when they address it.
             */
            val SOUL_HINTS: List<String> =
                listOf(
                    "your name",
                    "your tone",
                    "your job",
                    "your role",
                    "you are",
                    "you're",
                    "you should",
                    "you must",
                    "you always",
                    "you never",
                    "you can",
                    "always reply",
                    "always answer",
                    "always respond",
                    "reply in",
                    "answer in",
                    "respond in",
                    "speak in",
                    "talk in",
                    "call yourself",
                    "be polite",
                    "be friendly",
                    "be brief",
                    "be short",
                    "keep it short",
                    "use english",
                    "use hindi",
                    "apna naam",
                    "tumhara naam",
                    "aapka naam",
                    "tum ho",
                    "aap ho",
                    "tum bano",
                    "aap bano",
                    "tum ",
                    "aap ",
                    "hamesha",
                    "kabhi mat",
                    "jawab do",
                    "jawab dena",
                )

            /**
             * Phrases that place a memory in a category, checked in this order. Lower case, because
             * they are compared against lower-cased text.
             */
            val CATEGORY_HINTS: LinkedHashMap<MemoryCategory, List<String>> =
                linkedMapOf(
                    MemoryCategory.IDENTITY to
                        listOf(
                            "my name is",
                            "my name's",
                            "mera naam",
                            "i am from",
                            "i'm from",
                            "i live in",
                            "i live at",
                            "main rehta",
                            "main rehti",
                            "my birthday",
                            "my email",
                            "my phone number",
                            "my number is",
                            "i work as",
                            "i work at",
                        ),
                    MemoryCategory.PREFERENCE to
                        listOf(
                            "i like",
                            "i love",
                            "i prefer",
                            "i hate",
                            "i don't like",
                            "i dont like",
                            "pasand",
                            "my favourite",
                            "my favorite",
                            "achha lagta",
                        ),
                    MemoryCategory.RELATIONSHIP to
                        listOf(
                            "my wife",
                            "my husband",
                            "my mother",
                            "my father",
                            "my mom",
                            "my mum",
                            "my dad",
                            "my brother",
                            "my sister",
                            "my son",
                            "my daughter",
                            "my friend",
                            "my boss",
                            "my colleague",
                            "meri wife",
                            "mera beta",
                            "meri beti",
                        ),
                    MemoryCategory.ROUTINE to
                        listOf(
                            "every day",
                            "every morning",
                            "every evening",
                            "every night",
                            "every week",
                            "every month",
                            "daily",
                            "roz",
                            "har din",
                            "har subah",
                            "har raat",
                            "weekly",
                            "monthly",
                        ),
                    MemoryCategory.TASK to
                        listOf(
                            "remind me",
                            "to do",
                            "todo",
                            "don't forget",
                            "dont forget",
                            "i need to",
                            "i have to",
                            "mujhe karna hai",
                            "pending",
                            "follow up",
                        ),
                )
        }
    }
