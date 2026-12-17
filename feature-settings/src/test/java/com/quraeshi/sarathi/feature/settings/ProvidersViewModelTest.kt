package com.quraeshi.sarathi.feature.settings

import com.quraeshi.sarathi.core.data.repository.ProviderConfig
import com.quraeshi.sarathi.core.data.repository.ProviderConfigRepository
import com.quraeshi.sarathi.core.data.secrets.SecretStore
import com.quraeshi.sarathi.core.model.provider.ConnectionFailure
import com.quraeshi.sarathi.core.model.provider.ConnectionTestResult
import com.quraeshi.sarathi.core.model.provider.EndpointError
import com.quraeshi.sarathi.core.model.provider.ProviderConnectionTester
import com.quraeshi.sarathi.core.model.provider.ProviderRegistry
import com.quraeshi.sarathi.core.model.provider.ProviderTestRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProvidersViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val secrets = FakeSecrets()
    private val config = FakeProviderConfig()
    private val tester = FakeTester()
    private val now = 9_000L

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = ProvidersViewModel(secrets, config, tester, clock = { now })

    @Test
    fun `initial state shows configured keys, last test and custom endpoint`() =
        runTest(dispatcher) {
            secrets.values[ProviderRegistry.OPENAI] = "stored"
            config.state.value =
                ProviderConfig(
                    customEndpoint = "https://api.example.com/v1",
                    allowLocalhostHttp = false,
                    tests =
                        listOf(
                            ProviderTestRecord(
                                providerId = ProviderRegistry.OPENAI,
                                result = ConnectionTestResult.success(15L),
                                testedAt = 5L,
                            ),
                        ),
                )

            val viewModel = viewModel()
            advanceUntilIdle()
            val state = viewModel.state.value

            assertFalse(state.loading)
            assertEquals("https://api.example.com/v1", state.customEndpoint)
            assertFalse(state.allowLocalhostHttp)
            val openai = state.providers.first { item -> item.descriptor.id == ProviderRegistry.OPENAI }
            val gemini = state.providers.first { item -> item.descriptor.id == ProviderRegistry.GEMINI_LIVE }
            assertTrue(openai.hasKey)
            assertFalse(gemini.hasKey)
            assertEquals(15L, openai.lastTest?.result?.latencyMs)
            assertNull(gemini.lastTest)
        }

    @Test
    fun `saving a key trims it and never puts the secret in ui state`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            advanceUntilIdle()

            viewModel.saveKey(ProviderRegistry.OPENAI, "  secret-value  ")
            advanceUntilIdle()

            assertEquals("secret-value", secrets.values[ProviderRegistry.OPENAI])
            assertEquals(ProvidersNotice.KEY_SAVED, viewModel.state.value.notice)
            assertEquals(ProviderRegistry.OPENAI, viewModel.state.value.savedProviderId)
            assertFalse(
                viewModel.state.value
                    .toString()
                    .contains("secret-value"),
            )
            assertTrue(
                viewModel.state.value.providers
                    .first { it.descriptor.id == ProviderRegistry.OPENAI }
                    .hasKey,
            )

            viewModel.clearNotice()
            assertNull(viewModel.state.value.notice)
            assertNull(viewModel.state.value.savedProviderId)
        }

    @Test
    fun `blank keys and storage failures are reported without writing values`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            advanceUntilIdle()

            viewModel.saveKey(ProviderRegistry.OPENAI, "   ")
            advanceUntilIdle()
            assertEquals(ProvidersNotice.KEY_EMPTY, viewModel.state.value.notice)
            assertTrue(secrets.values.isEmpty())

            secrets.failWrites = true
            viewModel.saveKey(ProviderRegistry.OPENAI, "secret")
            advanceUntilIdle()
            assertEquals(ProvidersNotice.KEY_SAVE_FAILED, viewModel.state.value.notice)
            assertNull(viewModel.state.value.savedProviderId)
        }

    @Test
    fun `deleting a key removes it and updates configured state`() =
        runTest(dispatcher) {
            secrets.values[ProviderRegistry.OPENAI] = "stored"
            val viewModel = viewModel()
            advanceUntilIdle()

            viewModel.deleteKey(ProviderRegistry.OPENAI)
            advanceUntilIdle()

            assertNull(secrets.values[ProviderRegistry.OPENAI])
            assertEquals(ProvidersNotice.KEY_DELETED, viewModel.state.value.notice)
            assertFalse(
                viewModel.state.value.providers
                    .first { it.descriptor.id == ProviderRegistry.OPENAI }
                    .hasKey,
            )
        }

    @Test
    fun `endpoint saving validates https and localhost policy`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            advanceUntilIdle()

            viewModel.saveEndpoint("http://api.example.com/v1", allowLocalhostHttp = true)
            advanceUntilIdle()
            assertEquals(EndpointError.INSECURE_SCHEME, viewModel.state.value.endpointError)
            assertFalse(viewModel.state.value.endpointSaved)
            assertEquals("", config.state.value.customEndpoint)

            viewModel.saveEndpoint("http://localhost:11434/v1/", allowLocalhostHttp = true)
            advanceUntilIdle()
            assertNull(viewModel.state.value.endpointError)
            assertTrue(viewModel.state.value.endpointSaved)
            assertEquals("http://localhost:11434/v1", config.state.value.customEndpoint)

            viewModel.saveEndpoint("https://user:pass@example.com/v1", allowLocalhostHttp = true)
            advanceUntilIdle()
            assertEquals(EndpointError.USER_INFO_NOT_ALLOWED, viewModel.state.value.endpointError)
        }

    @Test
    fun `connection tests record results and clear the testing flag`() =
        runTest(dispatcher) {
            tester.results[ProviderRegistry.OPENAI] =
                ConnectionTestResult.failure(ConnectionFailure.UNAUTHORIZED, 20L)
            val viewModel = viewModel()
            advanceUntilIdle()

            viewModel.test(ProviderRegistry.OPENAI)
            advanceUntilIdle()

            assertEquals(1, tester.calls)
            val record = config.state.value.testFor(ProviderRegistry.OPENAI)
            assertEquals(now, record?.testedAt)
            assertEquals(ConnectionFailure.UNAUTHORIZED, record?.result?.failure)
            val item =
                viewModel.state.value.providers
                    .first { it.descriptor.id == ProviderRegistry.OPENAI }
            assertFalse(item.testing)
            assertEquals(ConnectionFailure.UNAUTHORIZED, item.lastTest?.result?.failure)
        }

    private class FakeSecrets : SecretStore {
        val values = mutableMapOf<String, String>()
        var failWrites = false

        override suspend fun put(
            alias: String,
            secret: String,
        ): Boolean {
            if (failWrites) {
                return false
            }
            values[alias] = secret
            return true
        }

        override suspend fun get(alias: String): String? = values[alias]

        override suspend fun delete(alias: String) {
            values.remove(alias)
        }

        override suspend fun deleteAll() {
            values.clear()
        }

        override suspend fun rotateKey(): Boolean = true
    }

    private class FakeProviderConfig : ProviderConfigRepository {
        val state = MutableStateFlow(ProviderConfig())

        override val config: Flow<ProviderConfig> = state

        override suspend fun updateEndpoint(
            url: String,
            allowLocalhostHttp: Boolean,
        ) {
            state.value = state.value.copy(customEndpoint = url, allowLocalhostHttp = allowLocalhostHttp)
        }

        override suspend fun recordTest(record: ProviderTestRecord) {
            state.value =
                state.value.copy(
                    tests = listOf(record) + state.value.tests.filterNot { it.providerId == record.providerId },
                )
        }
    }

    private class FakeTester : ProviderConnectionTester {
        val results = mutableMapOf<String, ConnectionTestResult>()
        var calls = 0

        override suspend fun test(providerId: String): ConnectionTestResult {
            calls += 1
            return results[providerId] ?: ConnectionTestResult.failure(ConnectionFailure.MISSING_KEY)
        }
    }
}
