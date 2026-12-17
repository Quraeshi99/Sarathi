package com.quraeshi.sarathi.core.data.repository

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class MemorySlotsTest {
    @Test
    fun `text normalization ignores case, spacing and trailing punctuation`() {
        assertEquals("lives in pune", normalizeMemoryText("  Lives   in\nPune!!!  "))
    }

    @Test
    fun `first-person and compact location phrasing share one slot`() {
        assertEquals(memorySlot("I live in Pune"), memorySlot("Lives in Pune"))
        assertEquals("LOCATION", memorySlot("Main Pune mein rehta hoon"))
    }

    @Test
    fun `name, work and birthday are single-valued slots`() {
        assertEquals("NAME", memorySlot("My name is Alex"))
        assertEquals("NAME", memorySlot("Mera naam Sam hai"))
        assertEquals("WORK", memorySlot("I work as a teacher"))
        assertEquals(memorySlot("Works at Acme"), memorySlot("I work at Acme"))
        assertEquals("BIRTHDAY", memorySlot("My birthday is 5 May"))
    }

    @Test
    fun `favourite uses the kind of thing as part of the slot`() {
        assertEquals(memorySlot("My favourite colour is blue"), memorySlot("My favorite color is blue"))
        assertNotEquals(memorySlot("My favourite colour is blue"), memorySlot("My favourite food is dal"))
    }

    @Test
    fun `a close relation's name has its own slot`() {
        assertEquals("RELATION_NAME:partner", memorySlot("My partner's name is Alex"))
        assertEquals(memorySlot("My partner's name is Alex"), memorySlot("My partner's name is Sam"))
        assertNotEquals(memorySlot("My partner's name is Alex"), memorySlot("My mother's name is Sam"))
    }

    @Test
    fun `multi-valued facts have no conflict slot`() {
        assertNull(memorySlot("I like filter coffee"))
        assertNull(memorySlot("I like green tea"))
        assertNull(memorySlot("I am allergic to peanuts"))
        assertNull(memorySlot("I have a dentist appointment on Friday"))
        assertNull(memorySlot("My wife lives in Delhi"))
        assertNull(memorySlot("I go to the gym every morning"))
    }
}
