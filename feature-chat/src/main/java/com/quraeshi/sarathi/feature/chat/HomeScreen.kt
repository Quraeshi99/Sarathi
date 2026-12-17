package com.quraeshi.sarathi.feature.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quraeshi.sarathi.core.designsystem.component.OrbArt
import com.quraeshi.sarathi.core.designsystem.theme.SarathiDimens
import com.quraeshi.sarathi.core.designsystem.theme.SarathiTheme
import com.quraeshi.sarathi.core.model.schedule.TaskRecurrence

/** Home screen wired to the agent runtime. */
@Composable
fun HomeScreen(
    onOpenSettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeContent(
        state = state,
        onInputChange = viewModel::onInputChange,
        onSend = viewModel::onSend,
        onStop = viewModel::onStop,
        onMicClick = viewModel::onMicClick,
        onSuggestionSelected = viewModel::onSuggestionSelected,
        onNewChat = viewModel::onNewChat,
        onOpenSettings = onOpenSettings,
        onOpenAccessibilitySettings = onOpenAccessibilitySettings,
        onConfirm = viewModel::onApprove,
        onDecline = viewModel::onDecline,
        onThreadSwitcherOpen = viewModel::onThreadSwitcherOpen,
        onThreadSwitcherClose = viewModel::onThreadSwitcherClose,
        onThreadQueryChange = viewModel::onThreadQueryChange,
        onThreadSelected = viewModel::onThreadSelected,
        onNewSideChat = viewModel::onNewSideChat,
        onRenameThreadRequested = viewModel::onRenameThreadRequested,
        onRenameTextChange = viewModel::onRenameTextChange,
        onRenameConfirmed = viewModel::onRenameConfirmed,
        onRenameCancelled = viewModel::onRenameCancelled,
        onDeleteThread = viewModel::onDeleteThread,
        onMergeRequested = viewModel::onMergeRequested,
        onMergeToggle = viewModel::onMergeToggle,
        onMergeConfirmed = viewModel::onMergeConfirmed,
        onMergeDismissed = viewModel::onMergeDismissed,
        onReminderConfirm = viewModel::onReminderConfirm,
        onReminderDecline = viewModel::onReminderDecline,
        modifier = modifier,
    )
}

