package com.quraeshi.sarathi.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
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
import com.quraeshi.sarathi.core.designsystem.theme.SarathiDimens
import com.quraeshi.sarathi.core.designsystem.theme.SarathiTheme
import com.quraeshi.sarathi.core.model.domain.RoutingMode
import com.quraeshi.sarathi.core.model.provider.ProviderCapability
import com.quraeshi.sarathi.core.model.provider.ProviderRegistry
import com.quraeshi.sarathi.core.model.provider.ProviderRoute
import com.quraeshi.sarathi.core.model.provider.RouteBlockReason
import com.quraeshi.sarathi.core.model.settings.ProviderSelection
import com.quraeshi.sarathi.core.model.settings.UserSettings

/** Settings route for routing mode, presets, provider choice, models, and voices. */
@Composable
fun ModelsRoute(
    onBack: () -> Unit,
    viewModel: ModelsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ModelsScreen(
        state = state,
        onBack = onBack,
        onRoutingModeChange = viewModel::setRoutingMode,
        onPresetApply = viewModel::applyPreset,
        onConversationProviderChange = viewModel::selectConversationProvider,
        onActionProviderChange = viewModel::selectActionProvider,
        onConversationModelChange = viewModel::setConversationModel,
        onActionModelChange = viewModel::setActionModel,
        onNoticeShown = viewModel::clearNotice,
    )
}

