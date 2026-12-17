package com.quraeshi.sarathi.core.common.text

/**
 * Rough token estimate for mixed English and Hinglish text, shared by every token budget so the
 * prompt assembler and memory retrieval count the same way.
 */
object TokenEstimator {
    /** Average characters per token, rounded down conservatively when estimating cost. */
    const val CHARS_PER_TOKEN = 4

    /** Rounded up so short text still costs a token and empty text costs nothing. */
    fun estimate(text: String): Int = (text.length + CHARS_PER_TOKEN - 1) / CHARS_PER_TOKEN
}
