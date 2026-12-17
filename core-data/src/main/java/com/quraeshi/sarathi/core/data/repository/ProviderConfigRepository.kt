package com.quraeshi.sarathi.core.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.quraeshi.sarathi.core.data.di.ProviderDataStore
import com.quraeshi.sarathi.core.model.provider.ConnectionFailure
import com.quraeshi.sarathi.core.model.provider.ConnectionTestResult
import com.quraeshi.sarathi.core.model.provider.ProviderTestRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/** Provider configuration that is not a secret: custom endpoint and last test results. */
data class ProviderConfig(
    val customEndpoint: String = "",
    val allowLocalhostHttp: Boolean = true,
    val tests: List<ProviderTestRecord> = emptyList(),
) {
    fun testFor(providerId: String): ProviderTestRecord? =
        tests.firstOrNull { record -> record.providerId == providerId }
}

/** Local persistence for provider endpoints and connection-test history. */
interface ProviderConfigRepository {
    val config: Flow<ProviderConfig>

    suspend fun updateEndpoint(
        url: String,
        allowLocalhostHttp: Boolean,
    )

    suspend fun recordTest(record: ProviderTestRecord)
}

/** DataStore-backed [ProviderConfigRepository]; API keys never pass through here. */
@Singleton
class DataStoreProviderConfigRepository
    @Inject
    constructor(
        @ProviderDataStore private val dataStore: DataStore<Preferences>,
    ) : ProviderConfigRepository {
        override val config: Flow<ProviderConfig> =
            dataStore.data
                .catch { throwable ->
                    if (throwable is IOException) {
                        emit(emptyPreferences())
                    } else {
                        throw throwable
                    }
                }.map { preferences -> preferences.toProviderConfig() }

        override suspend fun updateEndpoint(
            url: String,
            allowLocalhostHttp: Boolean,
        ) {
            dataStore.edit { preferences ->
                preferences[Keys.CUSTOM_ENDPOINT] = url.trim().take(MAX_ENDPOINT_CHARS)
                preferences[Keys.ALLOW_LOCALHOST] = allowLocalhostHttp
            }
        }

        override suspend fun recordTest(record: ProviderTestRecord) {
            dataStore.edit { preferences ->
                val current = preferences[Keys.TEST_RESULTS].parseTests()
                val updated =
                    (listOf(record) + current.filterNot { existing -> existing.providerId == record.providerId })
                        .take(MAX_TEST_RECORDS)
                preferences[Keys.TEST_RESULTS] = updated.encodeTests()
            }
        }

        private fun Preferences.toProviderConfig(): ProviderConfig =
            ProviderConfig(
                customEndpoint = this[Keys.CUSTOM_ENDPOINT].orEmpty(),
                allowLocalhostHttp = this[Keys.ALLOW_LOCALHOST] ?: true,
                tests = this[Keys.TEST_RESULTS].parseTests(),
            )

        private fun String?.parseTests(): List<ProviderTestRecord> =
            orEmpty()
                .lineSequence()
                .mapNotNull { line -> line.toTestRecord() }
                .distinctBy { record -> record.providerId }
                .toList()

        @Suppress("ReturnCount")
        private fun String.toTestRecord(): ProviderTestRecord? {
            val parts = split(SEPARATOR)
            if (parts.size != TEST_FIELD_COUNT) {
                return null
            }
            val providerId = parts[0].takeIf { value -> value.isNotBlank() } ?: return null
            val success = parts[1].toBooleanStrictOrNull() ?: return null
            val failure =
                parts[2].takeIf { value -> value != NO_FAILURE }?.let { name ->
                    runCatching { ConnectionFailure.valueOf(name) }.getOrNull()
                }
            if (parts[2] != NO_FAILURE && failure == null) {
                return null
            }
            val latency = parts[3].toLongOrNull()?.takeIf { value -> value >= 0L } ?: return null
            val testedAt = parts[4].toLongOrNull() ?: return null
            return ProviderTestRecord(
                providerId = providerId,
                result = ConnectionTestResult(success, latency, failure),
                testedAt = testedAt,
            )
        }

        private fun List<ProviderTestRecord>.encodeTests(): String =
            joinToString("\n") { record ->
                listOf(
                    record.providerId,
                    record.result.success.toString(),
                    record.result.failure?.name ?: NO_FAILURE,
                    record.result.latencyMs.toString(),
                    record.testedAt.toString(),
                ).joinToString(SEPARATOR)
            }

        private object Keys {
            val CUSTOM_ENDPOINT = stringPreferencesKey("provider_custom_endpoint")
            val ALLOW_LOCALHOST = booleanPreferencesKey("provider_allow_localhost_http")
            val TEST_RESULTS = stringPreferencesKey("provider_test_results")
        }

        private companion object {
            const val MAX_ENDPOINT_CHARS = 500
            const val MAX_TEST_RECORDS = 12
            const val SEPARATOR = "|"
            const val TEST_FIELD_COUNT = 5
            const val NO_FAILURE = "-"
        }
    }
