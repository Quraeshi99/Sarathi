package com.quraeshi.sarathi.feature.settings

import androidx.annotation.StringRes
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quraeshi.sarathi.core.data.db.MemoryCategory
import com.quraeshi.sarathi.core.data.repository.MemoryItem
import com.quraeshi.sarathi.core.designsystem.theme.SarathiDimens
import com.quraeshi.sarathi.core.designsystem.theme.SarathiTheme

/** Settings > Memory, wired to the on-device store. */
@Composable
fun MemoryRoute(
    onBack: () -> Unit,
    onOpenProfile: () -> Unit,
    viewModel: MemoryViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    MemoryScreen(
        state = state,
        onBack = onBack,
        onOpenProfile = onOpenProfile,
        onQueryChange = viewModel::onQueryChange,
        onTogglePin = viewModel::togglePin,
        onDelete = viewModel::delete,
        onDeleteAllRequested = viewModel::onDeleteAllRequested,
        onDeleteAllDismissed = viewModel::onDeleteAllDismissed,
        onDeleteAllConfirmed = viewModel::onDeleteAllConfirmed,
        onEditRequested = viewModel::onEditRequested,
        onEditTextChange = viewModel::onEditTextChange,
        onEditDismissed = viewModel::onEditDismissed,
        onEditSave = viewModel::onEditSave,
        onAutomaticMemoryChange = viewModel::onAutomaticMemoryChange,
    )
}

/**
 * Lists every saved memory grouped by category, with search, pin, delete and a confirmed
 * delete-all. Everything shown here comes from the local database; there is no upload path.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemoryScreen(
    state: MemoryUiState,
    onBack: () -> Unit,
    onOpenProfile: () -> Unit,
    onQueryChange: (String) -> Unit,
    onTogglePin: (MemoryItem) -> Unit,
    onDelete: (MemoryItem) -> Unit,
    onDeleteAllRequested: () -> Unit,
    onDeleteAllDismissed: () -> Unit,
    onDeleteAllConfirmed: () -> Unit,
    onEditRequested: (MemoryItem) -> Unit,
    onEditTextChange: (String) -> Unit,
    onEditDismissed: () -> Unit,
    onEditSave: () -> Unit,
    onAutomaticMemoryChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.memory_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.memory_back),
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = onDeleteAllRequested,
                        enabled = state.items.isNotEmpty(),
                    ) {
                        Text(stringResource(R.string.memory_delete_all))
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
        ) {
            UserProfileCard(onClick = onOpenProfile)
            AutoMemoryCard(
                enabled = state.automaticMemory,
                onChange = onAutomaticMemoryChange,
            )
            OutlinedTextField(
                value = state.query,
                onValueChange = onQueryChange,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = SarathiDimens.SpacingMd, vertical = SarathiDimens.SpacingXs),
                singleLine = true,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                    )
                },
                placeholder = { Text(stringResource(R.string.memory_search_placeholder)) },
            )
            if (state.items.isEmpty()) {
                MemoryEmptyState(searching = state.query.isNotBlank(), modifier = Modifier.weight(1f))
            } else {
                MemoryList(
                    items = state.items,
                    onTogglePin = onTogglePin,
                    onDelete = onDelete,
                    onEdit = onEditRequested,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    if (state.editing != null) {
        EditMemoryDialog(
            state = state,
            onTextChange = onEditTextChange,
            onDismiss = onEditDismissed,
            onSave = onEditSave,
        )
    }

    if (state.confirmDeleteAll) {
        AlertDialog(
            onDismissRequest = onDeleteAllDismissed,
            title = { Text(stringResource(R.string.memory_delete_all_title)) },
            text = { Text(stringResource(R.string.memory_delete_all_body)) },
            confirmButton = {
                TextButton(onClick = onDeleteAllConfirmed) {
                    Text(stringResource(R.string.memory_delete_all_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = onDeleteAllDismissed) {
                    Text(stringResource(R.string.memory_delete_all_dismiss))
                }
            },
        )
    }
}

/** Opens the separate editor for the user's own name, city, languages and note. */
@Composable
private fun UserProfileCard(onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = SarathiDimens.SpacingMd, vertical = SarathiDimens.SpacingXs),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SarathiDimens.SpacingMd, vertical = SarathiDimens.SpacingXs),
            horizontalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingMd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.Person,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.memory_profile_title),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = stringResource(R.string.memory_profile_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Controls automatic extraction; explicit "remember ..." notes always work. */
@Composable
private fun AutoMemoryCard(
    enabled: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Card(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = SarathiDimens.SpacingMd, vertical = SarathiDimens.SpacingXs),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SarathiDimens.SpacingMd, vertical = SarathiDimens.SpacingXs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.memory_auto_title),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = stringResource(R.string.memory_auto_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = enabled,
                onCheckedChange = onChange,
            )
        }
    }
}

