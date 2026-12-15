package com.quraeshi.sarathi.core.agent.planner

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class AppCatalogTest {
    private val catalog = AppCatalog()

    @Test
    fun `looks up an exact name`() {
        assertEquals("com.android.settings", catalog.resolve("settings"))
    }

    @Test
    fun `accepts the singular form of a plural name`() {
        assertEquals("com.android.settings", catalog.resolve("setting"))
        assertEquals("com.google.android.apps.photos", catalog.resolve("photo"))
        assertEquals("com.google.android.apps.messaging", catalog.resolve("message"))
    }

    @Test
    fun `accepts the plural form of a singular name`() {
        assertEquals("com.google.android.youtube", catalog.resolve("youtubes"))
    }

    @Test
    fun `ignores articles, possessives and the word app`() {
        assertEquals("com.android.settings", catalog.resolve("the settings app"))
        assertEquals("com.android.settings", catalog.resolve("my settings"))
        assertEquals("com.android.settings", catalog.resolve("Settings application"))
    }

    @Test
    fun `a typo is reported as a correction instead of a silent match`() {
        assertNull(catalog.resolve("youtub"))
        assertEquals("youtube", catalog.correctedLabel("youtub"))
        assertEquals("whatsapp", catalog.correctedLabel("whatsap"))
    }

    @Test
    fun `no correction is reported for a known name`() {
        assertNull(catalog.correctedLabel("settings"))
    }

    @Test
    fun `no correction is reported for an unrelated name`() {
        assertNull(catalog.correctedLabel("paperweight"))
        assertNull(catalog.correctedLabel("call"))
    }

    @Test
    fun `accepts a raw package name`() {
        assertEquals("com.example.custom", catalog.resolve("com.example.custom"))
    }

    @Test
    fun `rejects an unknown name`() {
        assertNull(catalog.resolve("foobar"))
        assertNull(catalog.resolve("   "))
        assertNull(catalog.resolve("com"))
    }
}
