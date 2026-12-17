package com.quraeshi.sarathi.core.data.repository

import com.quraeshi.sarathi.core.data.db.MemoryCategory
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class MemoryExtractorTest {
    private val extractor = MemoryExtractor()

    @Test
    fun `identity statements are extracted`() {
        assertEquals(
            ExtractedMemory("I live in Pune", MemoryCategory.IDENTITY),
            extractor.extract("  I live in Pune.  "),
        )
        assertEquals(
            ExtractedMemory("My name is Alex", MemoryCategory.IDENTITY),
            extractor.extract("My name is Alex"),
        )
        assertEquals(
            ExtractedMemory("I work as a teacher", MemoryCategory.IDENTITY),
            extractor.extract("I work as a teacher"),
        )
        assertEquals(
            ExtractedMemory("Main Pune mein rehta hoon", MemoryCategory.IDENTITY),
            extractor.extract("Main Pune mein rehta hoon"),
        )
    }

    @Test
    fun `preferences are extracted and pronouns are ignored`() {
        assertEquals(
            ExtractedMemory("I like filter coffee", MemoryCategory.PREFERENCE),
            extractor.extract("I like filter coffee"),
        )
        assertEquals(
            ExtractedMemory("My favourite colour is blue", MemoryCategory.PREFERENCE),
            extractor.extract("My favourite colour is blue"),
        )
        assertEquals(
            ExtractedMemory("Mujhe chai pasand hai", MemoryCategory.PREFERENCE),
            extractor.extract("Mujhe chai pasand hai"),
        )
        assertNull(extractor.extract("I like it"))
        assertNull(extractor.extract("I like this"))
    }

    @Test
    fun `relationships are extracted`() {
        assertEquals(
            ExtractedMemory("My wife is a doctor", MemoryCategory.RELATIONSHIP),
            extractor.extract("My wife is a doctor"),
        )
        assertEquals(
            ExtractedMemory("My brother lives in Delhi", MemoryCategory.RELATIONSHIP),
            extractor.extract("My brother lives in Delhi"),
        )
    }

    @Test
    fun `routines, tasks and facts are extracted by category`() {
        assertEquals(
            ExtractedMemory("I go to the gym every morning", MemoryCategory.ROUTINE),
            extractor.extract("I go to the gym every morning"),
        )
        assertEquals(
            ExtractedMemory("Main roz walk karta hoon", MemoryCategory.ROUTINE),
            extractor.extract("Main roz walk karta hoon"),
        )
        assertEquals(
            ExtractedMemory("I have a dentist appointment on Friday", MemoryCategory.TASK),
            extractor.extract("I have a dentist appointment on Friday"),
        )
        assertEquals(
            ExtractedMemory("I am allergic to peanuts", MemoryCategory.FACT),
            extractor.extract("I am allergic to peanuts"),
        )
        assertEquals(
            ExtractedMemory("I have a dog", MemoryCategory.FACT),
            extractor.extract("I have a dog"),
        )
    }

    @Test
    fun `commands and questions are not extracted`() {
        assertNull(extractor.extract("open settings"))
        assertNull(extractor.extract("search for wifi"))
        assertNull(extractor.extract("I like coffee?"))
        assertNull(extractor.extract("What is my name?"))
    }

    @Test
    fun `blank and short messages are not extracted`() {
        assertNull(extractor.extract(""))
        assertNull(extractor.extract("   "))
        assertNull(extractor.extract("I like"))
        assertNull(extractor.extract("ok"))
    }

    @Test
    fun `long paragraphs are not extracted`() {
        val long = "I like coffee " + "and more words ".repeat(20)

        assertNull(extractor.extract(long))
    }

    @Test
    fun `trailing punctuation is dropped but inner text is kept`() {
        assertEquals(
            ExtractedMemory("I live in New Delhi", MemoryCategory.IDENTITY),
            extractor.extract("I   live\n in   New Delhi!!!"),
        )
    }
}
