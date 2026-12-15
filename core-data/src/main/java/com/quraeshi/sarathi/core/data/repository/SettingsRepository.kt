package com.quraeshi.sarathi.core.data.repository

import kotlinx.coroutines.flow.Flow

/**
 * Persistent user settings. The DataStore-backed implementation is added in Phase 2.
 */
interface SettingsRepository {
    val onboardingCompleted: Flow<Boolean>

    suspend fun setOnboardingCompleted(completed: Boolean)
}
