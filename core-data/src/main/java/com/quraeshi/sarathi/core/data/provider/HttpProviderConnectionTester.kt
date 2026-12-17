package com.quraeshi.sarathi.core.data.provider

import com.quraeshi.sarathi.core.data.di.IoDispatcher
import com.quraeshi.sarathi.core.data.repository.ProviderConfigRepository
import com.quraeshi.sarathi.core.data.secrets.SecretStore
import com.quraeshi.sarathi.core.model.provider.ConnectionFailure
import com.quraeshi.sarathi.core.model.provider.ConnectionTestResult
import com.quraeshi.sarathi.core.model.provider.EndpointValidation
import com.quraeshi.sarathi.core.model.provider.ProviderConnectionTester
import com.quraeshi.sarathi.core.model.provider.ProviderRegistry
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.SocketTimeoutException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Checks that a provider key and endpoint answer a model-list request.
 *
 * The key is read from [SecretStore], attached only as an authorization header, and never put in
 * the URL, logs, result object, or error text. The response body is closed without being read.
 */
@Singleton
class HttpProviderConnectionTester
    @Inject
    constructor(
        private val secretStore: SecretStore,
        private val providerConfig: ProviderConfigRepository,
        private val client: OkHttpClient,
        @IoDispatcher private val io: CoroutineDispatcher,
    ) : ProviderConnectionTester {
        @Suppress("ReturnCount")
        override suspend fun test(providerId: String): ConnectionTestResult {
            val descriptor =
                ProviderRegistry.find(providerId)
                    ?: return ConnectionTestResult.failure(ConnectionFailure.UNKNOWN)
            val key = secretStore.get(descriptor.id)
            if (key.isNullOrBlank()) {
                return ConnectionTestResult.failure(ConnectionFailure.MISSING_KEY)
            }
            val config = providerConfig.config.first()
            val baseUrl =
                if (descriptor.allowsCustomEndpoint) {
                    when (
                        val validation =
                            ProviderRegistry.validateEndpoint(
                                raw = config.customEndpoint,
                                allowLocalhostHttp = config.allowLocalhostHttp,
                            )
                    ) {
                        is EndpointValidation.Invalid ->
                            return ConnectionTestResult.failure(ConnectionFailure.INVALID_ENDPOINT)
                        is EndpointValidation.Valid -> validation.url
                    }
                } else {
                    descriptor.baseUrl
                }
            val request =
                Request
                    .Builder()
                    .url("${baseUrl.trimEnd('/')}/models")
                    .header(descriptor.authHeaderName, descriptor.authHeaderPrefix + key)
                    .apply {
                        descriptor.extraHeaders.forEach { (name, value) -> header(name, value) }
                    }.build()
            return withContext(io) {
                val startedAt = System.nanoTime()
                try {
                    client.newCall(request).execute().use { response ->
                        val latency = elapsedMillis(startedAt)
                        classify(response.code, latency)
                    }
                } catch (_: SocketTimeoutException) {
                    ConnectionTestResult.failure(ConnectionFailure.TIMEOUT, elapsedMillis(startedAt))
                } catch (_: IOException) {
                    ConnectionTestResult.failure(ConnectionFailure.NETWORK, elapsedMillis(startedAt))
                } catch (_: RuntimeException) {
                    ConnectionTestResult.failure(ConnectionFailure.UNKNOWN, elapsedMillis(startedAt))
                }
            }
        }

        private fun classify(
            code: Int,
            latencyMs: Long,
        ): ConnectionTestResult =
            when {
                code in HTTP_OK_MIN..HTTP_OK_MAX -> ConnectionTestResult.success(latencyMs)
                code == ConnectionTestResult.HTTP_UNAUTHORIZED ||
                    code == ConnectionTestResult.HTTP_FORBIDDEN ->
                    ConnectionTestResult.failure(ConnectionFailure.UNAUTHORIZED, latencyMs)
                code == ConnectionTestResult.HTTP_RATE_LIMITED ->
                    ConnectionTestResult.failure(ConnectionFailure.RATE_LIMITED, latencyMs)
                code >= ConnectionTestResult.HTTP_SERVER_ERROR ->
                    ConnectionTestResult.failure(ConnectionFailure.SERVER_ERROR, latencyMs)
                else -> ConnectionTestResult.failure(ConnectionFailure.UNKNOWN, latencyMs)
            }

        private fun elapsedMillis(startedAt: Long): Long =
            (System.nanoTime() - startedAt).coerceAtLeast(0L) / NANOS_PER_MILLI

        private companion object {
            const val HTTP_OK_MIN = 200
            const val HTTP_OK_MAX = 299
            const val NANOS_PER_MILLI = 1_000_000L
        }
    }
