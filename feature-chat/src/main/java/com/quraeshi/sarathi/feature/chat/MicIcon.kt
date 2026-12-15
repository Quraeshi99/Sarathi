package com.quraeshi.sarathi.feature.chat

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Minimal microphone icon drawn locally to avoid the heavy extended icon set. */
@Composable
fun MicIcon(
    contentDescription: String,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) {
    Canvas(
        modifier =
            modifier
                .size(24.dp)
                .semantics { this.contentDescription = contentDescription },
    ) {
        val width = this.size.width
        val height = this.size.height
        val strokeWidth = width * 0.09f

        drawRoundRect(
            color = tint,
            topLeft = Offset(width * 0.36f, height * 0.12f),
            size = Size(width * 0.28f, height * 0.44f),
            cornerRadius = CornerRadius(width * 0.14f, width * 0.14f),
            style = Stroke(width = strokeWidth),
        )
        drawArc(
            color = tint,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(width * 0.24f, height * 0.28f),
            size = Size(width * 0.52f, height * 0.42f),
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )
        drawLine(
            color = tint,
            start = Offset(width * 0.5f, height * 0.7f),
            end = Offset(width * 0.5f, height * 0.86f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint,
            start = Offset(width * 0.38f, height * 0.86f),
            end = Offset(width * 0.62f, height * 0.86f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
    }
}
