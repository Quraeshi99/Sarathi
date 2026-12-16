package com.quraeshi.sarathi.core.designsystem.brand

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.quraeshi.sarathi.core.designsystem.R

/**
 * The Sarathi mark, drawn from the same vector as the app icon.
 *
 * It is a chariot wheel with one spoke leaving the rim as a control arrow: the user decides, the
 * assistant steers.
 */
@Composable
fun SarathiMark(
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    Image(
        painter = painterResource(R.drawable.ic_sarathi_mark),
        contentDescription = contentDescription,
        modifier = modifier,
    )
}
