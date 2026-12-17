package com.quraeshi.sarathi.feature.settings

import android.text.format.DateUtils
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quraeshi.sarathi.core.data.repository.ScheduledTaskRun
import com.quraeshi.sarathi.core.designsystem.theme.SarathiDimens
import com.quraeshi.sarathi.core.designsystem.theme.SarathiTheme
import com.quraeshi.sarathi.core.model.schedule.ScheduledRunStatus
import com.quraeshi.sarathi.core.model.schedule.ScheduledTask
import com.quraeshi.sarathi.core.model.schedule.TaskKind
import com.quraeshi.sarathi.core.model.schedule.TaskRecurrence
import com.quraeshi.sarathi.core.model.schedule.TaskStatus

/** Scheduled reminders and automations, stored only on this phone. */
@Composable
fun ScheduledRoute(
    onBack: () -> Unit,
    viewModel: ScheduledViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ScheduledScreen(
        state = state,
        onBack = onBack,
        onTabChange = viewModel::onTabChange,
        onDeleteRequested = viewModel::requestDelete,
        onDeleteConfirmed = viewModel::confirmDelete,
        onDeleteCancelled = viewModel::cancelDelete,
        onEditRequested = viewModel::requestEdit,
        onEditTitleChange = viewModel::onEditTitleChange,
        onEditRecurrenceChange = viewModel::onEditRecurrenceChange,
        onEditConfirmed = viewModel::confirmEdit,
        onEditCancelled = viewModel::cancelEdit,
        onPause = viewModel::pause,
        onResume = viewModel::resume,
        onRetry = viewModel::retry,
        onNoticeShown = viewModel::clearNotice,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduledScreen(
    state: ScheduledUiState,
    onBack: () -> Unit,
    onTabChange: (ScheduledTab) -> Unit,
    onDeleteRequested: (ScheduledTask) -> Unit,
    onDeleteConfirmed: () -> Unit,
    onDeleteCancelled: () -> Unit,
    onEditRequested: (ScheduledTask) -> Unit,
    onEditTitleChange: (String) -> Unit,
    onEditRecurrenceChange: (TaskRecurrence) -> Unit,
    onEditConfirmed: () -> Unit,
    onEditCancelled: () -> Unit,
    onPause: (ScheduledTask) -> Unit,
    onResume: (ScheduledTask) -> Unit,
    onRetry: (ScheduledTask) -> Unit,
    onNoticeShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.scheduled_title)) },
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
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
        ) {
            TabRow(selectedTabIndex = state.tab.ordinal) {
                ScheduledTab.entries.forEach { option ->
                    Tab(
                        selected = state.tab == option,
                        onClick = { onTabChange(option) },
                        text = {
                            Text(
                                stringResource(
                                    if (option == ScheduledTab.UPCOMING) {
                                        R.string.scheduled_tab_upcoming
                                    } else {
                                        R.string.scheduled_tab_history
                                    },
                                ),
                            )
                        },
                    )
                }
            }
            state.notice?.let { notice ->
                ScheduledNoticeBanner(notice = notice, onDismiss = onNoticeShown)
            }
            if (state.tab == ScheduledTab.UPCOMING) {
                UpcomingTab(
                    state = state,
                    onEditRequested = onEditRequested,
                    onDeleteRequested = onDeleteRequested,
                    onPause = onPause,
                    onResume = onResume,
                    onRetry = onRetry,
                )
            } else {
                HistoryTab(state = state)
            }
        }
    }
    state.pendingDelete?.let {
        AlertDialog(
            onDismissRequest = onDeleteCancelled,
            title = { Text(stringResource(R.string.scheduled_delete_title)) },
            text = { Text(stringResource(R.string.scheduled_delete_body)) },
            confirmButton = {
                TextButton(onClick = onDeleteConfirmed) {
                    Text(stringResource(R.string.scheduled_delete_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = onDeleteCancelled) {
                    Text(stringResource(R.string.scheduled_cancel))
                }
            },
        )
    }
    state.pendingEdit?.let {
        EditTaskDialog(
            title = state.editTitle,
            recurrence = state.editRecurrence,
            onTitleChange = onEditTitleChange,
            onRecurrenceChange = onEditRecurrenceChange,
            onConfirm = onEditConfirmed,
            onDismiss = onEditCancelled,
        )
    }
}

@Composable
private fun ScheduledNoticeBanner(
    notice: ScheduledNotice,
    onDismiss: () -> Unit,
) {
    val text =
        stringResource(
            when (notice) {
                ScheduledNotice.SAVED -> R.string.scheduled_notice_saved
                ScheduledNotice.EDIT_FAILED -> R.string.scheduled_notice_edit_failed
                ScheduledNotice.DELETED -> R.string.scheduled_notice_deleted
            },
        )
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = SarathiDimens.SpacingMd, vertical = SarathiDimens.SpacingSm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        TextButton(onClick = onDismiss) { Text(stringResource(R.string.scheduled_ok)) }
    }
}

