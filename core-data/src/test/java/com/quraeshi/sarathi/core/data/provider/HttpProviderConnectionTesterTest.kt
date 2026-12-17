package com.quraeshi.sarathi.core.data.provider

import com.quraeshi.sarathi.core.data.repository.ProviderConfig
import com.quraeshi.sarathi.core.data.repository.ProviderConfigRepository
import com.quraeshi.sarathi.core.data.secrets.SecretStore
import com.quraeshi.sarathi.core.model.provider.ConnectionFailure
import com.quraeshi.sarathi.core.model.provider.ProviderRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class HttpProviderConnectionTesterTest {
    private lateinit var server: MockWebServer
    private lateinit var secrets: FakeSecretStore
    private lateinit var config: FakeProviderConfigRepository
    private lateinit var tester: HttpProviderConnectionTester

    @BeforeEach
    fun setUp() {
        server = MockWebServer()
        server.start()
        secrets = FakeSecretStore()
        config = FakeProviderConfigRepository()
        tester =
            HttpProviderConnectionTester(
                secretStore = secrets,
                providerConfig = config,
                client = OkHttpClient(),
                io = Dispatchers.IO,
            )
    }

    @AfterEach
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `a missing key fails before any network request`() {
        val result = runBlocking { tester.test(ProviderRegistry.CUSTOM_OPENAI) }

        assertFalse(result.success)
        assertEquals(ConnectionFailure.MISSING_KEY, result.failure)
    }

    @Test
    fun `an unknown provider is rejected`() {
        val result = runBlocking { tester.test("missing") }

        assertEquals(ConnectionFailure.UNKNOWN, result.failure)
    }

    @Test
    fun `a successful model listing reports latency and sends the key only in the header`() {
        secrets.values[ProviderRegistry.CUSTOM_OPENAI] = "test-key-value"
        config.state.value = ProviderConfig(customEndpoint = server.url("/v1").toString())
        server.enqueue(MockResponse().setResponseCode(200).setBody("{}"))

        val result = runBlocking { tester.test(ProviderRegistry.CUSTOM_OPENAI) }

        assertTrue(result.success)
        assertEquals(null, result.failure)
        val request = server.takeRequest()
        assertEquals("Bearer test-key-value", request.getHeader("Authorization"))
        assertEquals("/v1/models", request.path)
        assertFalse(request.path.orEmpty().contains("test-key-value"))
    }

    @Test
    fun `invalid custom endpoints and localhost policy fail closed`() {
        secrets.values[ProviderRegistry.CUSTOM_OPENAI] = "key"
        config.state.value = ProviderConfig(customEndpoint = "http://example.com/v1")

        val insecure = runBlocking { tester.test(ProviderRegistry.CUSTOM_OPENAI) }
        assertEquals(ConnectionFailure.INVALID_ENDPOINT, insecure.failure)

        config.state.value =
            ProviderConfig(
                customEndpoint = server.url("/v1").toString(),
                allowLocalhostHttp = false,
            )
        val localhostDisabled = runBlocking { tester.test(ProviderRegistry.CUSTOM_OPENAI) }
        assertEquals(ConnectionFailure.INVALID_ENDPOINT, localhostDisabled.failure)
    }

    @Test
    fun `http error codes map to clear failure categories`() {
        secrets.values[ProviderRegistry.CUSTOM_OPENAI] = "key"
        config.state.value = ProviderConfig(customEndpoint = server.url("/v1").toString())

        mapOf(
            401 to ConnectionFailure.UNAUTHORIZED,
            403 to ConnectionFailure.UNAUTHORIZED,
            429 to ConnectionFailure.RATE_LIMITED,
            500 to ConnectionFailure.SERVER_ERROR,
            503 to ConnectionFailure.SERVER_ERROR,
            404 to ConnectionFailure.UNKNOWN,
        ).forEach { (code, expected) ->
            server.enqueue(MockResponse().setResponseCode(code))
            val result = runBlocking { tester.test(ProviderRegistry.CUSTOM_OPENAI) }
            assertFalse(result.success, code.toString())
            assertEquals(expected, result.failure, code.toString())
        }
    }

    @Test
    fun `a server that never answers or is unreachable maps to timeout or network`() {
        secrets.values[ProviderRegistry.CUSTOM_OPENAI] = "key"
        val unreachableUrl = server.url("/v1").toString()
        server.shutdown()
        config.state.value = ProviderConfig(customEndpoint = unreachableUrl)

        val result = runBlocking { tester.test(ProviderRegistry.CUSTOM_OPENAI) }

        assertFalse(result.success)
        assertTrue(
            result.failure == ConnectionFailure.NETWORK || result.failure == ConnectionFailure.TIMEOUT,
            result.failure.toString(),
        )
    }

    private class FakeSecretStore : SecretStore {
        val values = mutableMapOf<String, String>()

        override suspend fun put(
            alias: String,
            secret: String,
        ): Boolean {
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

    private class FakeProviderConfigRepository : ProviderConfigRepository {
        val state = MutableStateFlow(ProviderConfig())

        override val config: Flow<ProviderConfig> = state

        override suspend fun updateEndpoint(
            url: String,
            allowLocalhostHttp: Boolean,
        ) {
            state.value = state.value.copy(customEndpoint = url, allowLocalhostHttp = allowLocalhostHttp)
        }

        override suspend fun recordTest(record: com.quraeshi.sarathi.core.model.provider.ProviderTestRecord) {
            state.value = state.value.copy(tests = state.value.tests + record)
        }
    }
}
