package com.quraeshi.sarathi.core.model.provider

import java.net.URI
import java.net.URISyntaxException

/** What a provider can be used for in the app. */
enum class ProviderCapability {
    /** Text conversation turns and summaries. */
    CONVERSATION,

    /** Low-latency bidirectional live voice sessions. */
    LIVE_VOICE,

    /** Planning phone actions from screen snapshots. */
    ACTION_PLANNING,

    /** Understanding screenshots and image input. */
    VISION,
}

/** How a provider request authenticates. */
enum class ProviderAuthType {
    /** The user supplies an API key stored in the encrypted secret store. */
    API_KEY,
}

/** Static description of one supported model provider. */
data class ProviderDescriptor(
    val id: String,
    val displayName: String,
    val description: String,
    val capabilities: Set<ProviderCapability>,
    val authType: ProviderAuthType,
    val defaultModels: List<String>,
    val defaultVoice: String?,
    val docsUrl: String,
    /** Base URL used for model listing and provider requests; blank for a user-supplied endpoint. */
    val baseUrl: String,
    /** Header that carries the API key. */
    val authHeaderName: String = "Authorization",
    /** Prefix placed before the key in the auth header, including a trailing space when needed. */
    val authHeaderPrefix: String = "Bearer ",
    /** Fixed headers a provider requires on every request. */
    val extraHeaders: Map<String, String> = emptyMap(),
    /** Only the custom OpenAI-compatible provider accepts a user-entered base URL. */
    val allowsCustomEndpoint: Boolean = false,
) {
    fun supports(capability: ProviderCapability): Boolean = capability in capabilities
}

/** A ready-made combination of providers for a common setup; never forced on the user. */
data class ProviderPreset(
    val id: String,
    val title: String,
    val description: String,
    val conversationProviderId: String,
    val actionProviderId: String,
    val singleModelWarning: Boolean = false,
)

/** Result of checking whether a provider can handle a capability. */
sealed interface CapabilityCheck {
    data object Allowed : CapabilityCheck

    data class Blocked(
        val reason: CapabilityBlockReason,
    ) : CapabilityCheck
}

/** Stable reasons the UI maps to localized explanations. */
enum class CapabilityBlockReason {
    UNKNOWN_PROVIDER,
    UNSUPPORTED_CAPABILITY,
}

/** Why a custom endpoint URL was refused. */
enum class EndpointError {
    EMPTY,
    INVALID_URL,
    INSECURE_SCHEME,
    USER_INFO_NOT_ALLOWED,
    MISSING_HOST,
}

/** Outcome of validating a custom endpoint URL before saving or testing it. */
sealed interface EndpointValidation {
    data class Valid(
        val url: String,
        val isLocalhost: Boolean,
    ) : EndpointValidation

    data class Invalid(
        val error: EndpointError,
    ) : EndpointValidation
}

/** Built-in provider catalog, capability checks, presets and endpoint validation rules. */
object ProviderRegistry {
    const val GEMINI_LIVE = "gemini-live"
    const val OPENAI_REALTIME = "openai-realtime"
    const val OPENAI = "openai"
    const val GEMINI = "gemini"
    const val ANTHROPIC = "anthropic"
    const val OPENROUTER = "openrouter"
    const val CUSTOM_OPENAI = "custom"

    private const val LOCALHOST = "localhost"
    private const val LOOPBACK_V4 = "127.0.0.1"
    private const val LOOPBACK_V6 = "::1"

