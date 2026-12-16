package com.quraeshi.sarathi.core.data.repository

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MemoryRedactorTest {
    private val redactor = MemoryRedactor()

    @Test
    fun `plain text is stored unchanged`() {
        val result = redactor.redact("Prefers a short morning walk")

        assertEquals(RedactionStatus.CLEAN, result.status)
        assertEquals("Prefers a short morning walk", result.text)
    }

    @Test
    fun `surrounding whitespace is trimmed`() {
        val result = redactor.redact("   Works night shifts   ")

        assertEquals("Works night shifts", result.text)
    }

    @Test
    fun `a password is replaced by a placeholder`() {
        val result = redactor.redact("my wifi password is hunter2")

        assertEquals(RedactionStatus.REDACTED, result.status)
        assertTrue("hunter2" !in result.text, "the secret value must not survive")
        assertTrue(result.text.contains("[redacted]"))
    }

    @Test
    fun `an otp and an api key are both masked`() {
        val result = redactor.redact("otp 483920 and api key sk-live-9f8a7b6c5d4e3f2a1b")

        assertEquals(RedactionStatus.REDACTED, result.status)
        assertTrue("483920" !in result.text)
        assertTrue("sk-live" !in result.text)
    }

    @Test
    fun `a card number is replaced by a card placeholder`() {
        val result = redactor.redact("card 4111 1111 1111 1111 expires soon")

        assertEquals(RedactionStatus.REDACTED, result.status)
        assertTrue("4111" !in result.text)
        assertTrue(result.text.contains(CARD_PLACEHOLDER))
    }

    @Test
    fun `a postal code after the word pin is not treated as a secret`() {
        val result = redactor.redact("pin code 411001")

        assertEquals(RedactionStatus.CLEAN, result.status)
        assertEquals("pin code 411001", result.text)
    }

    @Test
    fun `blank text is rejected`() {
        assertEquals(RedactionStatus.REJECTED, redactor.redact("").status)
        assertEquals(RedactionStatus.REJECTED, redactor.redact("    ").status)
    }

    @Test
    fun `very long text is cut to the memory limit`() {
        val result = redactor.redact("a".repeat(MemoryRepository.MAX_CONTENT_LENGTH + 200))

        assertEquals(MemoryRepository.MAX_CONTENT_LENGTH, result.text.length)
    }

    private companion object {
        const val CARD_PLACEHOLDER = "[redacted card]"
    }
}
