package com.quraeshi.sarathi.feature.settings

import com.quraeshi.sarathi.core.model.vault.CredentialEntry
import com.quraeshi.sarathi.core.model.vault.CredentialError
import com.quraeshi.sarathi.core.model.vault.CredentialSecret
import com.quraeshi.sarathi.core.model.vault.CredentialTargetType
import com.quraeshi.sarathi.core.model.vault.CredentialVault
import com.quraeshi.sarathi.core.model.vault.VaultAuthState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VaultViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val vault = FakeVault()
    private val clock = { 1_000L }

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = VaultViewModel(vault, clock = clock)

    @Test
    fun `vault starts locked and loading records after unlock`() =
        runTest(dispatcher) {
            vault.entries[1L] =
                Stored(
                    CredentialEntry("z", "Zeta", CredentialTargetType.APP, "com.example.z"),
                    CredentialSecret("u", "p"),
                )
            vault.entries[2L] =
                Stored(
                    CredentialEntry("a", "Alpha", CredentialTargetType.WEBSITE, "example.com"),
                    CredentialSecret("u", "p"),
                )
            val viewModel = viewModel()
            advanceUntilIdle()

            assertTrue(viewModel.state.value.locked)
            assertTrue(
                viewModel.state.value.entries
                    .isEmpty(),
            )

            viewModel.onUnlocked()
            advanceUntilIdle()

            assertFalse(viewModel.state.value.locked)
            assertEquals(
                listOf("Alpha", "Zeta"),
                viewModel.state.value.entries
                    .map { entry -> entry.label },
            )

            viewModel.lock()
            assertTrue(viewModel.state.value.locked)
            assertTrue(
                viewModel.state.value.entries
                    .isEmpty(),
            )
        }

    @Test
    fun `saving validates entries and secrets without putting them in state`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            viewModel.onUnlocked()
            advanceUntilIdle()

            viewModel.saveEntry(
                null,
                "  Bank  ",
                CredentialTargetType.APP,
                "com.example.bank",
                "user-secret",
                "pass-secret",
            )
            advanceUntilIdle()
            val stored = vault.entries.values.single()
            assertEquals("Bank", stored.entry.label)
            assertEquals(CredentialSecret("user-secret", "pass-secret"), stored.secret)
            assertEquals(VaultNotice.SAVED, viewModel.state.value.notice)
            assertFalse(
                viewModel.state.value
                    .toString()
                    .contains("pass-secret"),
            )
            assertFalse(
                viewModel.state.value
                    .toString()
                    .contains("user-secret"),
            )
            assertTrue(stored.entry.id.isNotBlank())

            viewModel.saveEntry(null, "Bad", CredentialTargetType.WEBSITE, "https://example.com", "u", "p")
            advanceUntilIdle()
            assertEquals(VaultNotice.INVALID_ENTRY, viewModel.state.value.notice)

            viewModel.saveEntry(null, "No secret", CredentialTargetType.APP, "com.example.app", " ", " ")
            advanceUntilIdle()
            assertEquals(VaultNotice.INVALID_SECRET, viewModel.state.value.notice)

            vault.saveError = CredentialError.STORAGE_FAILURE
            viewModel.saveEntry(null, "Fails", CredentialTargetType.APP, "com.example.fail", "u", "p")
            advanceUntilIdle()
            assertEquals(VaultNotice.STORAGE_FAILED, viewModel.state.value.notice)
        }

    @Test
    fun `editing reuses the existing id and replaces the stored secret`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            viewModel.onUnlocked()
            viewModel.saveEntry(null, "Bank", CredentialTargetType.APP, "com.example.bank", "old", "old-pass")
            advanceUntilIdle()
            val id =
                vault.entries.values
                    .single()
                    .entry.id

            viewModel.saveEntry(id, "Bank renamed", CredentialTargetType.APP, "com.example.bank", "new", "new-pass")
            advanceUntilIdle()

            assertEquals(1, vault.entries.size)
            val stored = vault.entries.values.single()
            assertEquals(id, stored.entry.id)
            assertEquals("Bank renamed", stored.entry.label)
            assertEquals("new-pass", stored.secret.password)
        }

    @Test
    fun `delete and clear all require confirmation`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            viewModel.onUnlocked()
            viewModel.saveEntry(null, "Bank", CredentialTargetType.APP, "com.example.bank", "u", "p")
            advanceUntilIdle()
            val id =
                vault.entries.values
                    .single()
                    .entry.id

            viewModel.requestDelete(id)
            viewModel.cancelDelete()
            advanceUntilIdle()
            assertEquals(1, vault.entries.size)

            viewModel.requestDelete(id)
            viewModel.confirmDelete()
            advanceUntilIdle()
            assertTrue(vault.entries.isEmpty())
            assertEquals(VaultNotice.REMOVED, viewModel.state.value.notice)

            viewModel.saveEntry(null, "Mail", CredentialTargetType.APP, "com.example.mail", "u", "p")
            advanceUntilIdle()
            viewModel.requestClearAll()
            assertTrue(viewModel.state.value.confirmClearAll)
            viewModel.cancelClearAll()
            advanceUntilIdle()
            assertEquals(1, vault.entries.size)

            viewModel.requestClearAll()
            viewModel.confirmClearAll()
            advanceUntilIdle()
            assertTrue(vault.entries.isEmpty())
            assertEquals(VaultNotice.CLEARED, viewModel.state.value.notice)
        }

    @Test
    fun `authentication failures lock out and permanent lockout is respected`() =
        runTest(dispatcher) {
            val viewModel = viewModel()

            repeat(5) { viewModel.onAuthFailure() }
            assertEquals(VaultAuthState.LOCKED_OUT, viewModel.state.value.authState)
            assertEquals(30, viewModel.state.value.lockoutRemainingSeconds)

            viewModel.refreshLockout(now = clock() + 30_000L)
            assertEquals(VaultAuthState.ALLOWED, viewModel.state.value.authState)

            viewModel.onSystemLockout(permanent = false)
            assertEquals(VaultAuthState.LOCKED_OUT, viewModel.state.value.authState)
            viewModel.onSystemLockout(permanent = true)
            assertEquals(VaultAuthState.PERMANENTLY_LOCKED, viewModel.state.value.authState)

            viewModel.onUnlocked()
            assertEquals(VaultAuthState.ALLOWED, viewModel.state.value.authState)
            assertNotNull(viewModel.state.value.entries)
        }

    private data class Stored(
        val entry: CredentialEntry,
        val secret: CredentialSecret,
    )

    private class FakeVault : CredentialVault {
        val entries = linkedMapOf<Long, Stored>()
        var saveError: CredentialError? = null
        private var nextId = 1L

        override suspend fun list(): List<CredentialEntry> = entries.values.map { stored -> stored.entry }

        override suspend fun save(
            entry: CredentialEntry,
            secret: CredentialSecret,
        ): CredentialError? {
            saveError?.let { error -> return error }
            val existing = entries.entries.firstOrNull { (_, stored) -> stored.entry.id == entry.id }
            val key = existing?.key ?: nextId++
            entries[key] = Stored(entry, secret)
            return null
        }

        override suspend fun remove(id: String) {
            entries.entries.removeAll { (_, stored) -> stored.entry.id == id }
        }

        override suspend fun clear() {
            entries.clear()
        }
    }
}
