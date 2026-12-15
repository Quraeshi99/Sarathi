package com.quraeshi.sarathi.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes

val SarathiShapes =
    Shapes(
        extraSmall = RoundedCornerShape(SarathiDimens.SpacingXs),
        small = RoundedCornerShape(SarathiDimens.SpacingSm),
        medium = RoundedCornerShape(SarathiDimens.CardCorner),
        large = RoundedCornerShape(SarathiDimens.SheetCorner),
        extraLarge = RoundedCornerShape(SarathiDimens.SpacingXl),
    )