/** Edits one memory in place; rejection keeps the dialog open with an explanation. */
@Composable
private fun EditMemoryDialog(
    state: MemoryUiState,
    onTextChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.memory_edit_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingXs)) {
                OutlinedTextField(
                    value = state.editText,
                    onValueChange = onTextChange,
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    isError = state.editRejected || state.editFailed,
                )
                if (state.editRejected) {
                    Text(
                        text = stringResource(R.string.memory_edit_rejected),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (state.editFailed) {
                    Text(
                        text = stringResource(R.string.memory_edit_failed),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onSave,
                enabled = state.editText.isNotBlank(),
            ) {
                Text(stringResource(R.string.memory_edit_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.memory_edit_cancel))
            }
        },
    )
}

@Composable
private fun MemoryList(
    items: List<MemoryItem>,
    onTogglePin: (MemoryItem) -> Unit,
    onDelete: (MemoryItem) -> Unit,
    onEdit: (MemoryItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier =
            modifier
                .fillMaxWidth(),
        contentPadding =
            PaddingValues(
                horizontal = SarathiDimens.SpacingMd,
                vertical = SarathiDimens.SpacingXs,
            ),
        verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingXs),
    ) {
        MemoryCategory.entries.forEach { category ->
            val entries = items.filter { item -> item.category == category }
            if (entries.isNotEmpty()) {
                item(key = "header-${category.name}") {
                    Text(
                        text = stringResource(category.labelRes()),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = SarathiDimens.SpacingSm),
                    )
                }
                items(items = entries, key = { item -> item.id }) { item ->
                    MemoryRow(
                        item = item,
                        onTogglePin = onTogglePin,
                        onDelete = onDelete,
                        onEdit = onEdit,
                    )
                }
            }
        }
    }
}

@Composable
private fun MemoryRow(
    item: MemoryItem,
    onTogglePin: (MemoryItem) -> Unit,
    onDelete: (MemoryItem) -> Unit,
    onEdit: (MemoryItem) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(
                        start = SarathiDimens.SpacingMd,
                        top = SarathiDimens.SpacingXs,
                        bottom = SarathiDimens.SpacingXs,
                    ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = item.text,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { onEdit(item) }) {
                Text(stringResource(R.string.memory_edit))
            }
            IconButton(onClick = { onTogglePin(item) }) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription =
                        stringResource(
                            if (item.pinned) R.string.memory_unpin else R.string.memory_pin,
                        ),
                    tint =
                        if (item.pinned) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                )
            }
            IconButton(onClick = { onDelete(item) }) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = stringResource(R.string.memory_delete),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun MemoryEmptyState(
    searching: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(SarathiDimens.SpacingLg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text =
                stringResource(
                    if (searching) R.string.memory_no_results else R.string.memory_empty_title,
                ),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (!searching) {
            Text(
                text = stringResource(R.string.memory_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = SarathiDimens.SpacingXs),
            )
        }
    }
}

@StringRes
private fun MemoryCategory.labelRes(): Int =
    when (this) {
        MemoryCategory.IDENTITY -> R.string.memory_category_identity
        MemoryCategory.PREFERENCE -> R.string.memory_category_preference
        MemoryCategory.RELATIONSHIP -> R.string.memory_category_relationship
        MemoryCategory.ROUTINE -> R.string.memory_category_routine
        MemoryCategory.TASK -> R.string.memory_category_task
        MemoryCategory.FACT -> R.string.memory_category_fact
    }

@Preview(showBackground = true)
@Composable
internal fun MemoryScreenPreview() {
    SarathiTheme(dynamicColor = false) {
        MemoryScreen(
            state =
                MemoryUiState(
                    items =
                        listOf(
                            MemoryItem(
                                id = 1,
                                category = MemoryCategory.PREFERENCE,
                                text = "I like filter coffee",
                                pinned = true,
                                createdAt = 0,
                                expiresAt = null,
                                sourceSessionId = null,
                            ),
                            MemoryItem(
                                id = 2,
                                category = MemoryCategory.IDENTITY,
                                text = "Lives in Pune",
                                pinned = false,
                                createdAt = 0,
                                expiresAt = null,
                                sourceSessionId = null,
                            ),
                        ),
                ),
            onBack = {},
            onOpenProfile = {},
            onQueryChange = {},
            onTogglePin = {},
            onDelete = {},
            onDeleteAllRequested = {},
            onDeleteAllDismissed = {},
            onDeleteAllConfirmed = {},
            onEditRequested = {},
            onEditTextChange = {},
            onEditDismissed = {},
            onEditSave = {},
            onAutomaticMemoryChange = {},
        )
    }
}
