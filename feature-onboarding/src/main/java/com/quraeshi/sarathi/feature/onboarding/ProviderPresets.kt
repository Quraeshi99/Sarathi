package com.quraeshi.sarathi.feature.onboarding

/** Realtime voice providers offered during onboarding. */
val VoiceProviderPresets: List<ProviderPreset> =
    listOf(
        ProviderPreset(
            id = ProviderIds.OPENAI_REALTIME,
            nameRes = R.string.onboarding_provider_openai_realtime,
            descriptionRes = R.string.onboarding_provider_openai_realtime_description,
        ),
        ProviderPreset(
            id = ProviderIds.GEMINI_LIVE,
            nameRes = R.string.onboarding_provider_gemini_live,
            descriptionRes = R.string.onboarding_provider_gemini_live_description,
        ),
        ProviderPreset(
            id = ProviderIds.CUSTOM,
            nameRes = R.string.onboarding_provider_custom,
            descriptionRes = R.string.onboarding_provider_custom_description,
        ),
    )

/** Vision and action providers offered during onboarding. */
val ActionProviderPresets: List<ProviderPreset> =
    listOf(
        ProviderPreset(
            id = ProviderIds.OPENAI,
            nameRes = R.string.onboarding_provider_openai,
            descriptionRes = R.string.onboarding_provider_openai_description,
        ),
        ProviderPreset(
            id = ProviderIds.GEMINI,
            nameRes = R.string.onboarding_provider_gemini,
            descriptionRes = R.string.onboarding_provider_gemini_description,
        ),
        ProviderPreset(
            id = ProviderIds.ANTHROPIC,
            nameRes = R.string.onboarding_provider_anthropic,
            descriptionRes = R.string.onboarding_provider_anthropic_description,
        ),
        ProviderPreset(
            id = ProviderIds.CUSTOM,
            nameRes = R.string.onboarding_provider_custom,
            descriptionRes = R.string.onboarding_provider_custom_description,
        ),
    )
