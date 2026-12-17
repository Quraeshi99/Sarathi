package com.quraeshi.sarathi.core.data.di

import com.quraeshi.sarathi.core.data.secrets.EncryptedCredentialVault
import com.quraeshi.sarathi.core.model.vault.CredentialSecretProvider
import com.quraeshi.sarathi.core.model.vault.CredentialVault
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Binds the encrypted credential vault and its broker-only secret reader. */
@Module
@InstallIn(SingletonComponent::class)
abstract class VaultBindingModule {
    @Binds
    @Singleton
    abstract fun bindCredentialVault(implementation: EncryptedCredentialVault): CredentialVault

    @Binds
    @Singleton
    abstract fun bindCredentialSecretProvider(implementation: EncryptedCredentialVault): CredentialSecretProvider
}
