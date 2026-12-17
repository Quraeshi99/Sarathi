package com.quraeshi.sarathi.core.model.provider

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ProviderRegistryTest {
    @Test
    fun `registry ids are unique and every field is present`() {
        val ids = ProviderRegistry.providers.map { provider -> provider.id }
        assertEquals(ids.size, ids.toSet().size)
        ProviderRegistry.providers.forEach { provider ->
            assertTrue(provider.id.isNotBlank())
            assertTrue(provider.displayName.isNotBlank())
            assertTrue(provider.description.isNotBlank())
            assertTrue(provider.capabilities.isNotEmpty(), provider.id)
            assertTrue(provider.defaultModels.isNotEmpty(), provider.id)
            assertTrue(provider.docsUrl.startsWith("https://"), provider.id)
            if (provider.allowsCustomEndpoint) {
                assertTrue(provider.baseUrl.isEmpty(), provider.id)
            } else {
                assertTrue(provider.baseUrl.startsWith("https://"), provider.id)
            }
        }
    }

    @Test
    fun `presets only reference registered providers`() {
        assertTrue(ProviderRegistry.presets.isNotEmpty())
        ProviderRegistry.presets.forEach { preset ->
            assertNotNull(ProviderRegistry.find(preset.conversationProviderId), preset.id)
            assertNotNull(ProviderRegistry.find(preset.actionProviderId), preset.id)
        }
    }

    @Test
    fun `capability checks allow supported pairs and block unknown or unsupported ones`() {
        assertEquals(
            CapabilityCheck.Allowed,
            ProviderRegistry.check(ProviderRegistry.GEMINI_LIVE, ProviderCapability.LIVE_VOICE),
        )
        assertEquals(
            CapabilityCheck.Blocked(CapabilityBlockReason.UNSUPPORTED_CAPABILITY),
            ProviderRegistry.check(ProviderRegistry.OPENROUTER, ProviderCapability.LIVE_VOICE),
        )
        assertEquals(
            CapabilityCheck.Blocked(CapabilityBlockReason.UNKNOWN_PROVIDER),
            ProviderRegistry.check("missing", ProviderCapability.CONVERSATION),
        )
    }

    @Test
    fun `only the custom provider allows a custom endpoint`() {
        ProviderRegistry.providers.forEach { provider ->
            assertEquals(provider.id == ProviderRegistry.CUSTOM_OPENAI, provider.allowsCustomEndpoint, provider.id)
        }
        assertEquals(ProviderRegistry.CUSTOM_OPENAI, ProviderRegistry.find("custom")?.id)
        assertNull(ProviderRegistry.find("does-not-exist"))
    }

    @Test
    fun `https endpoints are accepted and normalized`() {
        assertEquals(
            EndpointValidation.Valid("https://api.example.com/v1", isLocalhost = false),
            ProviderRegistry.validateEndpoint("  https://api.example.com/v1/  "),
        )
        val withPort = ProviderRegistry.validateEndpoint("https://api.example.com:8443/v1")
        assertEquals(EndpointValidation.Valid("https://api.example.com:8443/v1", false), withPort)
        assertEquals(
            EndpointValidation.Valid("https://api.example.com", false),
            ProviderRegistry.validateEndpoint("https://api.example.com/"),
        )
    }

    @Test
    fun `http is allowed only for explicit loopback hosts`() {
        listOf("localhost", "127.0.0.1", "[::1]").forEach { host ->
            val result = ProviderRegistry.validateEndpoint("http://$host:11434/v1")
            assertTrue(result is EndpointValidation.Valid, host)
            assertTrue((result as EndpointValidation.Valid).isLocalhost, host)
        }
        assertEquals(
            EndpointValidation.Invalid(EndpointError.INSECURE_SCHEME),
            ProviderRegistry.validateEndpoint("http://api.example.com/v1"),
        )
        assertEquals(
            EndpointValidation.Invalid(EndpointError.INSECURE_SCHEME),
            ProviderRegistry.validateEndpoint("http://localhost:8080", allowLocalhostHttp = false),
        )
    }

    @Test
    fun `malformed empty credential-bearing and hostless urls are rejected`() {
        assertEquals(
            EndpointValidation.Invalid(EndpointError.EMPTY),
            ProviderRegistry.validateEndpoint("   "),
        )
        assertEquals(
            EndpointValidation.Invalid(EndpointError.INVALID_URL),
            ProviderRegistry.validateEndpoint("ftp://example.com"),
        )
        assertEquals(
            EndpointValidation.Invalid(EndpointError.INVALID_URL),
            ProviderRegistry.validateEndpoint("not a url"),
        )
        assertEquals(
            EndpointValidation.Invalid(EndpointError.USER_INFO_NOT_ALLOWED),
            ProviderRegistry.validateEndpoint("https://user:pass@example.com/v1"),
        )
        assertEquals(
            EndpointValidation.Invalid(EndpointError.MISSING_HOST),
            ProviderRegistry.validateEndpoint("https:///v1"),
        )
    }
}