    /** Every supported provider in display order. */
    val providers: List<ProviderDescriptor> =
        listOf(
            ProviderDescriptor(
                id = GEMINI_LIVE,
                displayName = "Gemini Live",
                description = "Google Gemini with live voice, vision and tool calling.",
                capabilities =
                    setOf(
                        ProviderCapability.CONVERSATION,
                        ProviderCapability.LIVE_VOICE,
                        ProviderCapability.ACTION_PLANNING,
                        ProviderCapability.VISION,
                    ),
                authType = ProviderAuthType.API_KEY,
                defaultModels = listOf("gemini-2.5-flash", "gemini-2.5-pro"),
                defaultVoice = "Puck",
                docsUrl = "https://ai.google.dev/gemini-api/docs",
                baseUrl = "https://generativelanguage.googleapis.com/v1beta",
                authHeaderName = "x-goog-api-key",
                authHeaderPrefix = "",
            ),
            ProviderDescriptor(
                id = OPENAI_REALTIME,
                displayName = "OpenAI Realtime",
                description = "OpenAI realtime voice and vision models.",
                capabilities =
                    setOf(
                        ProviderCapability.CONVERSATION,
                        ProviderCapability.LIVE_VOICE,
                        ProviderCapability.ACTION_PLANNING,
                        ProviderCapability.VISION,
                    ),
                authType = ProviderAuthType.API_KEY,
                defaultModels = listOf("gpt-4o-mini", "gpt-4o"),
                defaultVoice = "alloy",
                docsUrl = "https://platform.openai.com/docs/guides/realtime",
                baseUrl = "https://api.openai.com/v1",
            ),
            ProviderDescriptor(
                id = OPENAI,
                displayName = "OpenAI",
                description = "GPT text and vision models for chat and screen actions.",
                capabilities =
                    setOf(
                        ProviderCapability.CONVERSATION,
                        ProviderCapability.ACTION_PLANNING,
                        ProviderCapability.VISION,
                    ),
                authType = ProviderAuthType.API_KEY,
                defaultModels = listOf("gpt-4o-mini", "gpt-4o"),
                defaultVoice = null,
                docsUrl = "https://platform.openai.com/docs",
                baseUrl = "https://api.openai.com/v1",
            ),
            ProviderDescriptor(
                id = GEMINI,
                displayName = "Google Gemini",
                description = "Gemini text and vision models for chat and screen actions.",
                capabilities =
                    setOf(
                        ProviderCapability.CONVERSATION,
                        ProviderCapability.ACTION_PLANNING,
                        ProviderCapability.VISION,
                    ),
                authType = ProviderAuthType.API_KEY,
                defaultModels = listOf("gemini-2.5-flash", "gemini-2.5-pro"),
                defaultVoice = null,
                docsUrl = "https://ai.google.dev/gemini-api/docs",
                baseUrl = "https://generativelanguage.googleapis.com/v1beta",
                authHeaderName = "x-goog-api-key",
                authHeaderPrefix = "",
            ),
            ProviderDescriptor(
                id = ANTHROPIC,
                displayName = "Anthropic Claude",
                description = "Claude text and vision models for chat and screen actions.",
                capabilities =
                    setOf(
                        ProviderCapability.CONVERSATION,
                        ProviderCapability.ACTION_PLANNING,
                        ProviderCapability.VISION,
                    ),
                authType = ProviderAuthType.API_KEY,
                defaultModels = listOf("claude-3-5-sonnet-latest", "claude-3-5-haiku-latest"),
                defaultVoice = null,
                docsUrl = "https://docs.anthropic.com",
                baseUrl = "https://api.anthropic.com/v1",
                authHeaderName = "x-api-key",
                authHeaderPrefix = "",
                extraHeaders = mapOf("anthropic-version" to "2023-06-01"),
            ),
            ProviderDescriptor(
                id = OPENROUTER,
                displayName = "OpenRouter",
                description = "One key for many hosted chat and vision models.",
                capabilities =
                    setOf(
                        ProviderCapability.CONVERSATION,
                        ProviderCapability.ACTION_PLANNING,
                        ProviderCapability.VISION,
                    ),
                authType = ProviderAuthType.API_KEY,
                defaultModels = listOf("openai/gpt-4o-mini", "anthropic/claude-3.5-sonnet"),
                defaultVoice = null,
                docsUrl = "https://openrouter.ai/docs",
                baseUrl = "https://openrouter.ai/api/v1",
            ),
            ProviderDescriptor(
                id = CUSTOM_OPENAI,
                displayName = "Custom endpoint",
                description = "Any OpenAI-compatible endpoint, including a server on your LAN.",
                capabilities =
                    setOf(
                        ProviderCapability.CONVERSATION,
                        ProviderCapability.ACTION_PLANNING,
                        ProviderCapability.VISION,
                    ),
                authType = ProviderAuthType.API_KEY,
                defaultModels = listOf("gpt-4o-mini"),
                defaultVoice = null,
                docsUrl = "https://platform.openai.com/docs/api-reference",
                baseUrl = "",
                allowsCustomEndpoint = true,
            ),
        )

