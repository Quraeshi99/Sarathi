package com.quraeshi.sarathi.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quraeshi.sarathi.core.data.repository.SoulNote
import com.quraeshi.sarathi.core.designsystem.component.OrbArt
import com.quraeshi.sarathi.core.designsystem.theme.SarathiDimens
import com.quraeshi.sarathi.core.designsystem.theme.SarathiTheme
import com.quraeshi.sarathi.core.model.profile.AssistantProfile
import com.quraeshi.sarathi.core.model.profile.AssistantRole
import com.quraeshi.sarathi.core.model.profile.AssistantTone

/** Stateful route for editing the assistant identity. */
@Composable
fun AssistantIdentityRoute(
    onBack: () -> Unit,
    viewModel: AssistantIdentityViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val savedMessage = stringResource(R.string.settings_identity_saved)

    LaunchedEffect(state.saved) {
        if (state.saved) {
            snackbarHostState.showSnackbar(savedMessage)
            viewModel.consumeSaved()
        }
    }

    val callbacks =
        remember(viewModel) {
            object : AssistantIdentityCallbacks {
                override fun onAssistantNameChange(value: String) = viewModel.onAssistantNameChange(value)

                override fun onRoleSelected(role: AssistantRole) = viewModel.onRoleSelected(role)

                override fun onToneSelected(tone: AssistantTone) = viewModel.onToneSelected(tone)

                override fun onUserPreferredNameChange(value: String) = viewModel.onUserPreferredNameChange(value)

                override fun onCustomInstructionsChange(value: String) = viewModel.onCustomInstructionsChange(value)

                override fun onSoulNoteDelete(note: SoulNote) = viewModel.onSoulNoteDelete(note)

                override fun onSave() = viewModel.onSave()
            }
        }

    AssistantIdentityScreen(
        state = state,
        callbacks = callbacks,
        onBack = onBack,
        snackbarHostState = snackbarHostState,
    )
}

/** Assistant identity editor with a live preview. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AssistantIdentityScreen(
    state: AssistantIdentityUiState,
    callbacks: AssistantIdentityCallbacks,
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_section_identity)) },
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
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        if (state.loading) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = SarathiDimens.SpacingLg, vertical = SarathiDimens.SpacingMd),
            verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingMd),
        ) {
            IdentityPreview(profile = state.profile)

            OutlinedTextField(
                value = state.profile.assistantName,
                onValueChange = callbacks::onAssistantNameChange,
                label = { Text(stringResource(R.string.settings_identity_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Text(
                text = stringResource(R.string.settings_identity_role),
                style = MaterialTheme.typography.titleSmall,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm),
                verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm),
            ) {
                AssistantRole.entries.forEach { role ->
                    FilterChip(
                        selected = state.profile.role == role,
                        onClick = { callbacks.onRoleSelected(role) },
                        label = { Text(role.label()) },
                        modifier = Modifier.heightIn(min = SarathiDimens.TouchTargetMin),
                    )
                }
            }

            Text(
                text = stringResource(R.string.settings_identity_tone),
                style = MaterialTheme.typography.titleSmall,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm),
                verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm),
            ) {
                AssistantTone.entries.forEach { tone ->
                    FilterChip(
                        selected = state.profile.tone == tone,
                        onClick = { callbacks.onToneSelected(tone) },
                        label = { Text(tone.label()) },
                        modifier = Modifier.heightIn(min = SarathiDimens.TouchTargetMin),
                    )
                }
            }

            OutlinedTextField(
                value = state.profile.userPreferredName,
                onValueChange = callbacks::onUserPreferredNameChange,
                label = { Text(stringResource(R.string.settings_identity_user_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = state.profile.customInstructions,
                onValueChange = callbacks::onCustomInstructionsChange,
                label = { Text(stringResource(R.string.settings_identity_instructions)) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )

            Text(
                text = stringResource(R.string.settings_identity_soul_rules),
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = stringResource(R.string.settings_identity_soul_rules_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.soulNotes.isEmpty()) {
                Text(
                    text = stringResource(R.string.settings_identity_soul_rules_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                state.soulNotes.forEach { note ->
                    SoulRuleRow(note = note, onDelete = callbacks::onSoulNoteDelete)
                }
            }

            Button(
                onClick = callbacks::onSave,
                enabled = !state.saving,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = SarathiDimens.TouchTargetMin),
            ) {
                if (state.saving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(SarathiDimens.SpacingLg),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(stringResource(R.string.settings_identity_save))
                }
            }
            Spacer(Modifier.height(SarathiDimens.SpacingMd))
            ContextPreviewCard(state)
            Spacer(Modifier.height(SarathiDimens.SpacingLg))
        }
    }
}

/**
 * Shows the prompt the model will receive, so a soul rule can be checked as soon as it is added.
 * It is built locally from the same assembler the provider call will use.
 */