@Composable
private fun UpcomingTab(
    state: ScheduledUiState,
    onEditRequested: (ScheduledTask) -> Unit,
    onDeleteRequested: (ScheduledTask) -> Unit,
    onPause: (ScheduledTask) -> Unit,
    onResume: (ScheduledTask) -> Unit,
    onRetry: (ScheduledTask) -> Unit,
) {
    val sections = state.sections
    val hasAny =
        sections.today.isNotEmpty() ||
            sections.later.isNotEmpty() ||
            sections.paused.isNotEmpty() ||
            sections.needsAttention.isNotEmpty()
    if (!state.loading && !hasAny) {
        EmptyBlock(
            title = stringResource(R.string.scheduled_empty_title),
            body = stringResource(R.string.scheduled_empty_body),
        )
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(SarathiDimens.SpacingMd),
        verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm),
    ) {
        if (sections.today.isNotEmpty()) {
            item(key = "today") { SectionHeader(stringResource(R.string.scheduled_group_today)) }
            items(sections.today, key = { task -> "today-${task.id}" }) { task ->
                TaskCard(task, onEditRequested, onDeleteRequested, onPause, onResume, onRetry)
            }
        }
        if (sections.later.isNotEmpty()) {
            item(key = "later") { SectionHeader(stringResource(R.string.scheduled_group_later)) }
            items(sections.later, key = { task -> "later-${task.id}" }) { task ->
                TaskCard(task, onEditRequested, onDeleteRequested, onPause, onResume, onRetry)
            }
        }
        if (sections.paused.isNotEmpty()) {
            item(key = "paused") { SectionHeader(stringResource(R.string.scheduled_group_paused)) }
            items(sections.paused, key = { task -> "paused-${task.id}" }) { task ->
                TaskCard(task, onEditRequested, onDeleteRequested, onPause, onResume, onRetry)
            }
        }
        if (sections.needsAttention.isNotEmpty()) {
            item(key = "attention") { SectionHeader(stringResource(R.string.scheduled_group_attention)) }
            items(sections.needsAttention, key = { task -> "attention-${task.id}" }) { task ->
                TaskCard(task, onEditRequested, onDeleteRequested, onPause, onResume, onRetry)
            }
        }
    }
}

@Composable
private fun HistoryTab(state: ScheduledUiState) {
    if (!state.loading && state.runs.isEmpty()) {
        EmptyBlock(
            title = stringResource(R.string.scheduled_history_empty_title),
            body = stringResource(R.string.scheduled_history_empty_body),
        )
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(SarathiDimens.SpacingMd),
        verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm),
    ) {
        items(state.runs, key = { run -> run.id }) { run -> RunRow(run) }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = SarathiDimens.SpacingSm),
    )
}

@Composable
private fun TaskCard(
    task: ScheduledTask,
    onEditRequested: (ScheduledTask) -> Unit,
    onDeleteRequested: (ScheduledTask) -> Unit,
    onPause: (ScheduledTask) -> Unit,
    onResume: (ScheduledTask) -> Unit,
    onRetry: (ScheduledTask) -> Unit,
) {
    val context = LocalContext.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(
            modifier = Modifier.padding(SarathiDimens.SpacingMd),
            verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingXs),
        ) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text =
                    DateUtils.formatDateTime(
                        context,
                        task.triggerAt,
                        DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_SHOW_WEEKDAY,
                    ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(taskMetaRes(task)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            task.lastRunReason?.takeIf { task.needsRetry() }?.let { reason ->
                Text(
                    text = reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingXs)) {
                if (task.status == TaskStatus.PAUSED) {
                    TextButton(onClick = { onResume(task) }) {
                        Text(stringResource(R.string.scheduled_resume))
                    }
                } else if (task.status == TaskStatus.ACTIVE) {
                    TextButton(onClick = { onPause(task) }) {
                        Text(stringResource(R.string.scheduled_pause))
                    }
                }
                if (task.needsRetry()) {
                    TextButton(onClick = { onRetry(task) }) {
                        Text(stringResource(R.string.scheduled_retry))
                    }
                }
                TextButton(onClick = { onEditRequested(task) }) {
                    Text(stringResource(R.string.scheduled_edit))
                }
                TextButton(onClick = { onDeleteRequested(task) }) {
                    Text(stringResource(R.string.scheduled_delete))
                }
            }
        }
    }
}

