package com.quraeshi.sarathi.core.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.quraeshi.sarathi.core.data.repository.DataStorePersonaRepository
import com.quraeshi.sarathi.core.data.repository.DataStoreSettingsRepository
import com.quraeshi.sarathi.core.data.repository.PersonaRepository
import com.quraeshi.sarathi.core.data.repository.SettingsRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Provides the local settings store and its repository. */
@Module
@InstallIn(SingletonComponent::class)
object SettingsModule {
    private const val SETTINGS_STORE_NAME = "sarathi_settings"

    @Provides
    @Singleton
    fun provideSettingsDataStore(
        @ApplicationContext context: Context,
    ): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
            produceFile = { context.preferencesDataStoreFile(SETTINGS_STORE_NAME) },
        )
}

/** Binds the settings repository interface to its DataStore implementation. */
@Module
@InstallIn(SingletonComponent::class)
abstract class SettingsBindingModule {
    @Binds
    @Singleton
    abstract fun bindSettingsRepository(implementation: DataStoreSettingsRepository): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindPersonaRepository(implementation: DataStorePersonaRepository): PersonaRepository
}