@Composable
private fun ContextPreviewCard(state: AssistantIdentityUiState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(
            modifier = Modifier.padding(SarathiDimens.SpacingMd),
            verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingXs),
        ) {
            Text(
                text = stringResource(R.string.settings_identity_context_title),
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = stringResource(R.string.settings_identity_context_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.contextPreview.isBlank()) {
                Text(
                    text = stringResource(R.string.settings_identity_context_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    text = state.contextPreview,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 12,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text =
                        stringResource(
                            R.string.settings_identity_context_tokens,
                            state.contextTokens,
                            state.contextBudget,
                        ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (state.contextTrimmed > 0) {
                    Text(
                        text = stringResource(R.string.settings_identity_context_trimmed, state.contextTrimmed),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** One rule the chat added to the assistant's soul, with a delete action. */
@Composable
private fun SoulRuleRow(
    note: SoulNote,
    onDelete: (SoulNote) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            modifier =
                Modifier.padding(
                    start = SarathiDimens.SpacingMd,
                    top = SarathiDimens.SpacingXs,
                    bottom = SarathiDimens.SpacingXs,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = note.text,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { onDelete(note) }) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = stringResource(R.string.settings_identity_soul_delete),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun IdentityPreview(profile: AssistantProfile) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
            ),
    ) {
        Row(
            modifier = Modifier.padding(SarathiDimens.SpacingMd),
            horizontalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingMd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OrbArt(size = SarathiDimens.AvatarBubble)
            Column {
                Text(
                    text = profile.resolvedAssistantName,
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = "${profile.role.label()} · ${profile.tone.label()}",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text =
                        if (profile.userPreferredName.isBlank()) {
                            stringResource(R.string.settings_identity_preview_anonymous)
                        } else {
                            stringResource(
                                R.string.settings_identity_preview_greeting,
                                profile.userPreferredName,
                            )
                        },
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@StringRes
private fun AssistantRole.labelRes(): Int =
    when (this) {
        AssistantRole.PERSONAL_ASSISTANT -> R.string.settings_role_personal_assistant
        AssistantRole.STUDY_PARTNER -> R.string.settings_role_study_partner
        AssistantRole.COACH -> R.string.settings_role_coach
        AssistantRole.COMPANION -> R.string.settings_role_companion
        AssistantRole.CUSTOM -> R.string.settings_role_custom
    }

@StringRes
private fun AssistantTone.labelRes(): Int =
    when (this) {
        AssistantTone.FRIENDLY -> R.string.settings_tone_friendly
        AssistantTone.PROFESSIONAL -> R.string.settings_tone_professional
        AssistantTone.CALM -> R.string.settings_tone_calm
        AssistantTone.PLAYFUL -> R.string.settings_tone_playful
    }

@Composable
private fun AssistantRole.label(): String = stringResource(labelRes())

@Composable
private fun AssistantTone.label(): String = stringResource(labelRes())

@Preview(showBackground = true)
@Composable
internal fun AssistantIdentityPreview() {
    SarathiTheme(dynamicColor = false) {
        AssistantIdentityScreen(
            state =
                AssistantIdentityUiState(
                    loading = false,
                    profile =
                        AssistantProfile(
                            assistantName = "Sarathi",
                            role = AssistantRole.PERSONAL_ASSISTANT,
                            tone = AssistantTone.FRIENDLY,
                            userPreferredName = "Alex",
                        ),
                ),
            callbacks = PreviewIdentityCallbacks,
            onBack = {},
            snackbarHostState = SnackbarHostState(),
        )
    }
}

private object PreviewIdentityCallbacks : AssistantIdentityCallbacks {
    override fun onAssistantNameChange(value: String) = Unit

    override fun onRoleSelected(role: AssistantRole) = Unit

    override fun onToneSelected(tone: AssistantTone) = Unit

    override fun onUserPreferredNameChange(value: String) = Unit

    override fun onCustomInstructionsChange(value: String) = Unit

    override fun onSoulNoteDelete(note: SoulNote) = Unit

    override fun onSave() = Unit
}
