package com.quraeshi.sarathi.feature.chat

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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.quraeshi.sarathi.core.designsystem.component.OrbArt
import com.quraeshi.sarathi.core.designsystem.theme.SarathiDimens
import com.quraeshi.sarathi.core.designsystem.theme.SarathiTheme

/** A single conversation message in the local shell. */
data class ChatMessage(
    val id: Long,
    val text: String,
    val fromUser: Boolean,
)

/** Status of one agent step shown in the step log. */
enum class StepStatus {
    DONE,
    PENDING,
}

/** One entry in the ordered agent step log. */
data class StepEntry(
    val label: String,
    val status: StepStatus,
)

/** Callbacks raised by the stateless home content. */
interface HomeCallbacks {
    fun onInputChange(value: String)

    fun onSend()

    fun onStop()

    fun onMicClick()

    fun onSuggestionSelected(text: String)

    fun onOpenSettings()
}

/** Root home screen with assistant bar, empty state, and step log. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var input by rememberSaveable { mutableStateOf("") }
    var listening by remember { mutableStateOf(false) }
    val messages = remember { mutableStateListOf<ChatMessage>() }
    val steps = remember { mutableStateListOf<StepEntry>() }
    var nextId by remember { mutableStateOf(0L) }
    val notConnectedMessage = stringResource(R.string.home_agent_not_connected)
    val stepCaptured = stringResource(R.string.home_step_captured)
    val stepPending = stringResource(R.string.home_step_agent_pending)

    val callbacks =
        remember(onOpenSettings, notConnectedMessage, stepCaptured, stepPending) {
            object : HomeCallbacks {
                override fun onInputChange(value: String) {
                    input = value
                }

                override fun onSend() {
                    val text = input.trim()
                    if (text.isEmpty()) {
                        return
                    }
                    messages += ChatMessage(id = nextId++, text = text, fromUser = true)
                    messages +=
                        ChatMessage(
                            id = nextId++,
                            text = notConnectedMessage,
                            fromUser = false,
                        )
                    steps.clear()
                    steps += StepEntry(label = stepCaptured, status = StepStatus.DONE)
                    steps += StepEntry(label = stepPending, status = StepStatus.PENDING)
                    input = ""
                }

                override fun onStop() {
                    listening = false
                }

                override fun onMicClick() {
                    listening = !listening
                }

                override fun onSuggestionSelected(text: String) {
                    input = text
                }

                override fun onOpenSettings() {
                    onOpenSettings()
                }
            }
        }

    HomeContent(
        messages = messages,
        input = input,
        listening = listening,
        steps = steps,
        callbacks = callbacks,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeContent(
    messages: List<ChatMessage>,
    input: String,
    listening: Boolean,
    steps: List<StepEntry>,
    callbacks: HomeCallbacks,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.home_title)) },
                actions = {
                    IconButton(onClick = callbacks::onOpenSettings) {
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
                input = input,
                listening = listening,
                onInputChange = callbacks::onInputChange,
                onSend = callbacks::onSend,
                onStop = callbacks::onStop,
                onMicClick = callbacks::onMicClick,
            )
        },
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
        ) {
            if (messages.isEmpty()) {
                EmptyConversation(
                    onSuggestionSelected = callbacks::onSuggestionSelected,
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
                    items(items = messages, key = { message -> message.id }) { message ->
                        MessageBubble(message = message)
                    }
                    if (steps.isNotEmpty()) {
                        item {
                            StepLog(entries = steps, modifier = Modifier.padding(top = SarathiDimens.SpacingSm))
                        }
                    }
                }
            }
        }
    }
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
                    MaterialTheme.colorScheme.surfaceVariant
                },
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
                        imageVector =
                            if (entry.status == StepStatus.DONE) {
                                Icons.Filled.CheckCircle
                            } else {
                                Icons.Filled.Refresh
                            },
                        contentDescription = null,
                        tint =
                            if (entry.status == StepStatus.DONE) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        modifier = Modifier.width(SarathiDimens.SpacingLg),
                    )
                    Text(text = entry.label, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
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
                    modifier = Modifier.weight(1f),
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

@Preview(showBackground = true)
@Composable
internal fun HomeEmptyPreview() {
    SarathiTheme(dynamicColor = false) {
        HomeContent(
            messages = emptyList(),
            input = "",
            listening = false,
            steps = emptyList(),
            callbacks = PreviewHomeCallbacks,
        )
    }
}

@Preview(showBackground = true)
@Composable
internal fun HomeConversationPreview() {
    val notConnected = stringResource(R.string.home_agent_not_connected)
    val captured = stringResource(R.string.home_step_captured)
    val pending = stringResource(R.string.home_step_agent_pending)
    SarathiTheme(dynamicColor = false) {
        HomeContent(
            messages =
                listOf(
                    ChatMessage(1, "Open YouTube and search for lofi music", fromUser = true),
                    ChatMessage(2, notConnected, fromUser = false),
                ),
            input = "",
            listening = false,
            steps =
                listOf(
                    StepEntry(captured, StepStatus.DONE),
                    StepEntry(pending, StepStatus.PENDING),
                ),
            callbacks = PreviewHomeCallbacks,
        )
    }
}

private object PreviewHomeCallbacks : HomeCallbacks {
    override fun onInputChange(value: String) = Unit

    override fun onSend() = Unit

    override fun onStop() = Unit

    override fun onMicClick() = Unit

    override fun onSuggestionSelected(text: String) = Unit

    override fun onOpenSettings() = Unit
}
