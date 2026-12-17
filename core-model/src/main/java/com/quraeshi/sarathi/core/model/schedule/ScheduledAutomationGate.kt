package com.quraeshi.sarathi.core.model.schedule

/** Why an unattended automation may not run right now. */
enum class UnattendedBlockReason {
    DEVICE_LOCKED,
    NOTIFICATIONS_OFF,
    ACCESSIBILITY_OFF,
    FINANCIAL_ACTION,
    DESTRUCTIVE_ACTION,
    ACCOUNT_CHANGE,
}

/** Decision of the unattended safety gate. */
sealed interface UnattendedDecision {
    data object Allowed : UnattendedDecision

    data class Blocked(
        val reason: UnattendedBlockReason,
    ) : UnattendedDecision
}

/**
 * Decides whether a scheduled automation can run without a person watching.
 *
 * The gate fails closed: the device must be unlocked, notifications and the accessibility
 * service must be available, and the prompt must not describe a financial, destructive, or
 * account-changing action. Those categories always need the user in the app, even when the
 * foreground safety guard would only ask for confirmation.
 */
object ScheduledAutomationGate {
    private val FINANCIAL =
        Regex(
            "\\b(pay|payment|upi|bank|transfer|purchase|buy|order|checkout|" +
                "wallet|card|loan|invest|recharge|bill)\\b",
            RegexOption.IGNORE_CASE,
        )
    private val DESTRUCTIVE =
        Regex(
            "\\b(delete|erase|format|uninstall|factory\\s+reset|wipe|clear\\s+all|" +
                "remove\\s+all|hata\\s+do|mita\\s+do)\\b",
            RegexOption.IGNORE_CASE,
        )
    private val ACCOUNT_CHANGE =
        Regex(
            "\\b(password|logout|log\\s+out|sign\\s+out|sign\\s+in|login|change\\s+email|" +
                "change\\s+phone|two[-\\s]?factor|otp|create\\s+account)\\b",
            RegexOption.IGNORE_CASE,
        )

    /** Evaluates all preconditions in a fixed order, returning the first block reason. */
    @Suppress("ReturnCount")
    fun evaluate(
        prompt: String,
        deviceLocked: Boolean,
        notificationsAllowed: Boolean,
        accessibilityEnabled: Boolean,
    ): UnattendedDecision {
        if (deviceLocked) {
            return UnattendedDecision.Blocked(UnattendedBlockReason.DEVICE_LOCKED)
        }
        if (!notificationsAllowed) {
            return UnattendedDecision.Blocked(UnattendedBlockReason.NOTIFICATIONS_OFF)
        }
        if (!accessibilityEnabled) {
            return UnattendedDecision.Blocked(UnattendedBlockReason.ACCESSIBILITY_OFF)
        }
        return when {
            FINANCIAL.containsMatchIn(prompt) ->
                UnattendedDecision.Blocked(UnattendedBlockReason.FINANCIAL_ACTION)
            DESTRUCTIVE.containsMatchIn(prompt) ->
                UnattendedDecision.Blocked(UnattendedBlockReason.DESTRUCTIVE_ACTION)
            ACCOUNT_CHANGE.containsMatchIn(prompt) ->
                UnattendedDecision.Blocked(UnattendedBlockReason.ACCOUNT_CHANGE)
            else -> UnattendedDecision.Allowed
        }
    }

    /** Message key stored with a blocked run so the screen can explain it in either language. */
    fun reasonKey(reason: UnattendedBlockReason): String = reason.name.lowercase()
}
