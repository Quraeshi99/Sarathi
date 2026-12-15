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
                "buy",
                "purchase",
                "order",
                "delete",
                "remove",
                "uninstall",
                "confirm",
                "allow",
                "grant",
                "sign out",
                "log out",
                "logout",
                "transfer",
                "donate",
                "subscribe",
                "book now",
                "place order",
                "call",
            )

        private fun wordRegex(keyword: String): Regex = Regex("(^|\\W)" + Regex.escape(keyword) + "(\\W|$)")
    }
}
