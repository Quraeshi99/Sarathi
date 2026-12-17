package com.quraeshi.sarathi.core.data.secrets

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.quraeshi.sarathi.core.data.di.IoDispatcher
import com.quraeshi.sarathi.core.data.di.SecretDirectory
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Encrypted storage for provider API keys.
 *
 * Entries live in their own files outside Room, DataStore and the local export, encrypted with a
 * key that never leaves Android Keystore. Values are addressed by provider identifier and never
 * exposed to UI state or logs.
 */
interface SecretStore {
    /** Encrypts and stores [secret] under [alias]; returns false for blank input or a write failure. */
    suspend fun put(
        alias: String,
        secret: String,
    ): Boolean

    /** Decrypts the value for [alias], or returns null when missing, corrupt, or unreadable. */
    suspend fun get(alias: String): String?

    /** Removes one entry; missing entries are ignored. */
    suspend fun delete(alias: String)

    /** Removes every stored key. */
    suspend fun deleteAll()

    /** Re-encrypts every entry with a freshly generated Keystore key. */
    suspend fun rotateKey(): Boolean
}

/** Performs authenticated encryption; split from the file store so JVM tests can inject a fake. */
interface SecretCrypto {
    fun encrypt(plaintext: ByteArray): ByteArray?

    fun decrypt(payload: ByteArray): ByteArray?

    /** Starts a new key generation that can still decrypt old payloads until [commitRotation]. */
    fun rotate(): Boolean

    /** Deletes superseded keys once every payload has been re-encrypted. */
    fun commitRotation()
}

