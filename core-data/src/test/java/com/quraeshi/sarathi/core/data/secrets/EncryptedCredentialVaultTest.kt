package com.quraeshi.sarathi.core.data.secrets

import com.quraeshi.sarathi.core.model.vault.CredentialEntry
import com.quraeshi.sarathi.core.model.vault.CredentialError
import com.quraeshi.sarathi.core.model.vault.CredentialSecret
import com.quraeshi.sarathi.core.model.vault.CredentialTargetType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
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
class EncryptedCredentialVaultTest {
    @TempDir
    lateinit var tempDir: File

    private val directory get() = File(tempDir, "secrets")
    private val crypto = FakeVaultCrypto()

    private fun vault() =
        EncryptedCredentialVault(
            directory = directory,
            crypto = crypto,
            io = UnconfinedTestDispatcher(),
        )

    private fun appEntry(
        id: String = "bank",
        target: String = "com.example.bank",
    ) = CredentialEntry(id = id, label = "Bank", targetType = CredentialTargetType.APP, target = target)

    @Test
    fun `entries round trip and secrets never appear in plaintext on disk`() =
        runTest {
            val vault = vault()
            val secret = CredentialSecret("username-123", "password-456")

            assertNull(vault.save(appEntry(), secret))

            assertEquals(listOf(appEntry()), vault.list())
            assertEquals(secret, vault.secretFor("bank"))
            val file = File(directory, "vault.dat")
            assertTrue(file.isFile)
            val onDisk = file.readBytes().toString(Charsets.ISO_8859_1)
            assertFalse(onDisk.contains("password-456"))
            assertFalse(onDisk.contains("username-123"))
            assertFalse(onDisk.contains("Bank"))
        }

    @Test
    fun `website targets are normalized and duplicates replace instead of duplicating`() =
        runTest {
            val vault = vault()
            val site =
                CredentialEntry(
                    id = "shop",
                    label = "Shop",
                    targetType = CredentialTargetType.WEBSITE,
                    target = "WWW.Example.com",
                )

            assertNull(vault.save(site, CredentialSecret("first", "one")))
            assertNull(vault.save(site.copy(label = "Renamed"), CredentialSecret("second", "two")))

            val entries = vault.list()
            assertEquals(1, entries.size)
            assertEquals("example.com", entries.single().target)
            assertEquals("Renamed", entries.single().label)
            assertEquals(CredentialSecret("second", "two"), vault.secretFor("shop"))
        }

    @Test
    fun `invalid entries and blank secrets are rejected without creating a file`() =
        runTest {
            val vault = vault()

            assertEquals(
                CredentialError.INVALID_TARGET,
                vault.save(appEntry(target = "not a package"), CredentialSecret("u", "p")),
            )
            assertEquals(
                CredentialError.EMPTY_SECRET,
                vault.save(appEntry(), CredentialSecret("", "")),
            )
            assertTrue(directory.listFiles().isNullOrEmpty())
            assertTrue(vault.list().isEmpty())
        }

    @Test
    fun `remove and clear delete stored entries`() =
        runTest {
            val vault = vault()
            vault.save(appEntry(), CredentialSecret("u", "p"))
            vault.save(appEntry(id = "mail", target = "com.example.mail"), CredentialSecret("u2", "p2"))

            vault.remove("bank")
            assertEquals(listOf("mail"), vault.list().map { entry -> entry.id })
            assertNull(vault.secretFor("bank"))

            vault.clear()
            assertTrue(vault.list().isEmpty())
            assertNull(vault.secretFor("mail"))
            assertFalse(File(directory, "vault.dat").exists())
        }

    @Test
    fun `corrupt vault files fail closed to empty and recover on the next save`() =
        runTest {
            val vault = vault()
            vault.save(appEntry(), CredentialSecret("u", "p"))
            val file = File(directory, "vault.dat")
            file.writeBytes(byteArrayOf(1, 2, 3, 4, 5))

            assertTrue(vault.list().isEmpty())
            assertNull(vault.secretFor("bank"))
            assertFalse(file.exists())

            assertNull(vault.save(appEntry(), CredentialSecret("u2", "p2")))
            assertEquals(CredentialSecret("u2", "p2"), vault.secretFor("bank"))
        }

    @Test
    fun `metadata list never contains secret values`() =
        runTest {
            val vault = vault()
            vault.save(appEntry(), CredentialSecret("user-x", "pass-y"))

            val list = vault.list()
            assertEquals(1, list.size)
            assertFalse(list.toString().contains("user-x"))
            assertFalse(list.toString().contains("pass-y"))
        }

    private class FakeVaultCrypto : SecretCrypto {
        private val key: SecretKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()

        override fun encrypt(plaintext: ByteArray): ByteArray? =
            runCatching {
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.ENCRYPT_MODE, key)
                cipher.iv + cipher.doFinal(plaintext)
            }.getOrNull()

        override fun decrypt(payload: ByteArray): ByteArray? =
            runCatching {
                if (payload.size <= IV_BYTES) {
                    return null
                }
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(
                    Cipher.DECRYPT_MODE,
                    key,
                    GCMParameterSpec(TAG_BITS, payload.copyOfRange(0, IV_BYTES)),
                )
                cipher.doFinal(payload.copyOfRange(IV_BYTES, payload.size))
            }.getOrNull()

        override fun rotate(): Boolean = true

        override fun commitRotation() = Unit

        private companion object {
            const val IV_BYTES = 12
            const val TAG_BITS = 128
        }
    }
}
