package com.quraeshi.sarathi.core.model.schedule

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ScheduledAutomationGateTest {
    @Test
    fun `a harmless prompt runs when the device is unlocked and permissions are on`() {
        assertEquals(
            UnattendedDecision.Allowed,
            ScheduledAutomationGate.evaluate("open settings and enable dark mode", false, true, true),
        )
    }

    @Test
    fun `device state preconditions block before the prompt is read`() {
        assertEquals(
            UnattendedDecision.Blocked(UnattendedBlockReason.DEVICE_LOCKED),
            ScheduledAutomationGate.evaluate("open settings", true, true, true),
        )
        assertEquals(
            UnattendedDecision.Blocked(UnattendedBlockReason.NOTIFICATIONS_OFF),
            ScheduledAutomationGate.evaluate("open settings", false, false, true),
        )
        assertEquals(
            UnattendedDecision.Blocked(UnattendedBlockReason.ACCESSIBILITY_OFF),
            ScheduledAutomationGate.evaluate("open settings", false, true, false),
        )
    }

    @Test
    fun `financial destructive and account changing prompts are always blocked`() {
        assertEquals(
            UnattendedDecision.Blocked(UnattendedBlockReason.FINANCIAL_ACTION),
            ScheduledAutomationGate.evaluate("pay the electricity bill with UPI", false, true, true),
        )
        assertEquals(
            UnattendedDecision.Blocked(UnattendedBlockReason.DESTRUCTIVE_ACTION),
            ScheduledAutomationGate.evaluate("delete all photos from gallery", false, true, true),
        )
        assertEquals(
            UnattendedDecision.Blocked(UnattendedBlockReason.ACCOUNT_CHANGE),
            ScheduledAutomationGate.evaluate("change password of my email app", false, true, true),
        )
    }

    @Test
    fun `hinglish destructive wording is blocked too`() {
        assertEquals(
            UnattendedDecision.Blocked(UnattendedBlockReason.DESTRUCTIVE_ACTION),
            ScheduledAutomationGate.evaluate("saari photos hata do", false, true, true),
        )
    }

    @Test
    fun `blocked reasons map to stable lowercase keys`() {
        assertEquals("device_locked", ScheduledAutomationGate.reasonKey(UnattendedBlockReason.DEVICE_LOCKED))
        assertEquals("financial_action", ScheduledAutomationGate.reasonKey(UnattendedBlockReason.FINANCIAL_ACTION))
    }
}
