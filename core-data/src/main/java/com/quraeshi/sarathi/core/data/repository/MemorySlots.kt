package com.quraeshi.sarathi.core.data.repository

/** Lower-cased, whitespace-collapsed form used to spot duplicates and conflicting values. */
internal fun normalizeMemoryText(text: String): String =
    text
        .lowercase()
        .replace(WHITESPACE, " ")
        .trim()
        .trimEnd('.', '!', ',', ';', '?')

/**
 * Returns the single-valued fact slot a memory talks about, or null when several memories with
 * this shape can all be true at once.
 *
 * Only clear single-valued facts get a slot: the user's name, where they live, where they work,
 * their birthday, a favourite of a named kind, and a close relation's name. Likes, routines,
 * allergies and appointments deliberately return null so "I like coffee" and "I like tea" both
 * stay. Both the extractor's first-person phrasing and the compact "Lives in ..." phrasing map to
 * the same slot so they can conflict.
 */
internal fun memorySlot(text: String): String? {
    val lower = normalizeMemoryText(text)
    val favourite = FAVOURITE.find(lower)
    val relation = RELATION_NAME.find(lower)
    return when {
        NAME.containsMatchIn(lower) -> SLOT_NAME
        LOCATION.containsMatchIn(lower) -> SLOT_LOCATION
        WORK.containsMatchIn(lower) -> SLOT_WORK
        BIRTHDAY.containsMatchIn(lower) -> SLOT_BIRTHDAY
        favourite != null -> SLOT_FAVOURITE_PREFIX + canonicalNoun(favourite.groupValues[GROUP_NOUN])
        relation != null -> SLOT_RELATION_NAME_PREFIX + relation.groupValues[GROUP_NOUN]
        else -> null
    }
}

private const val SLOT_NAME = "NAME"
private const val SLOT_LOCATION = "LOCATION"
private const val SLOT_WORK = "WORK"
private const val SLOT_BIRTHDAY = "BIRTHDAY"
private const val SLOT_FAVOURITE_PREFIX = "FAVOURITE:"
private const val SLOT_RELATION_NAME_PREFIX = "RELATION_NAME:"
private const val GROUP_NOUN = 1
private const val COLOR = "color"
private const val COLOUR = "colour"

/** Keeps US and UK spellings of "color" in the same favourite slot. */
private fun canonicalNoun(noun: String): String = if (noun == COLOR) COLOUR else noun

private val WHITESPACE = Regex("\\s+")
private val NAME = Regex("""^(?:my\s+)?name\s+is\b|^mera\s+naam\b""")
private val LOCATION =
    Regex(
        """^(?:i\s+)?(?:live|stay|am\s+living)\s+in\b|^(?:lives|stays)\s+in\b|""" +
            """^main\s+.+\s+(?:mein|me)\s+(?:rehta|rehti)\s+hoon\b""",
    )
private val WORK =
    Regex(
        """^(?:i\s+)?(?:work|works)\s+(?:as|at)\b|""" +
            """^main\s+.+\s+kaam\s+(?:karta|karti)\s+hoon\b""",
    )
private val BIRTHDAY = Regex("""\bbirthday\s+is\b|^meri\s+janamdin\b""")
private val FAVOURITE = Regex("""^(?:my\s+)?favou?rite\s+([a-z]+)\s+is\b""")
private val RELATION_NAME =
    Regex(
        """^my\s+(wife|husband|partner|girlfriend|boyfriend|fiance?e|son|daughter|brother|sister|""" +
            """mother|mom|mum|father|dad)(?:'s|s')\s+name\s+is\b""",
    )
