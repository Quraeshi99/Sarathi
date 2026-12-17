package com.quraeshi.sarathi.core.data.secrets

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

@OptIn(ExperimentalCoroutinesApi::class)
class FileSecretStoreTest {
    @TempDir
    lateinit var tempDir: File

    private val directory get() = File(tempDir, "secrets")
    private val crypto = FakeAesGcmCrypto()

    private fun store() =
        FileSecretStore(
            directory = directory,
            crypto = crypto,
            io = UnconfinedTestDispatcher(),
        )

    @Test
    fun `stored keys round trip and never appear in plaintext on disk`() =
        runTest {
            val secrets = store()
            val apiKey = "sk-test-1234567890-secret"

            assertTrue(secrets.put("gemini_live", apiKey))

            assertEquals(apiKey, secrets.get("gemini_live"))
            val files = directory.listFiles().orEmpty().filter { it.isFile }
            assertEquals(1, files.size)
            val onDisk = files.single().readBytes().toString(Charsets.ISO_8859_1)
            assertFalse(onDisk.contains(apiKey))
            assertFalse(onDisk.contains("sk-test"))
        }

    @Test
    fun `entries with different aliases stay independent`() =
        runTest {
            val secrets = store()
            secrets.put("gemini_live", "key-one")
            secrets.put("openrouter", "key-two")

            assertEquals("key-one", secrets.get("gemini_live"))
            assertEquals("key-two", secrets.get("openrouter"))
            secrets.delete("gemini_live")
            assertNull(secrets.get("gemini_live"))
            assertEquals("key-two", secrets.get("openrouter"))
        }

    @Test
    fun `blank aliases and blank secrets are rejected without writing files`() =
        runTest {
            val secrets = store()

            assertFalse(secrets.put("", "key"))
            assertFalse(secrets.put("alias", "   "))
            assertFalse(secrets.put("   ", "key"))
            assertTrue(directory.listFiles().isNullOrEmpty())
            assertNull(secrets.get("alias"))
        }

    @Test
    fun `corrupt or truncated files return null and are removed for recovery`() =
        runTest {
            val secrets = store()
            secrets.put("gemini_live", "key-one")
            val file = directory.listFiles().orEmpty().single()
            val corrupted = file.readBytes().copyOfRange(0, 4)
            file.writeBytes(corrupted)

            assertNull(secrets.get("gemini_live"))
            assertFalse(file.exists())

            assertTrue(secrets.put("gemini_live", "key-two"))
            assertEquals("key-two", secrets.get("gemini_live"))
        }

    @Test
    fun `deleteAll removes every stored key`() =
        runTest {
            val secrets = store()
            secrets.put("gemini_live", "key-one")
            secrets.put("openrouter", "key-two")

            secrets.deleteAll()

            assertNull(secrets.get("gemini_live"))
            assertNull(secrets.get("openrouter"))
            assertTrue(directory.listFiles().orEmpty().isEmpty())
        }

    @Test
    fun `rotation re-encrypts every entry with the new key`() =
        runTest {
            val secrets = store()
            secrets.put("gemini_live", "key-one")
            secrets.put("openrouter", "key-two")
            val oldKey = crypto.currentKey

            assertTrue(secrets.rotateKey())

            assertTrue(crypto.currentKey != oldKey)
            assertEquals("key-one", secrets.get("gemini_live"))
            assertEquals("key-two", secrets.get("openrouter"))
            assertNull(
                crypto.decryptWith(
                    oldKey,
                    directory
                        .listFiles()
                        .orEmpty()
                        .first()
                        .readBytes(),
                ),
            )
            assertTrue(crypto.committed)
        }

    @Test
    fun `rotation refuses to start when an entry is unreadable`() =
        runTest {
            val secrets = store()
            secrets.put("gemini_live", "key-one")
            val file = directory.listFiles().orEmpty().single()
            file.writeBytes(byteArrayOf(1, 2, 3))

            assertFalse(secrets.rotateKey())

            assertFalse(crypto.rotated)
            assertEquals(1, directory.listFiles().orEmpty().size)
        }

    @Test
    fun `rotation failure rolls back nothing and keeps entries readable`() =
        runTest {
            val secrets = store()
            secrets.put("gemini_live", "key-one")
            crypto.failNextEncrypt = true

            assertFalse(secrets.rotateKey())

            assertFalse(crypto.committed)
            assertNotNull(secrets.get("gemini_live"))
        }

    /** JVM AES-GCM stand-in for the Android Keystore implementation. */
    private class FakeAesGcmCrypto : SecretCrypto {
        private var key: SecretKey = generate()
        private var previous: SecretKey? = null
        var rotated = false
        var committed = false
        var failNextEncrypt = false

        val currentKey: SecretKey get() = key

        override fun encrypt(plaintext: ByteArray): ByteArray? {
            if (failNextEncrypt) {
                failNextEncrypt = false
                return null
            }
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key)
            return cipher.iv + cipher.doFinal(plaintext)
        }

        override fun decrypt(payload: ByteArray): ByteArray? =
            if (payload.size <= IV_BYTES) {
                null
            } else {
                decryptWith(key, payload) ?: previous?.let { old -> decryptWith(old, payload) }
            }

        fun decryptWith(
            target: SecretKey,
            payload: ByteArray,
        ): ByteArray? =
            runCatching {
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(
                    Cipher.DECRYPT_MODE,
                    target,
                    GCMParameterSpec(TAG_BITS, payload.copyOfRange(0, IV_BYTES)),
                )
                cipher.doFinal(payload.copyOfRange(IV_BYTES, payload.size))
            }.getOrNull()

        override fun rotate(): Boolean {
            previous = key
            key = generate()
            rotated = true
            return true
        }

        override fun commitRotation() {
            previous = null
            committed = true
        }

        private fun generate(): SecretKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()

        private companion object {
            const val IV_BYTES = 12
            const val TAG_BITS = 128
        }
    }
}
