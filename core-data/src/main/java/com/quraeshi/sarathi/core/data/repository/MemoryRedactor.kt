package com.quraeshi.sarathi.core.data.repository

import javax.inject.Inject

/** What happened to a piece of text on its way into memory. */
enum class RedactionStatus {
    /** Nothing sensitive was found. */
    CLEAN,

    /** At least one part was replaced by a placeholder. */
    REDACTED,

    /** Nothing usable is left, so the memory must not be stored. */
    REJECTED,
}

/** The cleaned text and what was done to it. */
data class RedactionResult(
    val text: String,
    val status: RedactionStatus,
)

/** Below this, the text cannot say anything useful. */
private const val MIN_MEANINGFUL_LENGTH = 3

private const val CARD_PLACEHOLDER = "[redacted card]"
private const val TOKEN_PLACEHOLDER = "[redacted token]"

/**
 * A secret keyword followed by its value: "my password is hunter2", "api key: sk-...".
 *
 * "pin code" is excluded on purpose, because it usually means a postal code.
 */
private const val SECRET_KEYWORD_PATTERN =
    """\b(password|passcode|passphrase|otp|api[ _-]?key|secret|token|cvv)\b""" +
        """\s*(?:is|was|:|=)?\s*\S+"""

private val passwordPattern = Regex(SECRET_KEYWORD_PATTERN, RegexOption.IGNORE_CASE)

/** Card and account numbers: 13 to 19 digits, optionally grouped. */
private val cardPattern = Regex("""\b(?:\d[ -]?){12,18}\d\b""")

/** Long machine-generated strings such as keys and session tokens. */
private val tokenPattern = Regex("""\b(?=[A-Za-z0-9_-]*\d)[A-Za-z0-9_-]{24,}\b""")

/** Everything that is masked by a placeholder instead of being kept. */
private val secretMasks = listOf(cardPattern to CARD_PLACEHOLDER, tokenPattern to TOKEN_PLACEHOLDER)

/** Text after masking, and whether any masking happened. */
internal data class Masked(
    val text: String,
    val changed: Boolean,
)

/**
 * Replaces every secret-shaped value in [input] with a readable placeholder.
 *
 * Shared by the memory and transcript redactors so the same patterns protect both stores. The
 * placeholders match the wording the memory store already uses, keeping the two consistent.
 */
internal fun maskSecrets(input: String): Masked {
    var cleaned = input
    var changed = false
    passwordPattern.findAll(cleaned).toList().forEach { match ->
        cleaned = cleaned.replace(match.value, "${match.groupValues[1]} [redacted]")
        changed = true
    }
    secretMasks.forEach { (pattern, placeholder) ->
        pattern.findAll(cleaned).map { it.value }.toList().forEach { value ->
            cleaned = cleaned.replace(value, placeholder)
            changed = true
        }
    }
    return Masked(text = cleaned, changed = changed)
}

/**
 * Removes secrets from text before it is stored as a memory.
 *
 * The rules are deliberately conservative: a memory is a convenience, so losing a password-shaped
 * phrase is always better than keeping it. Everything matched is replaced by a readable placeholder
 * instead of being dropped silently, so the stored memory still makes sense to the user.
 */
class MemoryRedactor
    @Inject
    constructor() {
        /** Returns the cleaned text, a masked version of it, or a rejection. */
        fun redact(raw: String): RedactionResult {
            val trimmed = raw.trim()
            val masked = maskSecrets(trimmed)
            val bounded = masked.text.take(MemoryRepository.MAX_CONTENT_LENGTH).trim()
            val usable = trimmed.isNotEmpty() && bounded.length >= MIN_MEANINGFUL_LENGTH
            return if (usable) {
                RedactionResult(
                    text = bounded,
                    status = if (masked.changed) RedactionStatus.REDACTED else RedactionStatus.CLEAN,
                )
            } else {
                RedactionResult(text = "", status = RedactionStatus.REJECTED)
            }
        }
    }
