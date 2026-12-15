package com.quraeshi.sarathi.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quraeshi.sarathi.core.designsystem.theme.SarathiDimens
import com.quraeshi.sarathi.core.designsystem.theme.SarathiTheme

/** Screen listing exactly what the accessibility service can read right now. */
@Composable
fun ScreenDebugRoute(
    onBack: () -> Unit,
    viewModel: ScreenDebugViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ScreenDebugScreen(state = state, onBack = onBack, onRefresh = viewModel::refresh)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenDebugScreen(
    state: ScreenDebugUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.screen_debug_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.screen_debug_back),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.screen_debug_refresh),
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
                    .padding(innerPadding)
                    .padding(horizontal = SarathiDimens.SpacingLg),
            verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm),
        ) {
            Text(
                text = stringResource(R.string.screen_debug_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.loading) {
                CircularProgressIndicator()
            }
            state.error?.let { message ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                ) {
                    Text(text = message, modifier = Modifier.padding(SarathiDimens.SpacingMd))
                }
            }
            Text(
                text =
                    stringResource(
                        R.string.screen_debug_summary,
                        state.packageName ?: stringResource(R.string.screen_debug_unknown_app),
                        state.nodeCount,
                    ),
                style = MaterialTheme.typography.labelMedium,
            )
            if (state.isSecure) {
                Text(
                    text = stringResource(R.string.screen_debug_secure),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            LazyColumn(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(top = SarathiDimens.SpacingSm),
                contentPadding = PaddingValues(bottom = SarathiDimens.SpacingLg),
            ) {
                item {
                    SelectionContainer {
                        Text(
                            text =
                                state.text.ifBlank { stringResource(R.string.screen_debug_empty) },
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
internal fun ScreenDebugPreview() {
    SarathiTheme(dynamicColor = false) {
        ScreenDebugScreen(
            state =
                ScreenDebugUiState(
                    packageName = "com.android.settings",
                    nodeCount = 3,
                    text =
                        "[0] Settings (editable) @540,210\n" +
                            "[1] Search settings (clickable) @540,340\n" +
                            "[2] Battery @540,470",
                ),
            onBack = {},
            onRefresh = {},
        )
    }
}
