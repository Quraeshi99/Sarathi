package com.quraeshi.sarathi.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DesignSystemTokensTest {
    @Test
    fun brandColorsMatchSpecification() {
        assertEquals(Color(0xFF3D5AFE), IndigoPrimary)
        assertEquals(Color(0xFFFFB300), AmberSecondary)
        assertEquals(Color(0xFFD32F2F), ErrorRed)
        assertEquals(Color(0xFF2E7D32), SuccessGreen)
    }

    @Test
    fun cornerRadiiMatchSpecification() {
        assertEquals(20.dp, SarathiDimens.CardCorner)
        assertEquals(28.dp, SarathiDimens.SheetCorner)
        assertEquals(50.dp, SarathiDimens.PillCorner)
    }

    @Test
    fun touchTargetMeetsAccessibilityMinimum() {
        assertTrue(SarathiDimens.TouchTargetMin.value >= 48f)
    }
}
