package com.quraeshi.sarathi.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quraeshi.sarathi.core.designsystem.theme.SarathiDimens
import com.quraeshi.sarathi.core.designsystem.theme.SarathiTheme
import com.quraeshi.sarathi.core.model.provider.ConnectionFailure
import com.quraeshi.sarathi.core.model.provider.ConnectionTestResult
import com.quraeshi.sarathi.core.model.provider.EndpointError
import com.quraeshi.sarathi.core.model.provider.ProviderDescriptor
import com.quraeshi.sarathi.core.model.provider.ProviderRegistry
import com.quraeshi.sarathi.core.model.provider.ProviderTestRecord

/** Settings route for provider keys and custom endpoint configuration. */
@Composable
fun ProvidersRoute(
    onBack: () -> Unit,
    viewModel: ProvidersViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ProvidersScreen(
        state = state,
        onBack = onBack,
        onSaveKey = viewModel::saveKey,
        onDeleteKey = viewModel::deleteKey,
        onSaveEndpoint = viewModel::saveEndpoint,
        onTest = viewModel::test,
        onNoticeShown = viewModel::clearNotice,
    )
}

/** Provider list with masked key entry, connection tests, and custom endpoint validation. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProvidersScreen(
    state: ProvidersUiState,
    onBack: () -> Unit,
    onSaveKey: (String, String) -> Unit,
    onDeleteKey: (String) -> Unit,
    onSaveEndpoint: (String, Boolean) -> Unit,
    onTest: (String) -> Unit,
    onNoticeShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var editingProvider by remember { mutableStateOf<ProviderDescriptor?>(null) }
    var keyDraft by rememberSaveable { mutableStateOf("") }
    var endpointDraft by rememberSaveable { mutableStateOf(state.customEndpoint) }
    var allowLocalhost by rememberSaveable { mutableStateOf(state.allowLocalhostHttp) }
    var endpointInitialized by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.customEndpoint, state.allowLocalhostHttp) {
        if (!endpointInitialized) {
            endpointDraft = state.customEndpoint
            allowLocalhost = state.allowLocalhostHttp
            endpointInitialized = true
        }
    }
    LaunchedEffect(state.savedProviderId) {
        if (state.savedProviderId != null && editingProvider?.id == state.savedProviderId) {
            editingProvider = null
            keyDraft = ""
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.providers_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.providers_cancel),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            contentPadding = PaddingValues(SarathiDimens.SpacingLg),
            verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm),
        ) {
            item {
                Text(
                    text = stringResource(R.string.providers_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            state.notice?.let { notice ->
                item {
                    NoticeBanner(
                        text = stringResource(noticeTextRes(notice)),
                        onDismiss = onNoticeShown,
                    )
                }
            }
            items(items = state.providers, key = { item -> item.descriptor.id }) { item ->
                ProviderCard(
                    item = item,
                    onAddKey = {
                        keyDraft = ""
                        editingProvider = item.descriptor
                    },
                    onDeleteKey = { onDeleteKey(item.descriptor.id) },
                    onTest = { onTest(item.descriptor.id) },
                )
            }
            item {
                CustomEndpointCard(
                    endpoint = endpointDraft,
                    onEndpointChange = { value -> endpointDraft = value },
                    allowLocalhost = allowLocalhost,
                    onAllowLocalhostChange = { value -> allowLocalhost = value },
                    error = state.endpointError,
                    saved = state.endpointSaved,
                    onSave = { onSaveEndpoint(endpointDraft, allowLocalhost) },
                )
            }
        }
    }

    editingProvider?.let { provider ->
        KeyEntryDialog(
            provider = provider,
            key = keyDraft,
            onKeyChange = { value -> keyDraft = value },
            onConfirm = { onSaveKey(provider.id, keyDraft) },
            onDismiss = {
                editingProvider = null
                keyDraft = ""
            },
        )
    }
}

@Composable
private fun ProviderCard(
    item: ProviderItemState,
    onAddKey: () -> Unit,
    onDeleteKey: () -> Unit,
    onTest: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            ),
    ) {
        Column(
            modifier = Modifier.padding(SarathiDimens.SpacingMd),
            verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingXs),
        ) {
            Text(text = item.descriptor.displayName, style = MaterialTheme.typography.titleMedium)
            Text(
                text = item.descriptor.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text =
                    stringResource(
                        if (item.hasKey) {
                            R.string.providers_key_present
                        } else {
                            R.string.providers_key_missing
                        },
                    ),
                style = MaterialTheme.typography.labelMedium,
                color =
                    if (item.hasKey) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
            )
            item.lastTest?.let { record ->
                Text(
                    text = stringResource(R.string.providers_last_test, testSummary(record.result)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm)) {
                Button(onClick = onAddKey) {
                    Text(
                        stringResource(
                            if (item.hasKey) R.string.providers_replace_key else R.string.providers_add_key,
                        ),
                    )
                }
                OutlinedButton(onClick = onTest, enabled = !item.testing) {
                    Text(
                        stringResource(
                            if (item.testing) R.string.providers_testing else R.string.providers_test,
                        ),
                    )
                }
            }
            if (item.hasKey) {
                TextButton(onClick = onDeleteKey) {
                    Text(stringResource(R.string.providers_delete_key))
                }
            }
        }
    }
}

@Composable
private fun NoticeBanner(
    text: String,
    onDismiss: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onDismiss) { Text(stringResource(R.string.providers_cancel)) }
    }
}

@Composable
private fun CustomEndpointCard(
    endpoint: String,
    onEndpointChange: (String) -> Unit,
    allowLocalhost: Boolean,
    onAllowLocalhostChange: (Boolean) -> Unit,
    error: EndpointError?,
    saved: Boolean,
    onSave: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            ),
    ) {
        Column(
            modifier = Modifier.padding(SarathiDimens.SpacingMd),
            verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm),
        ) {
            Text(
                text = stringResource(R.string.providers_custom_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.providers_custom_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = endpoint,
                onValueChange = onEndpointChange,
                label = { Text(stringResource(R.string.providers_endpoint_label)) },
                singleLine = true,
                isError = error != null,
                modifier = Modifier.fillMaxWidth(),
            )
            error?.let { issue ->
                Text(
                    text = stringResource(endpointErrorRes(issue)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm),
            ) {
                Switch(checked = allowLocalhost, onCheckedChange = onAllowLocalhostChange)
                Text(
                    text = stringResource(R.string.providers_allow_localhost),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (saved) {
                Text(
                    text = stringResource(R.string.providers_endpoint_saved),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Button(onClick = onSave) { Text(stringResource(R.string.providers_save_endpoint)) }
        }
    }
}

@Composable
private fun KeyEntryDialog(
    provider: ProviderDescriptor,
    key: String,
    onKeyChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.providers_key_dialog_title, provider.displayName)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm)) {
                Text(
                    text = stringResource(R.string.providers_key_hint),
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(
                    value = key,
                    onValueChange = onKeyChange,
                    label = { Text(stringResource(R.string.providers_key_label)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = key.isNotBlank()) {
                Text(stringResource(R.string.providers_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.providers_cancel)) }
        },
    )
}

@Composable
private fun testSummary(result: ConnectionTestResult): String {
    if (result.success) {
        return stringResource(R.string.providers_test_ok, result.latencyMs)
    }
    return stringResource(connectionFailureRes(result.failure ?: ConnectionFailure.UNKNOWN))
}

private fun noticeTextRes(notice: ProvidersNotice): Int =
    when (notice) {
        ProvidersNotice.KEY_SAVED -> R.string.providers_notice_key_saved
        ProvidersNotice.KEY_EMPTY -> R.string.providers_notice_key_empty
        ProvidersNotice.KEY_SAVE_FAILED -> R.string.providers_notice_key_failed
        ProvidersNotice.KEY_DELETED -> R.string.providers_notice_key_deleted
    }

private fun endpointErrorRes(error: EndpointError): Int =
    when (error) {
        EndpointError.EMPTY -> R.string.providers_endpoint_empty
        EndpointError.INVALID_URL -> R.string.providers_endpoint_invalid
        EndpointError.INSECURE_SCHEME -> R.string.providers_endpoint_insecure
        EndpointError.USER_INFO_NOT_ALLOWED -> R.string.providers_endpoint_userinfo
        EndpointError.MISSING_HOST -> R.string.providers_endpoint_missing_host
    }

private fun connectionFailureRes(failure: ConnectionFailure): Int =
    when (failure) {
        ConnectionFailure.MISSING_KEY -> R.string.providers_test_missing_key
        ConnectionFailure.INVALID_ENDPOINT -> R.string.providers_test_invalid_endpoint
        ConnectionFailure.UNAUTHORIZED -> R.string.providers_test_unauthorized
        ConnectionFailure.RATE_LIMITED -> R.string.providers_test_rate_limited
        ConnectionFailure.SERVER_ERROR -> R.string.providers_test_server_error
        ConnectionFailure.NETWORK -> R.string.providers_test_network
        ConnectionFailure.TIMEOUT -> R.string.providers_test_timeout
        ConnectionFailure.UNKNOWN -> R.string.providers_test_unknown
    }

@Preview(showBackground = true)
@Composable
internal fun ProvidersScreenPreview() {
    SarathiTheme(dynamicColor = false) {
        ProvidersScreen(
            state =
                ProvidersUiState(
                    loading = false,
                    providers =
                        ProviderRegistry.providers.map { descriptor ->
                            ProviderItemState(
                                descriptor = descriptor,
                                hasKey = descriptor.id == ProviderRegistry.OPENAI,
                                lastTest =
                                    if (descriptor.id == ProviderRegistry.OPENAI) {
                                        ProviderTestRecord(
                                            providerId = descriptor.id,
                                            result = ConnectionTestResult.success(latencyMs = 42L),
                                            testedAt = 0L,
                                        )
                                    } else {
                                        null
                                    },
                            )
                        },
                ),
            onBack = {},
            onSaveKey = { _, _ -> },
            onDeleteKey = {},
            onSaveEndpoint = { _, _ -> },
            onTest = {},
            onNoticeShown = {},
        )
    }
}
