package com.quraeshi.sarathi.core.data.repository

import com.quraeshi.sarathi.core.data.db.MessageAuthor
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LocalSessionSummarizerTest {
    private val summarizer = LocalSessionSummarizer()

    @Test
    fun `an empty conversation has no summary`() {
        assertNull(summarizer.summarize(emptyList()))
    }

    @Test
    fun `assistant-only messages have no summary`() {
        val messages =
            listOf(
                StoredMessage(1, MessageAuthor.ASSISTANT, "Opened settings.", 1),
                StoredMessage(2, MessageAuthor.ASSISTANT, "Stopped.", 2),
            )

        assertNull(summarizer.summarize(messages))
    }

    @Test
    fun `a single request becomes a short summary`() {
        val messages =
            listOf(
                StoredMessage(1, MessageAuthor.USER, "open settings", 1),
                StoredMessage(2, MessageAuthor.ASSISTANT, "Opened settings.", 2),
            )

        assertEquals("User asked: open settings", summarizer.summarize(messages))
    }

    @Test
    fun `several requests are listed in order with duplicates removed`() {
        val messages =
            listOf(
                StoredMessage(1, MessageAuthor.USER, "open settings", 1),
                StoredMessage(2, MessageAuthor.USER, "open   settings", 2),
                StoredMessage(3, MessageAuthor.USER, "search for battery", 3),
            )

        assertEquals("User asked: open settings; search for battery", summarizer.summarize(messages))
    }

    @Test
    fun `requests beyond the cap are counted not listed`() {
        val messages =
            (1..5).map { index -> StoredMessage(index.toLong(), MessageAuthor.USER, "request $index", index.toLong()) }

        val summary = requireNotNull(summarizer.summarize(messages))

        assertTrue(summary.contains("(+2 more)"), summary)
        assertTrue(summary.contains("request 3"), summary)
        assertTrue("request 4" !in summary, summary)
    }

    @Test
    fun `long requests are cut and the summary stays bounded`() {
        val messages =
            (1..4).map { index ->
                StoredMessage(
                    index.toLong(),
                    MessageAuthor.USER,
                    "request $index " + "word ".repeat(100),
                    index.toLong(),
                )
            }

        val summary = requireNotNull(summarizer.summarize(messages))

        assertTrue(summary.length <= LocalSessionSummarizer.MAX_SUMMARY_LENGTH, "length ${summary.length}")
        assertTrue(summary.endsWith("…"), summary)
        assertTrue(summary.length < 180, "summary must be cut, was ${summary.length}")
    }

    @Test
    fun `blank messages are ignored`() {
        val messages =
            listOf(
                StoredMessage(1, MessageAuthor.USER, "   ", 1),
                StoredMessage(2, MessageAuthor.USER, "open youtube", 2),
            )

        assertEquals("User asked: open youtube", summarizer.summarize(messages))
    }
}
