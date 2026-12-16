package com.quraeshi.sarathi.core.data.repository

import com.quraeshi.sarathi.core.data.db.MemoryCategory
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class RememberIntentParserTest {
    private val parser = RememberIntentParser()

    @Test
    fun `plain commands are not memory requests`() {
        assertNull(parser.parse("open YouTube and search for lofi music"))
        assertNull(parser.parse("go back home"))
        assertNull(parser.parse(""))
        assertNull(parser.parse("   "))
    }

    @Test
    fun `remember that keeps the fact and drops the connector`() {
        val request = parser.parse("remember that I like filter coffee")

        assertNotNull(request)
        assertEquals("I like filter coffee", request?.text)
        assertEquals(MemoryCategory.PREFERENCE, request?.category)
    }

    @Test
    fun `trigger matching ignores case`() {
        val request = parser.parse("REMEMBER THAT MY NAME IS ALEX")

        assertEquals("MY NAME IS ALEX", request?.text)
        assertEquals(MemoryCategory.IDENTITY, request?.category)
    }

    @Test
    fun `remember to marks the note as a task`() {
        val request = parser.parse("please remember to pay the electricity bill")

        assertNotNull(request)
        assertEquals("pay the electricity bill", request?.text)
        assertEquals(MemoryCategory.TASK, request?.category)
    }

    @Test
    fun `hinglish triggers are understood`() {
        val request = parser.parse("yaad rakho ki mera naam Alex hai")

        assertNotNull(request)
        assertEquals("mera naam Alex hai", request?.text)
        assertEquals(MemoryCategory.IDENTITY, request?.category)
    }

    @Test
    fun `hinglish preference is categorised`() {
        val request = parser.parse("yaad rakhna mujhe green chai pasand hai")

        assertEquals("mujhe green chai pasand hai", request?.text)
        assertEquals(MemoryCategory.PREFERENCE, request?.category)
    }

    @Test
    fun `routines win over tasks`() {
        val request = parser.parse("note that I walk every morning at six")

        assertEquals(MemoryCategory.ROUTINE, request?.category)
    }

    @Test
    fun `relationships are recognised`() {
        val request = parser.parse("remember my wife's birthday is on 4 May")

        assertEquals(MemoryCategory.RELATIONSHIP, request?.category)
    }

    @Test
    fun `unclassified facts fall back to fact`() {
        val request = parser.parse("remember that the parking level is P2")

        assertEquals("the parking level is P2", request?.text)
        assertEquals(MemoryCategory.FACT, request?.category)
    }

    @Test
    fun `facts about the user go to memory`() {
        assertEquals(RememberDestination.MEMORY, parser.parse("remember that I like filter coffee")?.destination)
        assertEquals(RememberDestination.MEMORY, parser.parse("remember my wife's birthday is on 4 May")?.destination)
    }

    @Test
    fun `rules about the assistant go to the soul`() {
        assertEquals(RememberDestination.SOUL, parser.parse("remember that your name is Mitra")?.destination)
        assertEquals(RememberDestination.SOUL, parser.parse("remember you are my study partner")?.destination)
        assertEquals(RememberDestination.SOUL, parser.parse("remember to always reply in Hindi")?.destination)
        assertEquals(RememberDestination.SOUL, parser.parse("yaad rakho ki tum mera dost ho")?.destination)
    }

    @Test
    fun `soul rules do not carry a memory category`() {
        val request = parser.parse("remember you are my study partner")

        assertEquals(MemoryCategory.FACT, request?.category)
        assertEquals(RememberDestination.SOUL, request?.destination)
    }

    @Test
    fun `a bare trigger becomes an empty request the repository can reject`() {
        val request = parser.parse("remember")

        assertNotNull(request)
        assertEquals("", request?.text)
    }

    @Test
    fun `colon and dash separators are accepted`() {
        assertEquals("gate code is at the desk", parser.parse("note: gate code is at the desk")?.text)
        assertEquals("water the plants", parser.parse("remember - water the plants")?.text)
    }

    @Test
    fun `surrounding whitespace is trimmed`() {
        assertEquals("buy milk", parser.parse("   remember that   buy milk   ")?.text)
    }
}