/** Stateless home content so previews and UI tests can drive every state directly. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeContent(
    state: HomeUiState,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
    onMicClick: () -> Unit,
    onSuggestionSelected: (String) -> Unit,
    onNewChat: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onConfirm: () -> Unit,
    onDecline: () -> Unit,
    onThreadSwitcherOpen: () -> Unit = {},
    onThreadSwitcherClose: () -> Unit = {},
    onThreadQueryChange: (String) -> Unit = {},
    onThreadSelected: (ThreadSummary) -> Unit = {},
    onNewSideChat: () -> Unit = {},
    onRenameThreadRequested: (ThreadSummary) -> Unit = {},
    onRenameTextChange: (String) -> Unit = {},
    onRenameConfirmed: () -> Unit = {},
    onRenameCancelled: () -> Unit = {},
    onDeleteThread: (ThreadSummary) -> Unit = {},
    onMergeRequested: () -> Unit = {},
    onMergeToggle: (Long) -> Unit = {},
    onMergeConfirmed: () -> Unit = {},
    onMergeDismissed: () -> Unit = {},
    onReminderConfirm: () -> Unit = {},
    onReminderDecline: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = state.currentThreadTitle.ifBlank { stringResource(R.string.home_title) },
                        maxLines = 1,
                    )
                },
                actions = {
                    if (state.currentThreadIsSide && state.messages.isNotEmpty()) {
                        TextButton(onClick = onMergeRequested) {
                            Text(stringResource(R.string.home_merge))
                        }
                    }
                    IconButton(onClick = onThreadSwitcherOpen) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.List,
                            contentDescription = stringResource(R.string.home_threads),
                        )
                    }
                    IconButton(onClick = onNewChat) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = stringResource(R.string.home_new_chat),
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.home_settings),
                        )
                    }
                },
            )
        },
        bottomBar = {
            AssistantBar(
                input = state.input,
                listening = state.listening,
                onInputChange = onInputChange,
                onSend = onSend,
                onStop = onStop,
                onMicClick = onMicClick,
            )
        },
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
        ) {
            if (!state.accessibilityEnabled) {
                AccessibilityGuide(onOpenAccessibilitySettings = onOpenAccessibilitySettings)
            }
            if (state.messages.isEmpty()) {
                EmptyConversation(
                    onSuggestionSelected = onSuggestionSelected,
                    modifier = Modifier.weight(1f),
                )
            } else {
                LazyColumn(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    contentPadding = PaddingValues(SarathiDimens.SpacingMd),
                    verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm),
                ) {
                    items(items = state.messages, key = { message -> message.id }) { message ->
                        MessageBubble(message = message)
                    }
                    if (state.steps.isNotEmpty()) {
                        item {
                            StepLog(
                                entries = state.steps,
                                modifier = Modifier.padding(top = SarathiDimens.SpacingSm),
                            )
                        }
                    }
                }
            }
        }
    }

    state.pendingConfirmation?.let { confirmation ->
        ConfirmationDialog(
            confirmation = confirmation,
            onConfirm = onConfirm,
            onDecline = onDecline,
        )
    }
    state.pendingReminder?.let { reminder ->
        ReminderConfirmationDialog(
            reminder = reminder,
            onConfirm = onReminderConfirm,
            onDecline = onReminderDecline,
        )
    }
    if (state.switcherOpen) {
        ThreadSwitcherDialog(
            threads = state.threads,
            currentThreadId = state.currentThreadId,
            query = state.threadQuery,
            onQueryChange = onThreadQueryChange,
            onSelected = onThreadSelected,
            onNewSideChat = onNewSideChat,
            onRenameRequested = onRenameThreadRequested,
            onDelete = onDeleteThread,
            onDismiss = onThreadSwitcherClose,
        )
    }
    state.pendingRename?.let {
        RenameThreadDialog(
            text = state.renameText,
            onTextChange = onRenameTextChange,
            onConfirm = onRenameConfirmed,
            onDismiss = onRenameCancelled,
        )
    }
    if (state.mergeOpen) {
        MergeDialog(
            messages = state.messages,
            selected = state.mergeSelected,
            onToggle = onMergeToggle,
            onConfirm = onMergeConfirmed,
            onDismiss = onMergeDismissed,
        )
    }
}

@Composable
private fun ThreadSwitcherDialog(
    threads: List<ThreadSummary>,
    currentThreadId: Long?,
    query: String,
    onQueryChange: (String) -> Unit,
    onSelected: (ThreadSummary) -> Unit,
    onNewSideChat: () -> Unit,
    onRenameRequested: (ThreadSummary) -> Unit,
    onDelete: (ThreadSummary) -> Unit,
    onDismiss: () -> Unit,
) {
    val visible =
        threads.filter { thread ->
            query.isBlank() || thread.title.contains(query.trim(), ignoreCase = true)
        }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.home_threads)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = { Text(stringResource(R.string.home_thread_search)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(onClick = onNewSideChat) {
                    Text(stringResource(R.string.home_thread_new_side))
                }
                LazyColumn(modifier = Modifier.heightIn(max = THREAD_LIST_MAX_HEIGHT)) {
                    items(visible, key = { thread -> thread.id }) { thread ->
                        ThreadRow(
                            thread = thread,
                            selected = thread.id == currentThreadId,
                            onSelected = { onSelected(thread) },
                            onRename = { onRenameRequested(thread) },
                            onDelete = { onDelete(thread) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.home_thread_close)) }
        },
    )
}

@Composable
private fun ThreadRow(
    thread: ThreadSummary,
    selected: Boolean,
    onSelected: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onSelected)
                .padding(vertical = SarathiDimens.SpacingXs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = thread.title.ifBlank { stringResource(R.string.chat_main_title) },
                style = MaterialTheme.typography.bodyMedium,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            if (thread.isSideThread) {
                Text(
                    text = stringResource(R.string.home_thread_side_badge),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        IconButton(onClick = onRename) {
            Icon(
                imageVector = Icons.Filled.Edit,
                contentDescription = stringResource(R.string.home_thread_rename),
            )
        }
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Filled.Delete,
                contentDescription = stringResource(R.string.home_thread_delete),
            )
        }
    }
}

@Composable
private fun RenameThreadDialog(
    text: String,
    onTextChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.home_thread_rename_title)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = onTextChange,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.home_thread_rename_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.home_merge_cancel)) }
        },
    )
}

@Composable
private fun MergeDialog(
    messages: List<ChatMessage>,
    selected: Set<Long>,
    onToggle: (Long) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.home_merge_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm)) {
                Text(
                    text = stringResource(R.string.home_merge_body),
                    style = MaterialTheme.typography.bodySmall,
                )
                if (messages.isEmpty()) {
                    Text(
                        text = stringResource(R.string.home_merge_empty),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = THREAD_LIST_MAX_HEIGHT)) {
                        items(messages, key = { message -> message.id }) { message ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = message.id in selected,
                                    onCheckedChange = { onToggle(message.id) },
                                )
                                Text(
                                    text = message.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 2,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = selected.isNotEmpty()) {
                Text(stringResource(R.string.home_merge_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.home_merge_cancel)) }
        },
    )
}

@Composable
private fun ReminderConfirmationDialog(
    reminder: PendingReminder,
    onConfirm: () -> Unit,
    onDecline: () -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val flags =
        android.text.format.DateUtils.FORMAT_SHOW_DATE or
            android.text.format.DateUtils.FORMAT_SHOW_TIME or
            android.text.format.DateUtils.FORMAT_SHOW_WEEKDAY
    val whenText =
        android.text.format.DateUtils
            .formatDateTime(context, reminder.triggerAt, flags)
    val repeatText =
        stringResource(
            when (reminder.recurrence) {
                TaskRecurrence.ONCE -> R.string.home_reminder_repeat_once
                TaskRecurrence.DAILY -> R.string.home_reminder_repeat_daily
                TaskRecurrence.WEEKLY -> R.string.home_reminder_repeat_weekly
                TaskRecurrence.WEEKDAYS -> R.string.home_reminder_repeat_weekdays
            },
        )
    AlertDialog(
        onDismissRequest = onDecline,
        title = { Text(stringResource(R.string.home_reminder_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm)) {
                Text(text = reminder.title, style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = stringResource(R.string.home_reminder_when, whenText),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(text = repeatText, style = MaterialTheme.typography.labelLarge)
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.home_reminder_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDecline) {
                Text(stringResource(R.string.home_reminder_cancel))
            }
        },
    )
}

private val THREAD_LIST_MAX_HEIGHT = 320.dp

@Composable
private fun ConfirmationDialog(
    confirmation: PendingConfirmation,
    onConfirm: () -> Unit,
    onDecline: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDecline,
        title = { Text(stringResource(R.string.home_confirm_title)) },
        text = {
            Column {
                Text(confirmation.reason)
                Text(
                    text = stringResource(R.string.home_confirm_step, confirmation.step + 1),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = SarathiDimens.SpacingSm),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.home_confirm_approve)) }
        },
        dismissButton = {
            TextButton(onClick = onDecline) { Text(stringResource(R.string.home_confirm_decline)) }
        },
    )
}

@Composable
private fun AccessibilityGuide(onOpenAccessibilitySettings: () -> Unit) {
    Card(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = SarathiDimens.SpacingMd, vertical = SarathiDimens.SpacingXs),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(modifier = Modifier.padding(SarathiDimens.SpacingMd)) {
            Text(
                text = stringResource(R.string.home_accessibility_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.home_accessibility_intro),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = SarathiDimens.SpacingXs),
            )
            GuideStep(stringResource(R.string.home_accessibility_step_open))
            GuideStep(stringResource(R.string.home_accessibility_step_find))
            GuideStep(stringResource(R.string.home_accessibility_step_allow))
            Button(
                onClick = onOpenAccessibilitySettings,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(top = SarathiDimens.SpacingMd)
                        .heightIn(min = SarathiDimens.TouchTargetMin),
            ) {
                Text(stringResource(R.string.home_accessibility_open))
            }
            Text(
                text = stringResource(R.string.home_accessibility_tip),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = SarathiDimens.SpacingSm),
            )
            Text(
                text = stringResource(R.string.home_accessibility_note),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = SarathiDimens.SpacingXs),
            )
        }
    }
}

@Composable
private fun GuideStep(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(top = SarathiDimens.SpacingSm),
    )
}

@Composable
private fun EmptyConversation(
    onSuggestionSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SarathiDimens.SpacingLg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        OrbArt(size = SarathiDimens.AvatarLive)
        Spacer(Modifier.heightIn(min = SarathiDimens.SpacingLg))
        Text(
            text = stringResource(R.string.home_empty_title),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.heightIn(min = SarathiDimens.SpacingSm))
        Text(
            text = stringResource(R.string.home_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.heightIn(min = SarathiDimens.SpacingLg))
        val screenSuggestion = stringResource(R.string.home_suggestion_screen)
        val youtubeSuggestion = stringResource(R.string.home_suggestion_youtube)
        val remindSuggestion = stringResource(R.string.home_suggestion_remind)
        SuggestionChip(
            onClick = { onSuggestionSelected(screenSuggestion) },
            label = { Text(screenSuggestion) },
            modifier = Modifier.heightIn(min = SarathiDimens.TouchTargetMin),
        )
        SuggestionChip(
            onClick = { onSuggestionSelected(youtubeSuggestion) },
            label = { Text(youtubeSuggestion) },
            modifier = Modifier.heightIn(min = SarathiDimens.TouchTargetMin),
        )
        SuggestionChip(
            onClick = { onSuggestionSelected(remindSuggestion) },
            label = { Text(remindSuggestion) },
            modifier = Modifier.heightIn(min = SarathiDimens.TouchTargetMin),
        )
        Spacer(Modifier.heightIn(min = SarathiDimens.SpacingLg))
    }
}

@Composable
private fun MessageBubble(message: ChatMessage) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = SarathiDimens.SpacingXs),
        horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start,
    ) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color =
                if (message.fromUser) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                },
            contentColor =
                if (message.fromUser) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.widthIn(max = 320.dp),
        ) {
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(SarathiDimens.SpacingMd),
            )
        }
    }
}

/** Ordered step log with a status icon for each entry. */
@Composable
fun StepLog(
    entries: List<StepEntry>,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            ),
    ) {
        Column(modifier = Modifier.padding(SarathiDimens.SpacingMd)) {
            Text(
                text = stringResource(R.string.home_steps_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            entries.forEach { entry ->
                Row(
                    modifier = Modifier.padding(top = SarathiDimens.SpacingSm),
                    horizontalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = entry.status.icon(),
                        contentDescription = null,
                        tint = entry.status.tint(),
                        modifier = Modifier.width(SarathiDimens.SpacingLg),
                    )
                    Text(text = entry.label, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

private fun StepStatus.icon() =
    when (this) {
        StepStatus.DONE -> Icons.Filled.CheckCircle
        StepStatus.FAILED -> Icons.Filled.Warning
        StepStatus.PENDING -> Icons.Filled.Refresh
    }

@Composable
private fun StepStatus.tint() =
    when (this) {
        StepStatus.DONE -> MaterialTheme.colorScheme.primary
        StepStatus.FAILED -> MaterialTheme.colorScheme.error
        StepStatus.PENDING -> MaterialTheme.colorScheme.onSurfaceVariant
    }

@Composable
private fun AssistantBar(
    input: String,
    listening: Boolean,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
    onMicClick: () -> Unit,
) {
    Surface(tonalElevation = 3.dp) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .navigationBarsPadding(),
        ) {
            if (listening) {
                Text(
                    text = stringResource(R.string.home_voice_placeholder),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier =
                        Modifier.padding(
                            horizontal = SarathiDimens.SpacingMd,
                            vertical = SarathiDimens.SpacingXs,
                        ),
                )
            }
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = SarathiDimens.SpacingMd, vertical = SarathiDimens.SpacingSm),
                horizontalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = onInputChange,
                    modifier =
                        Modifier
                            .weight(1f)
                            .testTag(COMMAND_FIELD_TAG),
                    placeholder = { Text(stringResource(R.string.home_input_placeholder)) },
                    maxLines = 4,
                    shape = RoundedCornerShape(SarathiDimens.PillCorner),
                )
                IconButton(onClick = onMicClick) {
                    MicIcon(
                        contentDescription =
                            stringResource(
                                if (listening) R.string.home_mic_active else R.string.home_mic,
                            ),
                    )
                }
                if (listening) {
                    IconButton(onClick = onStop) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.home_stop),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                } else {
                    IconButton(onClick = onSend, enabled = input.isNotBlank()) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = stringResource(R.string.home_send),
                        )
                    }
                }
            }
        }
    }
}

