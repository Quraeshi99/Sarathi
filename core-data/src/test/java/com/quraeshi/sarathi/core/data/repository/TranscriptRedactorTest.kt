package com.quraeshi.sarathi.core.data.repository

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TranscriptRedactorTest {
    private val redactor = TranscriptRedactor()

    @Test
    fun `a plain message is stored unchanged`() {
        val result = redactor.redact("open settings and search for wifi")

        assertEquals(RedactionStatus.CLEAN, result.status)
        assertEquals("open settings and search for wifi", result.text)
    }

    @Test
    fun `a password is masked and the rest of the sentence survives`() {
        val result = redactor.redact("my wifi password is hunter2 please help")

        assertEquals(RedactionStatus.REDACTED, result.status)
        assertFalse("hunter2" in result.text, result.text)
        assertTrue(result.text.contains("password [redacted]"), result.text)
        assertTrue(result.text.endsWith("please help"), result.text)
    }

    @Test
    fun `an otp, an api key and a card number are masked`() {
        val result = redactor.redact("otp 483920 card 4111 1111 1111 1111 key abcdef1234567890abcdef1234")

        assertEquals(RedactionStatus.REDACTED, result.status)
        assertFalse("483920" in result.text, result.text)
        assertFalse("4111" in result.text, result.text)
        assertFalse("abcdef1234567890abcdef1234" in result.text, result.text)
    }

    @Test
    fun `a short reply is still a real message`() {
        val result = redactor.redact("ok")

        assertEquals(RedactionStatus.CLEAN, result.status)
        assertEquals("ok", result.text)
    }

    @Test
    fun `a long message is not cut to the memory limit`() {
        val long = "a".repeat(2000)

        val result = redactor.redact(long)

        assertEquals(RedactionStatus.CLEAN, result.status)
        assertEquals(2000, result.text.length)
    }

    @Test
    fun `blank text stays blank`() {
        val result = redactor.redact("   ")

        assertEquals(RedactionStatus.CLEAN, result.status)
        assertEquals("   ", result.text)
    }
}
