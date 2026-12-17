package com.quraeshi.sarathi.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quraeshi.sarathi.core.data.repository.StorageUsage
import com.quraeshi.sarathi.core.designsystem.theme.SarathiDimens
import com.quraeshi.sarathi.core.designsystem.theme.SarathiTheme
import com.quraeshi.sarathi.core.model.settings.StorageLimits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Local export and storage limits, kept entirely on this phone. */
@Composable
fun PrivacyRoute(
    onBack: () -> Unit,
    viewModel: PrivacyViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    PrivacyScreen(
        state = state,
        onBack = onBack,
        onExportRequested = viewModel::requestExport,
        onExportDismissed = viewModel::dismissExport,
        onExportConfirmed = viewModel::confirmExport,
        onExportWritten = viewModel::onExportWritten,
        onExportCancelled = viewModel::onExportCancelled,
        onLimitsChange = viewModel::onLimitsChange,
        onPruneNow = viewModel::pruneNow,
        onNoticeDismissed = viewModel::clearNotice,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyScreen(
    state: PrivacyUiState,
    onBack: () -> Unit,
    onExportRequested: () -> Unit,
    onExportDismissed: () -> Unit,
    onExportConfirmed: () -> Unit,
    onExportWritten: (Boolean) -> Unit,
    onExportCancelled: () -> Unit,
    onLimitsChange: (StorageLimits) -> Unit,
    onPruneNow: () -> Unit,
    onNoticeDismissed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val createDocument =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            val payload = state.exportJson
            if (uri == null || payload == null) {
                onExportCancelled()
            } else {
                scope.launch {
                    val written =
                        withContext(Dispatchers.IO) {
                            runCatching {
                                context.contentResolver.openOutputStream(uri)?.use { stream ->
                                    stream.write(payload.toByteArray(Charsets.UTF_8))
                                    true
                                } ?: false
                            }.getOrDefault(false)
                        }
                    onExportWritten(written)
                }
            }
        }
    LaunchedEffect(state.exportJson) {
        if (state.exportJson != null) {
            createDocument.launch(EXPORT_FILE_NAME)
        }
    }
    Scaffold(
        modifier = modifier,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.privacy_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.settings_back),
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
            contentPadding = PaddingValues(SarathiDimens.SpacingMd),
            verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingMd),
        ) {
            state.notice?.let { notice ->
                item(key = "notice") {
                    NoticeRow(notice = notice, onDismiss = onNoticeDismissed)
                }
            }
            item(key = "usage") {
                StorageUsageCard(usage = state.usage, loading = state.loading)
            }
            item(key = "export") {
                PrivacyCard(
                    title = stringResource(R.string.privacy_export_title),
                    body = stringResource(R.string.privacy_export_body),
                ) {
                    Button(
                        onClick = onExportRequested,
                        enabled = !state.exporting,
                    ) {
                        Text(stringResource(R.string.privacy_export_action))
                    }
                }
            }
            item(key = "limits") {
                PrivacyCard(
                    title = stringResource(R.string.privacy_limits_title),
                    body = stringResource(R.string.privacy_limits_body),
                ) {
                    LimitChips(
                        label = stringResource(R.string.privacy_limit_database),
                        options = DATABASE_OPTIONS,
                        selected = state.limits.maxDatabaseBytes,
                        labelOf = { bytes ->
                            stringResource(R.string.privacy_megabytes, (bytes / StorageLimits.MEGABYTE).toInt())
                        },
                        onSelected = { bytes ->
                            onLimitsChange(state.limits.copy(maxDatabaseBytes = bytes))
                        },
                    )
                    LimitChips(
                        label = stringResource(R.string.privacy_limit_retention),
                        options = RETENTION_OPTIONS,
                        selected = state.limits.memoryRetentionDays,
                        labelOf = { days ->
                            if (days == 0) {
                                stringResource(R.string.privacy_retention_off)
                            } else {
                                stringResource(R.string.privacy_days, days)
                            }
                        },
                        onSelected = { days ->
                            onLimitsChange(state.limits.copy(memoryRetentionDays = days))
                        },
                    )
                    LimitChips(
                        label = stringResource(R.string.privacy_limit_history),
                        options = HISTORY_OPTIONS,
                        selected = state.limits.scheduledHistoryLimit,
                        labelOf = { limit -> limit.toString() },
                        onSelected = { limit ->
                            onLimitsChange(state.limits.copy(scheduledHistoryLimit = limit))
                        },
                    )
                    OutlinedButton(onClick = onPruneNow, enabled = !state.loading) {
                        Text(stringResource(R.string.privacy_prune_action))
                    }
                    Text(
                        text = stringResource(R.string.privacy_pinned_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
    if (state.confirmExport) {
        AlertDialog(
            onDismissRequest = onExportDismissed,
            title = { Text(stringResource(R.string.privacy_export_confirm_title)) },
            text = { Text(stringResource(R.string.privacy_export_confirm_body)) },
            confirmButton = {
                TextButton(onClick = onExportConfirmed) {
                    Text(stringResource(R.string.privacy_export_confirm_action))
                }
            },
            dismissButton = {
                TextButton(onClick = onExportDismissed) {
                    Text(stringResource(R.string.privacy_cancel))
                }
            },
        )
    }
}

@Composable
private fun NoticeRow(
    notice: PrivacyNotice,
    onDismiss: () -> Unit,
) {
    val text =
        stringResource(
            when (notice) {
                PrivacyNotice.EXPORT_SAVED -> R.string.privacy_notice_export_saved
                PrivacyNotice.EXPORT_FAILED -> R.string.privacy_notice_export_failed
                PrivacyNotice.EXPORT_CANCELLED -> R.string.privacy_notice_export_cancelled
                PrivacyNotice.PRUNED -> R.string.privacy_notice_pruned
                PrivacyNotice.PRUNE_INCOMPLETE -> R.string.privacy_notice_prune_incomplete
            },
        )
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        TextButton(onClick = onDismiss) { Text(stringResource(R.string.privacy_ok)) }
    }
}

@Composable
private fun StorageUsageCard(
    usage: StorageUsage?,
    loading: Boolean,
) {
    PrivacyCard(
        title = stringResource(R.string.privacy_usage_title),
        body = stringResource(R.string.privacy_usage_body),
    ) {
        if (usage != null) {
            Text(
                text = stringResource(R.string.privacy_usage_database, formatStorageSize(usage.databaseBytes)),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = stringResource(R.string.privacy_usage_memories, usage.memoryCount),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = stringResource(R.string.privacy_usage_runs, usage.scheduledRunCount),
                style = MaterialTheme.typography.bodyMedium,
            )
        } else if (!loading) {
            Text(
                text = stringResource(R.string.privacy_usage_unavailable),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun PrivacyCard(
    title: String,
    body: String,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(
            modifier = Modifier.padding(SarathiDimens.SpacingMd),
            verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            content()
        }
    }
}

@Composable
private fun <T> LimitChips(
    label: String,
    options: List<T>,
    selected: T,
    labelOf: @Composable (T) -> String,
    onSelected: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingXs)) {
        Text(text = label, style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingXs),
        ) {
            options.forEach { option ->
                FilterChip(
                    selected = option == selected,
                    onClick = { onSelected(option) },
                    label = { Text(labelOf(option)) },
                )
            }
        }
    }
}

private const val EXPORT_FILE_NAME = "sarathi-export.json"
private const val MEGABYTES_5 = 5
private const val MEGABYTES_25 = 25
private const val MEGABYTES_50 = 50
private const val MEGABYTES_100 = 100
private const val DAYS_30 = 30
private const val DAYS_90 = 90
private const val DAYS_365 = 365
private const val HISTORY_10 = 10
private const val HISTORY_50 = 50
private const val HISTORY_100 = 100
private const val HISTORY_500 = 500
private val DATABASE_OPTIONS =
    listOf(MEGABYTES_5, MEGABYTES_25, MEGABYTES_50, MEGABYTES_100).map { it * StorageLimits.MEGABYTE }
private val RETENTION_OPTIONS = listOf(0, DAYS_30, DAYS_90, DAYS_365)
private val HISTORY_OPTIONS = listOf(HISTORY_10, HISTORY_50, HISTORY_100, HISTORY_500)

@Preview(showBackground = true)
@Composable
internal fun PrivacyScreenPreview() {
    SarathiTheme(dynamicColor = false) {
        PrivacyScreen(
            state =
                PrivacyUiState(
                    loading = false,
                    usage = StorageUsage(databaseBytes = 2_400_000, memoryCount = 12, scheduledRunCount = 4),
                ),
            onBack = {},
            onExportRequested = {},
            onExportDismissed = {},
            onExportConfirmed = {},
            onExportWritten = {},
            onExportCancelled = {},
            onLimitsChange = {},
            onPruneNow = {},
            onNoticeDismissed = {},
        )
    }
}
