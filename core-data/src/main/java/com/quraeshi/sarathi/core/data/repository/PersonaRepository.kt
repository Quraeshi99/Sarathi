package com.quraeshi.sarathi.core.data.repository

import com.quraeshi.sarathi.core.model.profile.AssistantProfile
import kotlinx.coroutines.flow.Flow

/**
 * The assistant's identity as the rest of the app reads it.
 *
 * A separate contract from [SettingsRepository] so prompt building depends on the persona alone and
 * not on the whole settings surface. When the user has never personalised it, the default profile is
 * returned, so a prompt always has a name and a tone.
 */
interface PersonaRepository {
    /** Live identity; emits the default profile when nothing has been saved. */
    fun observePersona(): Flow<AssistantProfile>

    /** One-shot read for a caller that is about to build a prompt. */
    suspend fun persona(): AssistantProfile
}
