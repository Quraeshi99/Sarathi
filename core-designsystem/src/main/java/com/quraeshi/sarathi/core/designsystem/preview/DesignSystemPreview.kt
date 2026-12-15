package com.quraeshi.sarathi.core.designsystem.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.quraeshi.sarathi.core.designsystem.theme.AmberSecondary
import com.quraeshi.sarathi.core.designsystem.theme.ErrorRed
import com.quraeshi.sarathi.core.designsystem.theme.IndigoPrimary
import com.quraeshi.sarathi.core.designsystem.theme.SarathiDimens
import com.quraeshi.sarathi.core.designsystem.theme.SarathiTheme
import com.quraeshi.sarathi.core.designsystem.theme.SuccessGreen

@Preview(showBackground = true)
@Composable
internal fun BrandPalettePreview() {
    SarathiTheme(dynamicColor = false) {
        PaletteSwatches()
    }
}

@Preview(showBackground = true, uiMode = 0x20)
@Composable
internal fun BrandPaletteDarkPreview() {
    SarathiTheme(darkTheme = true, dynamicColor = false) {
        PaletteSwatches()
    }
}

@Composable
private fun PaletteSwatches() {
    val colors = listOf(IndigoPrimary, AmberSecondary, ErrorRed, SuccessGreen)
    Column(modifier = Modifier.padding(SarathiDimens.PreviewScreenPadding)) {
        Row(horizontalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm)) {
            colors.forEach { color ->
                Box(
                    modifier =
                        Modifier
                            .size(SarathiDimens.PreviewSwatch)
                            .background(color),
                )
            }
        }
    }
}
