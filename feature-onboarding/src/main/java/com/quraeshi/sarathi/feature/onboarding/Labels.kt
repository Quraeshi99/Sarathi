package com.quraeshi.sarathi.feature.onboarding

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.quraeshi.sarathi.core.model.profile.AssistantRole
import com.quraeshi.sarathi.core.model.profile.AssistantTone

@StringRes
fun AssistantRole.labelRes(): Int =
    when (this) {
        AssistantRole.PERSONAL_ASSISTANT -> R.string.onboarding_role_personal_assistant
        AssistantRole.STUDY_PARTNER -> R.string.onboarding_role_study_partner
        AssistantRole.COACH -> R.string.onboarding_role_coach
        AssistantRole.COMPANION -> R.string.onboarding_role_companion
        AssistantRole.CUSTOM -> R.string.onboarding_role_custom
    }

@StringRes
fun AssistantTone.labelRes(): Int =
    when (this) {
        AssistantTone.FRIENDLY -> R.string.onboarding_tone_friendly
        AssistantTone.PROFESSIONAL -> R.string.onboarding_tone_professional
        AssistantTone.CALM -> R.string.onboarding_tone_calm
        AssistantTone.PLAYFUL -> R.string.onboarding_tone_playful
    }

@Composable
fun AssistantRole.label(): String = stringResource(labelRes())

@Composable
fun AssistantTone.label(): String = stringResource(labelRes())
