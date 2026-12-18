package com.quraeshi.sarathi.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.quraeshi.sarathi.core.designsystem.theme.SarathiDimens
import com.quraeshi.sarathi.core.designsystem.theme.SarathiTheme

/** Read-only summary of what leaves the phone and what stays local. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataFlowScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.data_flow_title)) },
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
                    text = stringResource(R.string.data_flow_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item {
                FlowCard(
                    title = stringResource(R.string.data_flow_leaves_title),
                    lines =
                        listOf(
                            stringResource(R.string.data_flow_leaves_1),
                            stringResource(R.string.data_flow_leaves_2),
                            stringResource(R.string.data_flow_leaves_3),
                        ),
                )
            }
            item {
                FlowCard(
                    title = stringResource(R.string.data_flow_local_title),
                    lines =
                        listOf(
                            stringResource(R.string.data_flow_local_1),
                            stringResource(R.string.data_flow_local_2),
                            stringResource(R.string.data_flow_local_3),
                        ),
                )
            }
            item {
                FlowCard(
                    title = stringResource(R.string.data_flow_exports_title),
                    lines = listOf(stringResource(R.string.data_flow_exports_body)),
                )
            }
            item {
                FlowCard(
                    title = stringResource(R.string.data_flow_vault_title),
                    lines = listOf(stringResource(R.string.data_flow_vault_body)),
                )
            }
            item {
                FlowCard(
                    title = stringResource(R.string.data_flow_providers_title),
                    lines = listOf(stringResource(R.string.data_flow_providers_body)),
                )
            }
            item {
                Text(
                    text = stringResource(R.string.data_flow_never),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun FlowCard(
    title: String,
    lines: List<String>,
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
            verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingXs),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            lines.forEach { line ->
                Text(
                    text = "• $line",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
internal fun DataFlowScreenPreview() {
    SarathiTheme(dynamicColor = false) {
        DataFlowScreen(onBack = {})
    }
}