    /** Presets shown as optional starting points; the user still chooses and can edit everything. */
    val presets: List<ProviderPreset> =
        listOf(
            ProviderPreset(
                id = "gemini_all",
                title = "Gemini only",
                description = "Gemini Live for conversation and Gemini for actions.",
                conversationProviderId = GEMINI_LIVE,
                actionProviderId = GEMINI_LIVE,
            ),
            ProviderPreset(
                id = "openai_all",
                title = "OpenAI only",
                description = "OpenAI Realtime for conversation and OpenAI for actions.",
                conversationProviderId = OPENAI_REALTIME,
                actionProviderId = OPENAI_REALTIME,
            ),
            ProviderPreset(
                id = "gemini_live_openrouter_actions",
                title = "Gemini Live plus OpenRouter",
                description = "Gemini Live handles voice and chat; OpenRouter plans screen actions.",
                conversationProviderId = GEMINI_LIVE,
                actionProviderId = OPENROUTER,
            ),
            ProviderPreset(
                id = "custom_endpoint",
                title = "Custom endpoint",
                description = "Route both conversation and actions to your own compatible server.",
                conversationProviderId = CUSTOM_OPENAI,
                actionProviderId = CUSTOM_OPENAI,
                singleModelWarning = true,
            ),
        )

    fun find(id: String): ProviderDescriptor? = providers.firstOrNull { provider -> provider.id == id }

    fun require(id: String): ProviderDescriptor = find(id) ?: error("unknown provider id: $id")

    fun check(
        providerId: String,
        capability: ProviderCapability,
    ): CapabilityCheck {
        val provider = find(providerId)
        return when {
            provider == null -> CapabilityCheck.Blocked(CapabilityBlockReason.UNKNOWN_PROVIDER)
            !provider.supports(capability) ->
                CapabilityCheck.Blocked(CapabilityBlockReason.UNSUPPORTED_CAPABILITY)
            else -> CapabilityCheck.Allowed
        }
    }

    /**
     * Validates a custom endpoint URL. HTTPS is required everywhere except explicit loopback
     * hosts (`localhost`, `127.0.0.1`, `::1`), and credentials embedded in the URL are refused so
     * keys never land in settings or logs.
     */
    @Suppress("ReturnCount")
    fun validateEndpoint(
        raw: String,
        allowLocalhostHttp: Boolean = true,
    ): EndpointValidation {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return EndpointValidation.Invalid(EndpointError.EMPTY)
        }
        val uri =
            try {
                URI(trimmed)
            } catch (_: URISyntaxException) {
                return EndpointValidation.Invalid(EndpointError.INVALID_URL)
            }
        val scheme = uri.scheme?.lowercase()
        if (scheme != "https" && scheme != "http") {
            return EndpointValidation.Invalid(EndpointError.INVALID_URL)
        }
        if (!uri.userInfo.isNullOrEmpty()) {
            return EndpointValidation.Invalid(EndpointError.USER_INFO_NOT_ALLOWED)
        }
        val host = uri.host?.lowercase()
        if (host.isNullOrBlank()) {
            return EndpointValidation.Invalid(EndpointError.MISSING_HOST)
        }
        val bareHost = host.removePrefix("[").removeSuffix("]")
        val localhost = bareHost == LOCALHOST || bareHost == LOOPBACK_V4 || bareHost == LOOPBACK_V6
        if (scheme == "http" && !(localhost && allowLocalhostHttp)) {
            return EndpointValidation.Invalid(EndpointError.INSECURE_SCHEME)
        }
        val normalized = buildNormalized(scheme, host, uri.port, uri.rawPath)
        return EndpointValidation.Valid(url = normalized, isLocalhost = localhost)
    }

    private fun buildNormalized(
        scheme: String,
        host: String,
        port: Int,
        rawPath: String?,
    ): String {
        val authority = if (port >= 0) "$host:$port" else host
        val path = rawPath.orEmpty().trimEnd('/')
        return "$scheme://$authority$path"
    }
}
