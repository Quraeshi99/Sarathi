package com.quraeshi.sarathi.feature.memory

import android.text.format.DateUtils
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quraeshi.sarathi.core.data.repository.ThreadFilter
import com.quraeshi.sarathi.core.designsystem.theme.SarathiDimens
import com.quraeshi.sarathi.core.designsystem.theme.SarathiTheme

/** Chat history, stored only on this phone. */
@Composable
fun HistoryRoute(
    onOpenConversation: () -> Unit,
    viewModel: HistoryViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HistoryScreen(
        state = state,
        onOpen = { item ->
            viewModel.open(item.id)
            onOpenConversation()
        },
        onQueryChange = viewModel::onQueryChange,
        onFilterChange = viewModel::onFilterChange,
        onDeleteRequested = viewModel::requestDelete,
        onDeleteConfirmed = viewModel::confirmDelete,
        onDeleteCancelled = viewModel::cancelDelete,
        onRenameRequested = viewModel::requestRename,
        onRenameTextChange = viewModel::onRenameTextChange,
        onRenameConfirmed = viewModel::confirmRename,
        onRenameCancelled = viewModel::cancelRename,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    state: HistoryUiState,
    onOpen: (ConversationItem) -> Unit,
    onQueryChange: (String) -> Unit,
    onFilterChange: (ThreadFilter) -> Unit,
    onDeleteRequested: (ConversationItem) -> Unit,
    onDeleteConfirmed: () -> Unit,
    onDeleteCancelled: () -> Unit,
    onRenameRequested: (ConversationItem) -> Unit,
    onRenameTextChange: (String) -> Unit,
    onRenameConfirmed: () -> Unit,
    onRenameCancelled: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { CenterAlignedTopAppBar(title = { Text(stringResource(R.string.history_title)) }) },
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
        ) {
            HistoryFilters(
                query = state.query,
                filter = state.filter,
                onQueryChange = onQueryChange,
                onFilterChange = onFilterChange,
            )
            if (!state.loading && state.conversations.isEmpty()) {
                val filtered = state.query.isNotBlank() || state.filter != ThreadFilter.ALL
                EmptyHistory(
                    filtered = filtered,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(SarathiDimens.SpacingLg),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(SarathiDimens.SpacingMd),
                    verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm),
                ) {
                    state.sections.forEach { section ->
                        item(key = "header-${section.bucket.name}") {
                            Text(
                                text = stringResource(section.bucket.labelRes()),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = SarathiDimens.SpacingSm),
                            )
                        }
                        items(section.items, key = { item -> item.id }) { item ->
                            ConversationRow(
                                item = item,
                                onOpen = { onOpen(item) },
                                onRename = { onRenameRequested(item) },
                                onDelete = { onDeleteRequested(item) },
                            )
                        }
                    }
                }
            }
        }
    }

    state.pendingDelete?.let { _ ->
        AlertDialog(
            onDismissRequest = onDeleteCancelled,
            title = { Text(stringResource(R.string.history_delete_title)) },
            text = { Text(stringResource(R.string.history_delete_body)) },
            confirmButton = {
                TextButton(onClick = onDeleteConfirmed) {
                    Text(stringResource(R.string.history_delete_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = onDeleteCancelled) {
                    Text(stringResource(R.string.history_cancel))
                }
            },
            modifier = Modifier.heightIn(min = SarathiDimens.TouchTargetMin),
        )
    }

    state.pendingRename?.let { _ ->
        AlertDialog(
            onDismissRequest = onRenameCancelled,
            title = { Text(stringResource(R.string.history_rename_title)) },
            text = {
                OutlinedTextField(
                    value = state.renameText,
                    onValueChange = onRenameTextChange,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = onRenameConfirmed) {
                    Text(stringResource(R.string.history_rename_save))
                }
            },
            dismissButton = {
                TextButton(onClick = onRenameCancelled) {
                    Text(stringResource(R.string.history_cancel))
                }
            },
        )
    }
}

@Composable
private fun HistoryFilters(
    query: String,
    filter: ThreadFilter,
    onQueryChange: (String) -> Unit,
    onFilterChange: (ThreadFilter) -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = SarathiDimens.SpacingMd, vertical = SarathiDimens.SpacingSm),
        verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm),
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text(stringResource(R.string.history_search_placeholder)) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm)) {
            ThreadFilter.entries.forEach { option ->
                FilterChip(
                    selected = filter == option,
                    onClick = { onFilterChange(option) },
                    label = { Text(stringResource(option.labelRes())) },
                )
            }
        }
    }
}

@Composable
private fun ConversationRow(
    item: ConversationItem,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(SarathiDimens.SpacingMd),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpen)
                    .padding(start = SarathiDimens.SpacingMd, top = SarathiDimens.SpacingSm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title.ifBlank { stringResource(R.string.history_untitled) },
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (item.isSideThread) {
                    Text(
                        text = stringResource(R.string.history_side_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = SarathiDimens.SpacingXs),
                    )
                }
                if (item.preview.isNotBlank()) {
                    Text(
                        text = item.preview,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = SarathiDimens.SpacingXs),
                    )
                }
                Text(
                    text =
                        stringResource(
                            R.string.history_meta,
                            DateUtils.getRelativeTimeSpanString(item.startedAt).toString(),
                            item.messageCount,
                        ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = SarathiDimens.SpacingXs),
                )
            }
            IconButton(onClick = onRename) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = stringResource(R.string.history_rename),
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = stringResource(R.string.history_delete),
                )
            }
        }
    }
}

@Composable
private fun EmptyHistory(
    filtered: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .background(MaterialTheme.colorScheme.surface),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text =
                stringResource(
                    if (filtered) R.string.history_no_results else R.string.history_empty_title,
                ),
            style = MaterialTheme.typography.titleMedium,
        )
        if (!filtered) {
            Text(
                text = stringResource(R.string.history_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = SarathiDimens.SpacingSm),
            )
        }
    }
}

@StringRes
private fun HistoryBucket.labelRes(): Int =
    when (this) {
        HistoryBucket.TODAY -> R.string.history_group_today
        HistoryBucket.YESTERDAY -> R.string.history_group_yesterday
        HistoryBucket.LAST_7_DAYS -> R.string.history_group_last_7_days
        HistoryBucket.OLDER -> R.string.history_group_older
    }

@StringRes
private fun ThreadFilter.labelRes(): Int =
    when (this) {
        ThreadFilter.ALL -> R.string.history_filter_all
        ThreadFilter.MAIN -> R.string.history_filter_main
        ThreadFilter.SIDE -> R.string.history_filter_side
    }

@Preview(showBackground = true)
@Composable
internal fun HistoryScreenPreview() {
    SarathiTheme(dynamicColor = false) {
        val item =
            ConversationItem(
                id = 1,
                title = "open settings and search battery",
                preview = "Opened com.android.settings.",
                startedAt = 1_760_000_000_000,
                messageCount = 4,
                isSideThread = false,
            )
        HistoryScreen(
            state =
                HistoryUiState(
                    loading = false,
                    conversations = listOf(item),
                    sections = listOf(HistorySection(HistoryBucket.TODAY, listOf(item))),
                ),
            onOpen = {},
            onQueryChange = {},
            onFilterChange = {},
            onDeleteRequested = {},
            onDeleteConfirmed = {},
            onDeleteCancelled = {},
            onRenameRequested = {},
            onRenameTextChange = {},
            onRenameConfirmed = {},
            onRenameCancelled = {},
        )
    }
}
