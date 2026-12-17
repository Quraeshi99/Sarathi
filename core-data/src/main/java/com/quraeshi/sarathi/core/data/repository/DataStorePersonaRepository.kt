package com.quraeshi.sarathi.core.data.repository

import com.quraeshi.sarathi.core.model.profile.AssistantProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** Reads the assistant identity from the local settings store. */
class DataStorePersonaRepository
    @Inject
    constructor(
        private val settings: SettingsRepository,
    ) : PersonaRepository {
        override fun observePersona(): Flow<AssistantProfile> =
            settings.settings
                .map { snapshot -> snapshot.assistantProfile }
                .distinctUntilChanged()

        override suspend fun persona(): AssistantProfile = observePersona().first()
    }