/** Model and voice selection screen with independent conversation and action providers. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelsScreen(
    state: ModelsUiState,
    onBack: () -> Unit,
    onRoutingModeChange: (RoutingMode) -> Unit,
    onPresetApply: (com.quraeshi.sarathi.core.model.provider.ProviderPreset) -> Unit,
    onConversationProviderChange: (String) -> Unit,
    onActionProviderChange: (String) -> Unit,
    onConversationModelChange: (String) -> Unit,
    onActionModelChange: (String) -> Unit,
    onNoticeShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.models_title)) },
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
                    text = stringResource(R.string.models_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item {
                ModelsNoticeRow(notice = state.notice, onDismiss = onNoticeShown)
            }
            item {
                SectionCard(title = stringResource(R.string.models_routing_title)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm)) {
                        FilterChip(
                            selected = state.routingMode == RoutingMode.DUAL_BRAIN,
                            onClick = { onRoutingModeChange(RoutingMode.DUAL_BRAIN) },
                            label = { Text(stringResource(R.string.models_dual_brain)) },
                        )
                        FilterChip(
                            selected = state.routingMode == RoutingMode.SINGLE_MODEL,
                            onClick = { onRoutingModeChange(RoutingMode.SINGLE_MODEL) },
                            label = { Text(stringResource(R.string.models_single_model)) },
                        )
                    }
                    if (state.routingMode == RoutingMode.SINGLE_MODEL || state.route?.warning != null) {
                        Text(
                            text = stringResource(R.string.models_single_warning),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    RouteStatus(route = state.route)
                }
            }
            item {
                SectionCard(title = stringResource(R.string.models_presets_title)) {
                    ProviderRegistry.presets.forEach { preset ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = preset.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = preset.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(onClick = { onPresetApply(preset) }) {
                                Text(stringResource(R.string.models_apply))
                            }
                        }
                    }
                }
            }
            item {
                SectionCard(title = stringResource(R.string.models_conversation_title)) {
                    ProviderChooser(
                        capability = ProviderCapability.CONVERSATION,
                        selectedProviderId = state.voiceProvider.providerId,
                        unsupportedLabel = stringResource(R.string.models_unsupported_conv),
                        onSelect = onConversationProviderChange,
                    )
                    ModelField(
                        selection = state.voiceProvider,
                        voiceLabel =
                            if (state.voiceProvider.providerId.isNotBlank()) {
                                ProviderRegistry.find(state.voiceProvider.providerId)?.defaultVoice
                            } else {
                                null
                            },
                        onModelChange = onConversationModelChange,
                    )
                }
            }
            item {
                SectionCard(title = stringResource(R.string.models_action_title)) {
                    if (state.routingMode == RoutingMode.SINGLE_MODEL) {
                        Text(
                            text = stringResource(R.string.models_single_warning),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    ProviderChooser(
                        capability = ProviderCapability.ACTION_PLANNING,
                        selectedProviderId =
                            if (state.routingMode == RoutingMode.SINGLE_MODEL) {
                                state.voiceProvider.providerId
                            } else {
                                state.actionProvider.providerId
                            },
                        unsupportedLabel = stringResource(R.string.models_unsupported_action),
                        enabled = state.routingMode == RoutingMode.DUAL_BRAIN,
                        onSelect = onActionProviderChange,
                    )
                    if (state.routingMode == RoutingMode.DUAL_BRAIN) {
                        ModelField(
                            selection = state.actionProvider,
                            voiceLabel = null,
                            onModelChange = onActionModelChange,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModelsNoticeRow(
    notice: ModelsNotice?,
    onDismiss: () -> Unit,
) {
    if (notice == null) {
        return
    }
    val text =
        stringResource(
            when (notice) {
                ModelsNotice.UPDATED -> R.string.models_notice_updated
                ModelsNotice.UNSUPPORTED_CONVERSATION -> R.string.models_notice_conv
                ModelsNotice.UNSUPPORTED_ACTIONS -> R.string.models_notice_actions
            },
        )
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
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit,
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
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun ProviderChooser(
    capability: ProviderCapability,
    selectedProviderId: String,
    unsupportedLabel: String,
    onSelect: (String) -> Unit,
    enabled: Boolean = true,
) {
    ProviderRegistry.providers.forEach { descriptor ->
        val supported = descriptor.supports(capability)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(
                selected = descriptor.id == selectedProviderId,
                onClick = { onSelect(descriptor.id) },
                enabled = enabled && supported,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(text = descriptor.displayName, style = MaterialTheme.typography.bodyLarge)
                if (!supported) {
                    Text(
                        text = unsupportedLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun ModelField(
    selection: ProviderSelection,
    voiceLabel: String?,
    onModelChange: (String) -> Unit,
) {
    val descriptor = ProviderRegistry.find(selection.providerId)
    OutlinedTextField(
        value = selection.modelId,
        onValueChange = onModelChange,
        label = { Text(stringResource(R.string.models_model_label)) },
        singleLine = true,
        enabled = descriptor != null,
        modifier = Modifier.fillMaxWidth(),
    )
    descriptor?.let { provider ->
        Text(
            text = stringResource(R.string.models_default_models),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm)) {
            provider.defaultModels.forEach { model ->
                FilterChip(
                    selected = selection.modelId == model,
                    onClick = { onModelChange(model) },
                    label = { Text(model) },
                )
            }
        }
        Text(
            text =
                if (voiceLabel != null) {
                    stringResource(R.string.models_voice_label, voiceLabel)
                } else {
                    stringResource(R.string.models_voice_none)
                },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RouteStatus(route: com.quraeshi.sarathi.core.model.provider.SessionRoute?) {
    if (route == null) {
        return
    }
    val conversation = routeLabel(route.conversation)
    val action = routeLabel(route.action)
    Text(
        text =
            if (route.ready) {
                stringResource(R.string.models_route_ready, conversation, action)
            } else {
                stringResource(R.string.models_route_unconfigured)
            },
        style = MaterialTheme.typography.bodySmall,
        color =
            if (route.ready) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
    )
}

@Composable
private fun routeLabel(route: ProviderRoute): String =
    when (route) {
        is ProviderRoute.Ready -> route.modelId.ifBlank { route.provider.displayName }
        is ProviderRoute.Unconfigured ->
            when (route.reason) {
                RouteBlockReason.NOT_CONFIGURED -> stringResource(R.string.models_route_unconfigured)
                RouteBlockReason.UNKNOWN_PROVIDER -> stringResource(R.string.models_route_unknown)
                RouteBlockReason.UNSUPPORTED_CAPABILITY -> stringResource(R.string.models_route_unsupported)
            }
    }

@Preview(showBackground = true)
@Composable
internal fun ModelsScreenPreview() {
    val settings =
        UserSettings(
            voiceProvider = ProviderSelection(ProviderRegistry.GEMINI_LIVE, "gemini-2.5-flash"),
            actionProvider = ProviderSelection(ProviderRegistry.OPENROUTER, "openai/gpt-4o-mini"),
        )
    SarathiTheme(dynamicColor = false) {
        ModelsScreen(
            state =
                ModelsUiState(
                    loading = false,
                    voiceProvider = settings.voiceProvider,
                    actionProvider = settings.actionProvider,
                    routingMode = settings.routingMode,
                    route =
                        com.quraeshi.sarathi.core.model.provider.ProviderRouter
                            .session(settings),
                ),
            onBack = {},
            onRoutingModeChange = {},
            onPresetApply = {},
            onConversationProviderChange = {},
            onActionProviderChange = {},
            onConversationModelChange = {},
            onActionModelChange = {},
            onNoticeShown = {},
        )
    }
}
