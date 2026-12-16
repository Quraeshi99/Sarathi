package com.quraeshi.sarathi.feature.chat

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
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
        onMemoryUndo = viewModel::onMemoryUndo,
        onMemoryDismiss = viewModel::onMemoryDismiss,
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
    onMemoryUndo: () -> Unit = {},
    onMemoryDismiss: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.home_title)) },
                actions = {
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
            state.memoryNotice?.let { notice ->
                MemoryNoticeCard(
                    notice = notice,
                    onUndo = onMemoryUndo,
                    onDismiss = onMemoryDismiss,
                )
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
}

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

/**
 * Confirms what a "remember ..." message stored.
 *
 * It shows the exact text that reached the database, because the redactor may have replaced part
 * of it, and it offers an undo while the confirmation is still on screen.
 */
@Composable
private fun MemoryNoticeCard(
    notice: MemoryNotice,
    onUndo: () -> Unit,
    onDismiss: () -> Unit,
) {
    Card(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = SarathiDimens.SpacingMd, vertical = SarathiDimens.SpacingXs),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(modifier = Modifier.padding(SarathiDimens.SpacingMd)) {
            Text(
                text =
                    stringResource(
                        if (notice.saved) {
                            R.string.home_memory_saved_title
                        } else {
                            R.string.home_memory_rejected_title
                        },
                    ),
                style = MaterialTheme.typography.titleSmall,
            )
            if (notice.text.isNotEmpty()) {
                Text(
                    text = notice.text,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = SarathiDimens.SpacingXs),
                )
            }
            if (notice.redacted) {
                Text(
                    text = stringResource(R.string.home_memory_masked),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = SarathiDimens.SpacingXs),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                if (notice.saved) {
                    TextButton(onClick = onUndo) {
                        Text(stringResource(R.string.home_memory_undo))
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.home_memory_dismiss))
                }
            }
        }
    }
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
internal fun HomeMemoryNoticePreview() {
    SarathiTheme(dynamicColor = false) {
        HomeContent(
            state =
                HomeUiState(
                    messages =
                        listOf(
                            ChatMessage(1, "remember that I like filter coffee", fromUser = true),
                            ChatMessage(2, "Saved to memory.", fromUser = false),
                        ),
                    accessibilityEnabled = true,
                    memoryNotice =
                        MemoryNotice(
                            memoryId = 7,
                            text = "I like filter coffee",
                            redacted = false,
                        ),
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
