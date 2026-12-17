package com.quraeshi.sarathi.core.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.quraeshi.sarathi.core.model.provider.ConnectionFailure
import com.quraeshi.sarathi.core.model.provider.ConnectionTestResult
import com.quraeshi.sarathi.core.model.provider.ProviderTestRecord
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.nio.file.Path

class ProviderConfigRepositoryTest {
    @TempDir
    lateinit var tempDir: Path

    private lateinit var scope: CoroutineScope
    private lateinit var repository: DataStoreProviderConfigRepository

    @BeforeEach
    fun setUp() {
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        repository =
            DataStoreProviderConfigRepository(createDataStore(tempDir.resolve("provider.preferences_pb").toFile()))
    }

    @AfterEach
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun `defaults are empty and localhost http is allowed`() {
        val config = readConfig()

        assertEquals("", config.customEndpoint)
        assertTrue(config.allowLocalhostHttp)
        assertTrue(config.tests.isEmpty())
    }

    @Test
    fun `endpoint update trims and bounds input and stores localhost preference`() {
        runBlocking {
            repository.updateEndpoint("  " + "a".repeat(600), allowLocalhostHttp = false)
        }

        val config = readConfig()
        assertEquals(500, config.customEndpoint.length)
        assertTrue(config.customEndpoint.startsWith("a"))
        assertFalse(config.allowLocalhostHttp)
    }

    @Test
    fun `test results are replaced per provider and bounded`() {
        runBlocking {
            repository.recordTest(record("custom", success = true, failure = null, testedAt = 10L))
            repository.recordTest(
                record("custom", success = false, failure = ConnectionFailure.NETWORK, testedAt = 20L),
            )
            (1..10).forEach { index ->
                repository.recordTest(
                    record("provider-$index", success = true, failure = null, testedAt = index.toLong()),
                )
            }
        }

        val config = readConfig()
        val custom = config.testFor("custom")
        assertEquals(20L, custom?.testedAt)
        assertFalse(custom?.result?.success ?: true)
        assertEquals(ConnectionFailure.NETWORK, custom?.result?.failure)
        assertEquals(11, config.tests.size)
        assertNull(config.testFor("missing"))
    }

    private fun record(
        id: String,
        success: Boolean,
        failure: ConnectionFailure?,
        testedAt: Long,
    ) = ProviderTestRecord(
        providerId = id,
        result = ConnectionTestResult(success, latencyMs = 12L, failure = failure),
        testedAt = testedAt,
    )

    private fun readConfig(): ProviderConfig =
        runBlocking {
            withTimeout(READ_TIMEOUT_MS) { repository.config.first() }
        }

    private fun createDataStore(file: File): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(
            scope = scope,
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
            produceFile = { file },
        )

    private companion object {
        const val READ_TIMEOUT_MS = 5_000L
    }
}
