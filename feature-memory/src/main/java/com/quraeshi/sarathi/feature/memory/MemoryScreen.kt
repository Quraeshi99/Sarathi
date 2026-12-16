package com.quraeshi.sarathi.feature.memory

import android.text.format.DateUtils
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.quraeshi.sarathi.core.designsystem.theme.SarathiDimens
import com.quraeshi.sarathi.core.designsystem.theme.SarathiTheme

/** Chat history and saved conversations, all stored on this phone. */
@Composable
fun MemoryRoute(
    onOpenConversation: () -> Unit,
    viewModel: MemoryViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    MemoryScreen(
        state = state,
        onOpen = { item ->
            viewModel.open(item.id)
            onOpenConversation()
        },
        onDeleteRequested = viewModel::requestDelete,
        onDeleteConfirmed = viewModel::confirmDelete,
        onDeleteCancelled = viewModel::cancelDelete,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemoryScreen(
    state: MemoryUiState,
    onOpen: (ConversationItem) -> Unit,
    onDeleteRequested: (ConversationItem) -> Unit,
    onDeleteConfirmed: () -> Unit,
    onDeleteCancelled: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { CenterAlignedTopAppBar(title = { Text(stringResource(R.string.memory_title)) }) },
    ) { innerPadding ->
        if (!state.loading && state.conversations.isEmpty()) {
            EmptyHistory(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(SarathiDimens.SpacingLg),
            )
        } else {
            LazyColumn(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                contentPadding = PaddingValues(SarathiDimens.SpacingMd),
                verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm),
            ) {
                items(state.conversations, key = { item -> item.id }) { item ->
                    ConversationRow(
                        item = item,
                        onOpen = { onOpen(item) },
                        onDelete = { onDeleteRequested(item) },
                    )
                }
            }
        }
    }

    state.pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = onDeleteCancelled,
            title = { Text(stringResource(R.string.memory_delete_title)) },
            text = { Text(stringResource(R.string.memory_delete_body)) },
            confirmButton = {
                TextButton(onClick = onDeleteConfirmed) {
                    Text(stringResource(R.string.memory_delete_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = onDeleteCancelled) {
                    Text(stringResource(R.string.memory_cancel))
                }
            },
            modifier = Modifier.heightIn(min = SarathiDimens.TouchTargetMin),
        )
    }
}

@Composable
private fun ConversationRow(
    item: ConversationItem,
    onOpen: () -> Unit,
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
                    text = item.title.ifBlank { stringResource(R.string.memory_untitled) },
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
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
                            R.string.memory_meta,
                            DateUtils.getRelativeTimeSpanString(item.startedAt).toString(),
                            item.messageCount,
                        ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = SarathiDimens.SpacingXs),
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = stringResource(R.string.memory_delete),
                )
            }
        }
    }
}

@Composable
private fun EmptyHistory(modifier: Modifier = Modifier) {
    Column(
        modifier =
            modifier
                .background(MaterialTheme.colorScheme.surface),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.memory_empty_title),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = stringResource(R.string.memory_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = SarathiDimens.SpacingSm),
        )
    }
}

@Preview(showBackground = true)
@Composable
internal fun MemoryScreenPreview() {
    SarathiTheme(dynamicColor = false) {
        MemoryScreen(
            state =
                MemoryUiState(
                    loading = false,
                    conversations =
                        listOf(
                            ConversationItem(
                                id = 1,
                                title = "open settings and search battery",
                                preview = "Opened com.android.settings.",
                                startedAt = 1_760_000_000_000,
                                messageCount = 4,
                                isSideThread = false,
                            ),
                        ),
                ),
            onOpen = {},
            onDeleteRequested = {},
            onDeleteConfirmed = {},
            onDeleteCancelled = {},
        )
    }
}
