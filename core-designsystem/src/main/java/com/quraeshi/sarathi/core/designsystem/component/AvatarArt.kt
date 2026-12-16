package com.quraeshi.sarathi.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Lightweight glowing orb used as the default avatar illustration. */
@Composable
fun OrbArt(
    modifier: Modifier = Modifier,
    size: Dp = 132.dp,
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    // The core takes the current surface colour, so the orb changes with the theme instead of
    // staying white on every palette.
    val core = MaterialTheme.colorScheme.surfaceContainerLowest
    val ring = MaterialTheme.colorScheme.onSurface

    Canvas(modifier = modifier.size(size)) {
        val radius = this.size.minDimension / 2f
        drawCircle(
            brush =
                Brush.radialGradient(
                    colors =
                        listOf(
                            core.copy(alpha = 0.95f),
                            primary.copy(alpha = 0.85f),
                            secondary.copy(alpha = 0.65f),
                        ),
                    center = center,
                    radius = radius,
                ),
            radius = radius,
        )
        drawCircle(
            color = ring.copy(alpha = 0.30f),
            radius = radius * 0.74f,
            style = Stroke(width = radius * 0.035f),
        )
        drawCircle(
            color = ring.copy(alpha = 0.18f),
            radius = radius * 0.48f,
            style = Stroke(width = radius * 0.025f),
        )
    }
}

/** Simple 2D character illustration used by the avatar picker. */
@Composable
fun CharacterArt(
    modifier: Modifier = Modifier,
    size: Dp = 132.dp,
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val surface = MaterialTheme.colorScheme.surface

    Canvas(modifier = modifier.size(size)) {
        val width = this.size.width
        val height = this.size.height
        val headRadius = width * 0.22f

        drawRoundRect(
            color = primary.copy(alpha = 0.85f),
            topLeft = Offset(width * 0.28f, height * 0.54f),
            size = Size(width * 0.44f, height * 0.38f),
            cornerRadius = CornerRadius(width * 0.12f, width * 0.12f),
        )
        drawCircle(
            color = secondary.copy(alpha = 0.9f),
            radius = headRadius,
            center = Offset(width * 0.5f, height * 0.34f),
        )
        drawCircle(
            color = surface,
            radius = headRadius * 0.16f,
            center = Offset(width * 0.43f, height * 0.32f),
        )
        drawCircle(
            color = surface,
            radius = headRadius * 0.16f,
            center = Offset(width * 0.57f, height * 0.32f),
        )
        drawArc(
            color = surface,
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(width * 0.43f, height * 0.32f),
            size = Size(width * 0.14f, height * 0.12f),
            style = Stroke(width = width * 0.018f, cap = StrokeCap.Round),
        )
    }
}
