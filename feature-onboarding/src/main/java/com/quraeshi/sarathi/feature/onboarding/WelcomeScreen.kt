package com.quraeshi.sarathi.feature.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.quraeshi.sarathi.core.designsystem.component.OrbArt
import com.quraeshi.sarathi.core.designsystem.theme.SarathiDimens

/** First wizard step introducing the product and its limits. */
@Composable
fun WelcomeScreen(modifier: Modifier = Modifier) {
    Column(
        modifier =
            modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SarathiDimens.SpacingLg, vertical = SarathiDimens.SpacingXl),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        OrbArt()
        Spacer(Modifier.height(SarathiDimens.SpacingLg))
        Text(
            text = stringResource(R.string.onboarding_welcome_title),
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(SarathiDimens.SpacingSm))
        Text(
            text = stringResource(R.string.onboarding_welcome_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(SarathiDimens.SpacingXl))
        FeatureRow(stringResource(R.string.onboarding_welcome_feature_voice))
        FeatureRow(stringResource(R.string.onboarding_welcome_feature_screen))
        FeatureRow(stringResource(R.string.onboarding_welcome_feature_memory))
        FeatureRow(stringResource(R.string.onboarding_welcome_feature_control))
    }
}

@Composable
private fun FeatureRow(text: String) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = SarathiDimens.SpacingSm),
        horizontalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingMd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Text(text = text, style = MaterialTheme.typography.bodyMedium)
    }
}
