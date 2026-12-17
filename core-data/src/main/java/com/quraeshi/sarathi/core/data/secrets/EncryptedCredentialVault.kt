package com.quraeshi.sarathi.core.data.secrets

import com.quraeshi.sarathi.core.data.di.IoDispatcher
import com.quraeshi.sarathi.core.data.di.SecretDirectory
import com.quraeshi.sarathi.core.model.vault.CredentialEntry
import com.quraeshi.sarathi.core.model.vault.CredentialError
import com.quraeshi.sarathi.core.model.vault.CredentialPolicy
import com.quraeshi.sarathi.core.model.vault.CredentialSecret
import com.quraeshi.sarathi.core.model.vault.CredentialSecretProvider
import com.quraeshi.sarathi.core.model.vault.CredentialTargetType
import com.quraeshi.sarathi.core.model.vault.CredentialVault
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single encrypted vault file, separate from Room, DataStore, settings, and exports.
 *
 * The whole payload (metadata and secrets together) is encrypted with the Keystore-backed
 * [SecretCrypto]; writes are atomic and a corrupt or undecryptable file is discarded so the vault
 * fails closed to empty rather than exposing partial data.
 */
@Singleton
class EncryptedCredentialVault
    @Inject
    constructor(
        @SecretDirectory private val directory: File,
        private val crypto: SecretCrypto,
        @IoDispatcher private val io: CoroutineDispatcher,
    ) : CredentialVault,
        CredentialSecretProvider {
        private val file: File
            get() = File(directory, VAULT_FILE_NAME)

        override suspend fun list(): List<CredentialEntry> = withContext(io) { readItems().map { item -> item.entry } }

        override suspend fun secretFor(entryId: String): CredentialSecret? =
            withContext(io) { readItems().firstOrNull { item -> item.entry.id == entryId }?.secret }

        @Suppress("ReturnCount")
        override suspend fun save(
            entry: CredentialEntry,
            secret: CredentialSecret,
        ): CredentialError? =
            withContext(io) {
                CredentialPolicy.validateEntry(entry)?.let { error -> return@withContext error }
                CredentialPolicy.validateSecret(secret)?.let { error -> return@withContext error }
                val items = readItems()
                val exists = items.any { item -> item.entry.id == entry.id }
                if (!exists && items.size >= CredentialPolicy.MAX_ENTRIES) {
                    return@withContext CredentialError.TOO_MANY_ENTRIES
                }
                val normalized = normalize(entry)
                val updated =
                    items.filterNot { item -> item.entry.id == normalized.id } +
                        VaultItem(entry = normalized, secret = secret)
                if (writeItems(updated)) null else CredentialError.STORAGE_FAILURE
            }

        override suspend fun remove(id: String) {
            withContext(io) {
                val items = readItems()
                val remaining = items.filterNot { item -> item.entry.id == id }
                if (remaining.size != items.size) {
                    writeItems(remaining)
                }
            }
        }

        override suspend fun clear() {
            withContext(io) {
                runCatching { file.delete() }
            }
        }

        private fun normalize(entry: CredentialEntry): CredentialEntry =
            when (entry.targetType) {
                CredentialTargetType.APP -> entry.copy(label = entry.label.trim(), target = entry.target.trim())
                CredentialTargetType.WEBSITE ->
                    entry.copy(
                        label = entry.label.trim(),
                        target = CredentialPolicy.normalizedDomain(entry.target) ?: entry.target.trim(),
                    )
            }

        @Suppress("ReturnCount")
        private fun readItems(): List<VaultItem> {
            val vaultFile = file
            if (!vaultFile.isFile) {
                return emptyList()
            }
            val plain = runCatching { crypto.decrypt(vaultFile.readBytes()) }.getOrNull()
            val parsed =
                plain?.let { bytes ->
                    runCatching { JSON.decodeFromString<VaultFile>(String(bytes, Charsets.UTF_8)) }.getOrNull()
                }
            if (parsed == null || parsed.version != VAULT_VERSION) {
                runCatching { vaultFile.delete() }
                return emptyList()
            }
            return parsed.items.filter { item -> CredentialPolicy.validateEntry(item.entry) == null }
        }

        private fun writeItems(items: List<VaultItem>): Boolean =
            runCatching {
                directory.mkdirs()
                val plain = JSON.encodeToString(VaultFile(items = items)).toByteArray(Charsets.UTF_8)
                val encrypted = crypto.encrypt(plain) ?: return false
                val target = file
                val temp = File(directory, "$VAULT_FILE_NAME.tmp")
                FileOutputStream(temp).use { stream ->
                    stream.write(encrypted)
                    stream.fd.sync()
                }
                Files.move(
                    temp.toPath(),
                    target.toPath(),
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING,
                )
                true
            }.getOrDefault(false)

        private companion object {
            const val VAULT_FILE_NAME = "vault.dat"
            const val VAULT_VERSION = 1
            val JSON =
                Json {
                    ignoreUnknownKeys = true
                    encodeDefaults = true
                }
        }
    }

@Serializable
private data class VaultFile(
    val version: Int = 1,
    val items: List<VaultItem> = emptyList(),
)

@Serializable
private data class VaultItem(
    val entry: CredentialEntry,
    val secret: CredentialSecret,
)
