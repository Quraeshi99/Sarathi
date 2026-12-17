package com.quraeshi.sarathi.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quraeshi.sarathi.core.data.repository.ConversationClock
import com.quraeshi.sarathi.core.data.repository.ProviderConfig
import com.quraeshi.sarathi.core.data.repository.ProviderConfigRepository
import com.quraeshi.sarathi.core.data.secrets.SecretStore
import com.quraeshi.sarathi.core.model.provider.ConnectionFailure
import com.quraeshi.sarathi.core.model.provider.ConnectionTestResult
import com.quraeshi.sarathi.core.model.provider.EndpointError
import com.quraeshi.sarathi.core.model.provider.EndpointValidation
import com.quraeshi.sarathi.core.model.provider.ProviderConnectionTester
import com.quraeshi.sarathi.core.model.provider.ProviderDescriptor
import com.quraeshi.sarathi.core.model.provider.ProviderRegistry
import com.quraeshi.sarathi.core.model.provider.ProviderTestRecord
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Short feedback shown after a key or endpoint action. */
enum class ProvidersNotice {
    KEY_SAVED,
    KEY_EMPTY,
    KEY_SAVE_FAILED,
    KEY_DELETED,
}

/** One provider row with its key presence and last connection-test outcome. */
data class ProviderItemState(
    val descriptor: ProviderDescriptor,
    val hasKey: Boolean,
    val lastTest: ProviderTestRecord? = null,
    val testing: Boolean = false,
)

/** Everything the Providers and keys screen renders. Keys are never part of this state. */
data class ProvidersUiState(
    val loading: Boolean = true,
    val providers: List<ProviderItemState> = emptyList(),
    val customEndpoint: String = "",
    val allowLocalhostHttp: Boolean = true,
    val endpointError: EndpointError? = null,
    val endpointSaved: Boolean = false,
    val notice: ProvidersNotice? = null,
    val savedProviderId: String? = null,
)

/** Manages provider API keys and custom endpoint configuration without exposing key values. */
@HiltViewModel
class ProvidersViewModel
    @Inject
    constructor(
        private val secretStore: SecretStore,
        private val configRepository: ProviderConfigRepository,
        private val tester: ProviderConnectionTester,
        private val clock: ConversationClock,
    ) : ViewModel() {
        private val _state = MutableStateFlow(ProvidersUiState())
        val state: StateFlow<ProvidersUiState> = _state.asStateFlow()

        init {
            viewModelScope.launch {
                configRepository.config.collect { config -> applyConfig(config) }
            }
        }

        private suspend fun applyConfig(config: ProviderConfig) {
            val current = _state.value
            val providers =
                ProviderRegistry.providers.map { descriptor ->
                    val existing = current.providers.firstOrNull { item -> item.descriptor.id == descriptor.id }
                    ProviderItemState(
                        descriptor = descriptor,
                        hasKey = secretStore.get(descriptor.id) != null,
                        lastTest = config.testFor(descriptor.id),
                        testing = existing?.testing == true,
                    )
                }
            _state.update { state ->
                state.copy(
                    loading = false,
                    providers = providers,
                    customEndpoint = config.customEndpoint,
                    allowLocalhostHttp = config.allowLocalhostHttp,
                )
            }
        }

        /** Stores a trimmed key; blank input is rejected and the value never enters UI state. */
        fun saveKey(
            providerId: String,
            rawKey: String,
        ) {
            val descriptor = ProviderRegistry.find(providerId)
            val key = rawKey.trim()
            if (descriptor == null || key.isEmpty()) {
                _state.update { state ->
                    state.copy(
                        notice =
                            if (key.isEmpty()) ProvidersNotice.KEY_EMPTY else ProvidersNotice.KEY_SAVE_FAILED,
                    )
                }
                return
            }
            viewModelScope.launch {
                val saved = secretStore.put(descriptor.id, key)
                _state.update { state ->
                    state.copy(
                        notice = if (saved) ProvidersNotice.KEY_SAVED else ProvidersNotice.KEY_SAVE_FAILED,
                        savedProviderId = if (saved) descriptor.id else null,
                    )
                }
                refreshProviders()
            }
        }

        fun deleteKey(providerId: String) {
            if (ProviderRegistry.find(providerId) == null) {
                return
            }
            viewModelScope.launch {
                secretStore.delete(providerId)
                _state.update { state -> state.copy(notice = ProvidersNotice.KEY_DELETED) }
                refreshProviders()
            }
        }

        fun saveEndpoint(
            rawUrl: String,
            allowLocalhostHttp: Boolean,
        ) {
            when (
                val validation =
                    ProviderRegistry.validateEndpoint(
                        raw = rawUrl,
                        allowLocalhostHttp = allowLocalhostHttp,
                    )
            ) {
                is EndpointValidation.Invalid ->
                    _state.update { state ->
                        state.copy(endpointError = validation.error, endpointSaved = false)
                    }

                is EndpointValidation.Valid -> {
                    _state.update { state ->
                        state.copy(endpointError = null, endpointSaved = false)
                    }
                    viewModelScope.launch {
                        configRepository.updateEndpoint(validation.url, allowLocalhostHttp)
                        _state.update { state -> state.copy(endpointSaved = true) }
                    }
                }
            }
        }

        fun test(providerId: String) {
            if (ProviderRegistry.find(providerId) == null) {
                return
            }
            val alreadyTesting = _state.value.providers.any { item -> item.descriptor.id == providerId && item.testing }
            if (alreadyTesting) {
                return
            }
            setTesting(providerId, testing = true)
            viewModelScope.launch {
                val result = runCatching { tester.test(providerId) }.getOrNull()
                val record =
                    ProviderTestRecord(
                        providerId = providerId,
                        result = result ?: ConnectionTestResult.failure(ConnectionFailure.UNKNOWN),
                        testedAt = clock.now(),
                    )
                configRepository.recordTest(record)
                setTesting(providerId, testing = false)
            }
        }

        fun clearNotice() {
            _state.update { state -> state.copy(notice = null, savedProviderId = null) }
        }

        private fun setTesting(
            providerId: String,
            testing: Boolean,
        ) {
            _state.update { state ->
                state.copy(
                    providers =
                        state.providers.map { item ->
                            if (item.descriptor.id == providerId) item.copy(testing = testing) else item
                        },
                )
            }
        }

        private suspend fun refreshProviders() {
            RebuildKeys.refresh(_state, secretStore)
        }
    }

/** Keeps the provider list refresh small and separate from the ViewModel's public surface. */
private object RebuildKeys {
    suspend fun refresh(
        state: MutableStateFlow<ProvidersUiState>,
        secretStore: SecretStore,
    ) {
        val current = state.value
        val providers =
            current.providers.map { item ->
                item.copy(hasKey = secretStore.get(item.descriptor.id) != null)
            }
        state.value = current.copy(providers = providers)
    }
}
