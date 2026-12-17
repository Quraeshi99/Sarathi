package com.quraeshi.sarathi.core.model.provider

import com.quraeshi.sarathi.core.model.domain.RoutingMode
import com.quraeshi.sarathi.core.model.settings.ProviderSelection
import com.quraeshi.sarathi.core.model.settings.UserSettings

/** Why a capability could not be routed to a provider. */
enum class RouteBlockReason {
    NOT_CONFIGURED,
    UNKNOWN_PROVIDER,
    UNSUPPORTED_CAPABILITY,
}

/** Result of resolving one capability against the user's provider selection. */
sealed interface ProviderRoute {
    data class Ready(
        val provider: ProviderDescriptor,
        val modelId: String,
        val voice: String?,
    ) : ProviderRoute

    data class Unconfigured(
        val capability: ProviderCapability,
        val providerId: String?,
        val reason: RouteBlockReason,
    ) : ProviderRoute
}

/** Conversation and action routes resolved together for one session. */
data class SessionRoute(
    val conversation: ProviderRoute,
    val action: ProviderRoute,
    val singleModelMode: Boolean,
) {
    val ready: Boolean
        get() = conversation is ProviderRoute.Ready && action is ProviderRoute.Ready

    /** Explicit notice shown when one model handles both speech and screen actions. */
    val warning: String?
        get() =
            if (singleModelMode) {
                "Single-model mode uses one provider for voice and actions. Action accuracy may be lower."
            } else {
                null
            }
}

/** Resolves provider and model choices and fails closed when anything is missing. */
object ProviderRouter {
    fun conversation(settings: UserSettings): ProviderRoute =
        resolve(settings.voiceProvider, ProviderCapability.CONVERSATION)

    fun liveVoice(settings: UserSettings): ProviderRoute =
        resolve(settings.voiceProvider, ProviderCapability.LIVE_VOICE)

    fun action(settings: UserSettings): ProviderRoute =
        when (settings.routingMode) {
            RoutingMode.DUAL_BRAIN -> resolve(settings.actionProvider, ProviderCapability.ACTION_PLANNING)
            RoutingMode.SINGLE_MODEL -> resolve(settings.voiceProvider, ProviderCapability.ACTION_PLANNING)
        }

    fun session(settings: UserSettings): SessionRoute =
        SessionRoute(
            conversation = conversation(settings),
            action = action(settings),
            singleModelMode = settings.routingMode == RoutingMode.SINGLE_MODEL,
        )

    @Suppress("ReturnCount")
    fun resolve(
        selection: ProviderSelection,
        capability: ProviderCapability,
    ): ProviderRoute {
        val providerId = selection.providerId.trim()
        if (providerId.isEmpty()) {
            return ProviderRoute.Unconfigured(capability, null, RouteBlockReason.NOT_CONFIGURED)
        }
        val provider =
            ProviderRegistry.find(providerId)
                ?: return ProviderRoute.Unconfigured(
                    capability,
                    providerId,
                    RouteBlockReason.UNKNOWN_PROVIDER,
                )
        if (!provider.supports(capability)) {
            return ProviderRoute.Unconfigured(
                capability,
                providerId,
                RouteBlockReason.UNSUPPORTED_CAPABILITY,
            )
        }
        val modelId = selection.modelId.trim().ifEmpty { provider.defaultModels.firstOrNull().orEmpty() }
        return ProviderRoute.Ready(provider = provider, modelId = modelId, voice = provider.defaultVoice)
    }
}