/** File-backed secret store with atomic writes, corruption cleanup, and key rotation. */
@Singleton
class FileSecretStore
    @Inject
    constructor(
        @SecretDirectory private val directory: File,
        private val crypto: SecretCrypto,
        @IoDispatcher private val io: CoroutineDispatcher,
    ) : SecretStore {
        override suspend fun put(
            alias: String,
            secret: String,
        ): Boolean =
            withContext(io) {
                if (alias.isBlank() || secret.isBlank()) {
                    return@withContext false
                }
                val encrypted = crypto.encrypt(secret.toByteArray(Charsets.UTF_8)) ?: return@withContext false
                runCatching {
                    directory.mkdirs()
                    val target = fileFor(alias)
                    val temp = File(directory, "${target.name}.tmp")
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
            }

        override suspend fun get(alias: String): String? =
            withContext(io) {
                if (alias.isBlank()) {
                    return@withContext null
                }
                val file = fileFor(alias)
                if (!file.isFile) {
                    return@withContext null
                }
                val plain = runCatching { crypto.decrypt(file.readBytes()) }.getOrNull()
                if (plain == null) {
                    runCatching { file.delete() }
                    null
                } else {
                    String(plain, Charsets.UTF_8)
                }
            }

        override suspend fun delete(alias: String) {
            withContext(io) {
                if (alias.isNotBlank()) {
                    runCatching { fileFor(alias).delete() }
                }
            }
        }

        override suspend fun deleteAll() {
            withContext(io) {
                runCatching {
                    directory.listFiles()?.forEach { file -> file.delete() }
                }
            }
        }

        @Suppress("ReturnCount")
        override suspend fun rotateKey(): Boolean =
            withContext(io) {
                val files = directory.listFiles { file -> file.isFile && file.name.endsWith(SUFFIX) }.orEmpty()
                val plaintexts =
                    files.associateWith { file ->
                        runCatching { crypto.decrypt(file.readBytes()) }.getOrNull()
                    }
                if (plaintexts.values.any { value -> value == null }) {
                    return@withContext false
                }
                if (!crypto.rotate()) {
                    return@withContext false
                }
                val rewritten =
                    plaintexts.all { (file, value) ->
                        val encrypted = crypto.encrypt(value ?: return@all false) ?: return@all false
                        runCatching {
                            val temp = File(directory, "${file.name}.tmp")
                            FileOutputStream(temp).use { stream ->
                                stream.write(encrypted)
                                stream.fd.sync()
                            }
                            Files.move(
                                temp.toPath(),
                                file.toPath(),
                                StandardCopyOption.ATOMIC_MOVE,
                                StandardCopyOption.REPLACE_EXISTING,
                            )
                            true
                        }.getOrDefault(false)
                    }
                if (rewritten) {
                    crypto.commitRotation()
                }
                rewritten
            }

        private fun fileFor(alias: String): File {
            val digest =
                MessageDigest
                    .getInstance("SHA-256")
                    .digest(alias.toByteArray(Charsets.UTF_8))
                    .joinToString("") { byte -> "%02x".format(byte) }
            return File(directory, digest + SUFFIX)
        }

        private companion object {
            const val SUFFIX = ".secret"
        }
    }

/** Android Keystore implementation of [SecretCrypto] using AES-256-GCM with versioned keys. */
@Singleton
class KeystoreSecretCrypto
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : SecretCrypto {
        private val keyStore: KeyStore by lazy {
            KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        }
        private val versionFile: File by lazy { File(context.noBackupFilesDir, "secrets/key.version") }

        private fun currentVersion(): Int {
            if (!versionFile.isFile) {
                return 1
            }
            val bytes = runCatching { versionFile.readBytes() }.getOrNull() ?: return 1
            if (bytes.size < VERSION_BYTES) {
                return 1
            }
            val version = ((bytes[0].toInt() and BYTE_MASK) shl BITS_PER_BYTE) or (bytes[1].toInt() and BYTE_MASK)
            return if (version < 1) 1 else version
        }

        private fun writeVersion(version: Int) {
            versionFile.parentFile?.mkdirs()
            versionFile.writeBytes(
                byteArrayOf(
                    ((version ushr BITS_PER_BYTE) and BYTE_MASK).toByte(),
                    (
                        version and
                            BYTE_MASK
                    ).toByte(),
                ),
            )
        }

        private fun aliasFor(version: Int): String = "$KEY_ALIAS_PREFIX$version"

        private fun ensureKey(version: Int) {
            val alias = aliasFor(version)
            if (keyStore.containsAlias(alias)) {
                return
            }
            val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            generator.init(
                KeyGenParameterSpec
                    .Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(KEY_BITS)
                    .setRandomizedEncryptionRequired(true)
                    .build(),
            )
            generator.generateKey()
        }

        @Suppress("ReturnCount")
        override fun encrypt(plaintext: ByteArray): ByteArray? =
            runCatching {
                val version = currentVersion()
                ensureKey(version)
                val key = keyStore.getKey(aliasFor(version), null) as? SecretKey ?: return null
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(Cipher.ENCRYPT_MODE, key)
                val ciphertext = cipher.doFinal(plaintext)
                val header =
                    byteArrayOf(((version ushr BITS_PER_BYTE) and BYTE_MASK).toByte(), (version and BYTE_MASK).toByte())
                header + cipher.iv + ciphertext
            }.getOrNull()

        @Suppress("ReturnCount")
        override fun decrypt(payload: ByteArray): ByteArray? =
            runCatching {
                if (payload.size <= VERSION_BYTES + IV_BYTES) {
                    return null
                }
                val version =
                    ((payload[0].toInt() and BYTE_MASK) shl BITS_PER_BYTE) or (payload[1].toInt() and BYTE_MASK)
                val alias = aliasFor(version)
                if (!keyStore.containsAlias(alias)) {
                    return null
                }
                val key = keyStore.getKey(alias, null) as? SecretKey ?: return null
                val iv = payload.copyOfRange(VERSION_BYTES, VERSION_BYTES + IV_BYTES)
                val ciphertext = payload.copyOfRange(VERSION_BYTES + IV_BYTES, payload.size)
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
                cipher.doFinal(ciphertext)
            }.getOrNull()

        override fun rotate(): Boolean =
            runCatching {
                val next = currentVersion() + 1
                ensureKey(next)
                if (!keyStore.containsAlias(aliasFor(next))) {
                    return false
                }
                writeVersion(next)
                true
            }.getOrDefault(false)

        override fun commitRotation() {
            runCatching {
                val current = currentVersion()
                keyStore.aliases().toList().forEach { alias ->
                    val version = alias.removePrefix(KEY_ALIAS_PREFIX).toIntOrNull() ?: return@forEach
                    if (alias.startsWith(KEY_ALIAS_PREFIX) && version < current) {
                        keyStore.deleteEntry(alias)
                    }
                }
            }
        }

        private companion object {
            const val ANDROID_KEYSTORE = "AndroidKeyStore"
            const val KEY_ALIAS_PREFIX = "sarathi.secret.v"
            const val TRANSFORMATION = "AES/GCM/NoPadding"
            const val KEY_BITS = 256
            const val VERSION_BYTES = 2
            const val IV_BYTES = 12
            const val TAG_BITS = 128
            const val BYTE_MASK = 0xFF
            const val BITS_PER_BYTE = 8
        }
    }
