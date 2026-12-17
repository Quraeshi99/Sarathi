package com.quraeshi.sarathi.core.model.provider

import com.quraeshi.sarathi.core.model.domain.RoutingMode
import com.quraeshi.sarathi.core.model.settings.ProviderSelection
import com.quraeshi.sarathi.core.model.settings.UserSettings
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ProviderRoutingTest {
    private fun settings(
        voice: ProviderSelection = ProviderSelection(),
        action: ProviderSelection = ProviderSelection(),
        mode: RoutingMode = RoutingMode.DUAL_BRAIN,
    ) = UserSettings(voiceProvider = voice, actionProvider = action, routingMode = mode)

    @Test
    fun `an empty selection fails closed with a not configured reason`() {
        val route = ProviderRouter.conversation(settings())

        assertEquals(
            ProviderRoute.Unconfigured(
                ProviderCapability.CONVERSATION,
                null,
                RouteBlockReason.NOT_CONFIGURED,
            ),
            route,
        )
    }

    @Test
    fun `unknown providers and unsupported capabilities are blocked`() {
        val unknown =
            ProviderRouter.resolve(
                ProviderSelection(providerId = "not-a-provider"),
                ProviderCapability.CONVERSATION,
            )
        assertEquals(
            ProviderRoute.Unconfigured(
                ProviderCapability.CONVERSATION,
                "not-a-provider",
                RouteBlockReason.UNKNOWN_PROVIDER,
            ),
            unknown,
        )

        val noVoice =
            ProviderRouter.resolve(
                ProviderSelection(providerId = ProviderRegistry.OPENROUTER),
                ProviderCapability.LIVE_VOICE,
            )
        assertEquals(
            ProviderRoute.Unconfigured(
                ProviderCapability.LIVE_VOICE,
                ProviderRegistry.OPENROUTER,
                RouteBlockReason.UNSUPPORTED_CAPABILITY,
            ),
            noVoice,
        )
    }

    @Test
    fun `a missing model falls back to the provider default`() {
        val route =
            ProviderRouter.resolve(
                ProviderSelection(providerId = ProviderRegistry.OPENAI_REALTIME, modelId = "   "),
                ProviderCapability.CONVERSATION,
            )

        assertTrue(route is ProviderRoute.Ready)
        route as ProviderRoute.Ready
        assertEquals(ProviderRegistry.OPENAI_REALTIME, route.provider.id)
        assertEquals("gpt-4o-mini", route.modelId)
        assertEquals("alloy", route.voice)
    }

    @Test
    fun `dual brain routes conversation and action providers independently`() {
        val route =
            ProviderRouter.session(
                settings(
                    voice = ProviderSelection(ProviderRegistry.GEMINI_LIVE, "gemini-2.5-pro"),
                    action = ProviderSelection(ProviderRegistry.OPENROUTER, "openai/gpt-4o-mini"),
                ),
            )

        assertTrue(route.ready)
        assertFalse(route.singleModelMode)
        assertEquals(
            ProviderRegistry.GEMINI_LIVE,
            (route.conversation as ProviderRoute.Ready).provider.id,
        )
        assertEquals(
            ProviderRegistry.OPENROUTER,
            (route.action as ProviderRoute.Ready).provider.id,
        )
        assertEquals(null, route.warning)
    }

    @Test
    fun `single model mode reuses the conversation provider for actions and warns`() {
        val route =
            ProviderRouter.session(
                settings(
                    voice = ProviderSelection(ProviderRegistry.GEMINI_LIVE),
                    action = ProviderSelection(ProviderRegistry.OPENROUTER),
                    mode = RoutingMode.SINGLE_MODEL,
                ),
            )

        assertTrue(route.ready)
        assertTrue(route.singleModelMode)
        assertEquals(
            ProviderRegistry.GEMINI_LIVE,
            (route.action as ProviderRoute.Ready).provider.id,
        )
        assertNotNull(route.warning)
        assertTrue(route.warning!!.contains("Action accuracy"))
    }

    @Test
    fun `single model mode still blocks when the shared provider cannot plan actions`() {
        val noActions =
            ProviderDescriptor(
                id = "voice-only",
                displayName = "Voice only",
                description = "Test double",
                capabilities = setOf(ProviderCapability.LIVE_VOICE),
                authType = ProviderAuthType.API_KEY,
                defaultModels = listOf("voice-model"),
                defaultVoice = "voice",
                docsUrl = "https://example.com",
                baseUrl = "https://example.com/v1",
            )
        assertFalse(noActions.supports(ProviderCapability.ACTION_PLANNING))
    }

    @Test
    fun `session is not ready when either route is unconfigured`() {
        val route =
            ProviderRouter.session(
                settings(voice = ProviderSelection(ProviderRegistry.GEMINI_LIVE)),
            )

        assertFalse(route.ready)
        assertTrue(route.conversation is ProviderRoute.Ready)
        assertTrue(route.action is ProviderRoute.Unconfigured)
    }
}