@Composable
private fun RunRow(run: ScheduledTaskRun) {
    val context = LocalContext.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(
            modifier = Modifier.padding(SarathiDimens.SpacingMd),
            verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingXs),
        ) {
            Text(text = run.taskTitle, style = MaterialTheme.typography.titleSmall)
            Text(
                text =
                    stringResource(
                        R.string.scheduled_run_meta,
                        stringResource(runStatusRes(run.status)),
                        DateUtils.formatDateTime(
                            context,
                            run.ranAt,
                            DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME,
                        ),
                    ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            run.reason?.takeIf { it.isNotBlank() }?.let { reason ->
                Text(
                    text = reason,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun EmptyBlock(
    title: String,
    body: String,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(SarathiDimens.SpacingLg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = SarathiDimens.SpacingSm),
        )
    }
}

@Composable
private fun EditTaskDialog(
    title: String,
    recurrence: TaskRecurrence,
    onTitleChange: (String) -> Unit,
    onRecurrenceChange: (TaskRecurrence) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.scheduled_edit_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = onTitleChange,
                    label = { Text(stringResource(R.string.scheduled_edit_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = stringResource(R.string.scheduled_edit_repeat),
                    style = MaterialTheme.typography.labelLarge,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingXs)) {
                    TaskRecurrence.entries.forEach { option ->
                        FilterChip(
                            selected = recurrence == option,
                            onClick = { onRecurrenceChange(option) },
                            label = { Text(stringResource(option.labelRes())) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.scheduled_edit_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.scheduled_cancel))
            }
        },
    )
}

private fun TaskRecurrence.labelRes(): Int =
    when (this) {
        TaskRecurrence.ONCE -> R.string.scheduled_repeat_once
        TaskRecurrence.DAILY -> R.string.scheduled_repeat_daily
        TaskRecurrence.WEEKLY -> R.string.scheduled_repeat_weekly
        TaskRecurrence.WEEKDAYS -> R.string.scheduled_repeat_weekdays
    }

private fun taskMetaRes(task: ScheduledTask): Int =
    when {
        task.kind == TaskKind.AUTOMATION -> R.string.scheduled_meta_automation
        task.recurrence == TaskRecurrence.DAILY -> R.string.scheduled_meta_daily
        task.recurrence == TaskRecurrence.WEEKLY -> R.string.scheduled_meta_weekly
        task.recurrence == TaskRecurrence.WEEKDAYS -> R.string.scheduled_meta_weekdays
        else -> R.string.scheduled_meta_reminder
    }

private fun runStatusRes(status: ScheduledRunStatus): Int =
    when (status) {
        ScheduledRunStatus.SUCCEEDED -> R.string.scheduled_run_succeeded
        ScheduledRunStatus.BLOCKED -> R.string.scheduled_run_blocked
        ScheduledRunStatus.MISSED -> R.string.scheduled_run_missed
        ScheduledRunStatus.FAILED -> R.string.scheduled_run_failed
    }

@Preview(showBackground = true)
@Composable
internal fun ScheduledScreenPreview() {
    SarathiTheme(dynamicColor = false) {
        ScheduledScreen(
            state =
                ScheduledUiState(
                    loading = false,
                    sections =
                        ScheduledSections(
                            today =
                                listOf(
                                    ScheduledTask(
                                        id = 1,
                                        title = "drink water",
                                        triggerAt = 1_760_000_000_000,
                                    ),
                                ),
                        ),
                    runs =
                        listOf(
                            ScheduledTaskRun(
                                id = 1,
                                taskId = 1,
                                taskTitle = "drink water",
                                kind = TaskKind.REMINDER,
                                status = ScheduledRunStatus.SUCCEEDED,
                                reason = null,
                                scheduledFor = 1_760_000_000_000,
                                ranAt = 1_760_000_000_000,
                            ),
                        ),
                ),
            onBack = {},
            onTabChange = {},
            onDeleteRequested = {},
            onDeleteConfirmed = {},
            onDeleteCancelled = {},
            onEditRequested = {},
            onEditTitleChange = {},
            onEditRecurrenceChange = {},
            onEditConfirmed = {},
            onEditCancelled = {},
            onPause = {},
            onResume = {},
            onRetry = {},
            onNoticeShown = {},
        )
    }
}
