package com.quraeshi.sarathi.core.agent.safety

/** Decision produced by the safety guard before any action runs. */
sealed interface SafetyDecision {
    data object Allow : SafetyDecision

    data class Confirm(
        val reason: String,
    ) : SafetyDecision

    /** The action is stale or not executable right now; the planner should try something else. */
    data class Reject(
        val reason: String,
    ) : SafetyDecision

    data class Block(
        val reason: String,
    ) : SafetyDecision
}

/**
 * Matches node labels that describe a risky outcome. Matching is word based so "Send feedback"
 * still counts as a send, while "Weekend" does not.
 */
class RiskyIntent(
    private val keywords: Set<String> = DEFAULT_KEYWORDS,
) {
    fun match(label: String?): String? {
        if (label.isNullOrBlank()) {
            return null
        }
        val normalized = label.lowercase()
        return keywords.firstOrNull { keyword -> containsWord(normalized, keyword) }
    }

    private fun containsWord(
        label: String,
        keyword: String,
    ): Boolean = wordRegex(keyword).containsMatchIn(label)

    companion object {
        val DEFAULT_KEYWORDS: Set<String> =
            setOf(
                "send",
                "pay",
                "payment",
                "upi",
                "buy",
                "purchase",
                "order",
                "checkout",
                "recharge",
                "delete",
                "erase",
                "remove",
                "wipe",
                "uninstall",
                "confirm",
                "allow",
                "grant",
                "revoke",
                "permission",
                "sign out",
                "log out",
                "logout",
                "sign in",
                "log in",
                "login",
                "sign up",
                "register",
                "change password",
                "transfer",
                "donate",
                "subscribe",
                "book now",
                "place order",
                "call",
                "dial",
                "record",
                "install",
                "report",
                "block",
                "factory reset",
            )

        private fun wordRegex(keyword: String): Regex = Regex("(^|\\W)" + Regex.escape(keyword) + "(\\W|$)")
    }
}
