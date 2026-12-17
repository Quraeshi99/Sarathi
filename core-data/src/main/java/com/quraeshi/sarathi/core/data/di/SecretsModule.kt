package com.quraeshi.sarathi.core.data.di

import android.content.Context
import com.quraeshi.sarathi.core.data.secrets.FileSecretStore
import com.quraeshi.sarathi.core.data.secrets.KeystoreSecretCrypto
import com.quraeshi.sarathi.core.data.secrets.SecretCrypto
import com.quraeshi.sarathi.core.data.secrets.SecretStore
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Qualifier
import javax.inject.Singleton

/** Marks the private directory that holds encrypted secret files. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class SecretDirectory

/** Wires the encrypted provider-key store outside Room and DataStore. */
@Module
@InstallIn(SingletonComponent::class)
abstract class SecretsBindingModule {
    @Binds
    @Singleton
    abstract fun bindSecretStore(implementation: FileSecretStore): SecretStore

    @Binds
    @Singleton
    abstract fun bindSecretCrypto(implementation: KeystoreSecretCrypto): SecretCrypto
}

/** Provides the no-backup secrets directory used by the encrypted secret store. */
@Module
@InstallIn(SingletonComponent::class)
object SecretsDirectoryModule {
    @Provides
    @Singleton
    @SecretDirectory
    fun provideSecretDirectory(
        @ApplicationContext context: Context,
    ): File = File(context.noBackupFilesDir, "secrets")
}
