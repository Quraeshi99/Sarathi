package com.quraeshi.sarathi.core.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.quraeshi.sarathi.core.data.provider.HttpProviderConnectionTester
import com.quraeshi.sarathi.core.data.repository.DataStoreProviderConfigRepository
import com.quraeshi.sarathi.core.data.repository.ProviderConfigRepository
import com.quraeshi.sarathi.core.model.provider.ProviderConnectionTester
import com.quraeshi.sarathi.core.network.HttpClientFactory
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import java.io.File
import javax.inject.Qualifier
import javax.inject.Singleton

/** Marks the DataStore that holds non-secret provider configuration. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ProviderDataStore

/** Provides the provider configuration store outside the main settings file. */
@Module
@InstallIn(SingletonComponent::class)
object ProviderConfigDataModule {
    private const val PROVIDER_STORE_NAME = "provider_settings.preferences_pb"

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = HttpClientFactory().create()

    @Provides
    @Singleton
    @ProviderDataStore
    fun provideProviderDataStore(
        @ApplicationContext context: Context,
    ): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
            produceFile = { File(context.noBackupFilesDir, PROVIDER_STORE_NAME) },
        )
}

/** Binds the provider config repository. */
@Module
@InstallIn(SingletonComponent::class)
abstract class ProviderConfigBindingModule {
    @Binds
    @Singleton
    abstract fun bindProviderConfigRepository(
        implementation: DataStoreProviderConfigRepository,
    ): ProviderConfigRepository

    @Binds
    @Singleton
    abstract fun bindProviderConnectionTester(implementation: HttpProviderConnectionTester): ProviderConnectionTester
}