/** Stable handle used by Compose UI tests. */
const val COMMAND_FIELD_TAG = "sarathi_command_field"

@Preview(showBackground = true)
@Composable
internal fun HomeEmptyPreview() {
    SarathiTheme(dynamicColor = false) {
        HomeContent(
            state = HomeUiState(accessibilityEnabled = true),
            onInputChange = {},
            onSend = {},
            onStop = {},
            onMicClick = {},
            onSuggestionSelected = {},
            onNewChat = {},
            onOpenSettings = {},
            onOpenAccessibilitySettings = {},
            onConfirm = {},
            onDecline = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
internal fun HomeConversationPreview() {
    SarathiTheme(dynamicColor = false) {
        HomeContent(
            state =
                HomeUiState(
                    messages =
                        listOf(
                            ChatMessage(1, "Open YouTube and search for lofi music", fromUser = true),
                            ChatMessage(2, "Opened com.google.android.youtube", fromUser = false),
                        ),
                    steps =
                        listOf(
                            StepEntry("Opened com.google.android.youtube", StepStatus.DONE),
                            StepEntry("Searched for \"lofi music\"", StepStatus.PENDING),
                            StepEntry("Tapped Send", StepStatus.FAILED),
                        ),
                    accessibilityEnabled = true,
                ),
            onInputChange = {},
            onSend = {},
            onStop = {},
            onMicClick = {},
            onSuggestionSelected = {},
            onNewChat = {},
            onOpenSettings = {},
            onOpenAccessibilitySettings = {},
            onConfirm = {},
            onDecline = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
internal fun HomeConfirmationPreview() {
    SarathiTheme(dynamicColor = false) {
        HomeContent(
            state =
                HomeUiState(
                    messages = listOf(ChatMessage(1, "tap Send", fromUser = true)),
                    pendingConfirmation =
                        PendingConfirmation(step = 0, reason = "This looks like a \"send\" action."),
                    accessibilityEnabled = true,
                ),
            onInputChange = {},
            onSend = {},
            onStop = {},
            onMicClick = {},
            onSuggestionSelected = {},
            onNewChat = {},
            onOpenSettings = {},
            onOpenAccessibilitySettings = {},
            onConfirm = {},
            onDecline = {},
        )
    }
}
