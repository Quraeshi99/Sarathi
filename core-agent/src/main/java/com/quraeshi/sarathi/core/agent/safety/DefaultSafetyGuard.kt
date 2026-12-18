package com.quraeshi.sarathi.core.agent.safety

import com.quraeshi.sarathi.core.model.action.ActionBounds
import com.quraeshi.sarathi.core.model.action.ActionTarget
import com.quraeshi.sarathi.core.model.action.AgentAction
import com.quraeshi.sarathi.core.model.action.KeyAction
import com.quraeshi.sarathi.core.model.action.NodeSnapshot
import com.quraeshi.sarathi.core.model.action.ScreenSnapshot

/** Decides whether an action may run, needs confirmation, or must be blocked. */
interface SafetyGuard {
    fun evaluate(
        action: AgentAction,
        snapshot: ScreenSnapshot,
    ): SafetyDecision
}

/**
 * Default guard: protected screens and password fields are blocked outright, and actions whose
 * target describes a destructive, financial, or account-changing outcome need explicit approval.
 */
class DefaultSafetyGuard(
    private val riskyIntent: RiskyIntent = RiskyIntent(),
) : SafetyGuard {
    override fun evaluate(
        action: AgentAction,
        snapshot: ScreenSnapshot,
    ): SafetyDecision {
        if (snapshot.isSecure) {
            return SafetyDecision.Block("The current screen is protected and cannot be automated.")
        }
        return when (action) {
            is AgentAction.Tap -> evaluateTarget(action.target, snapshot)
            is AgentAction.LongPress -> evaluateTarget(action.target, snapshot)
            is AgentAction.Swipe ->
                if (inBounds(action.from.x, action.from.y) && inBounds(action.to.x, action.to.y)) {
                    SafetyDecision.Allow
                } else {
                    SafetyDecision.Reject("The gesture coordinates are outside the screen.")
                }

            is AgentAction.TypeText -> evaluateTyping(action, snapshot)
            is AgentAction.PressKey -> evaluateKey(action)
            is AgentAction.OpenApp,
            is AgentAction.Scroll,
            is AgentAction.Wait,
            is AgentAction.AskUser,
            is AgentAction.Done,
            -> SafetyDecision.Allow
        }
    }

    private fun evaluateTyping(
        action: AgentAction.TypeText,
        snapshot: ScreenSnapshot,
    ): SafetyDecision =
        when {
            snapshot.hasPasswordField ->
                SafetyDecision.Block("Typing into a password field is not allowed.")

            !action.submit -> SafetyDecision.Allow

            else -> {
                val focused = snapshot.nodes.firstOrNull { it.focused }
                val keyword = riskyIntent.match(focused?.label())
                val reason =
                    if (keyword == null) {
                        "This will send what you typed."
                    } else {
                        "This will $keyword what you typed."
                    }
                SafetyDecision.Confirm(reason)
            }
        }

    private fun evaluateKey(action: AgentAction.PressKey): SafetyDecision =
        if (action.key == KeyAction.DELETE) {
            SafetyDecision.Confirm("This will delete text.")
        } else {
            SafetyDecision.Allow
        }

    private fun evaluateTarget(
        target: ActionTarget,
        snapshot: ScreenSnapshot,
    ): SafetyDecision =
        when (target) {
            is ActionTarget.Node -> {
                val node = snapshot.resolve(target)
                when {
                    node == null ->
                        SafetyDecision.Reject("The target is not visible on the current screen.")
                    node.password ->
                        SafetyDecision.Block("This target is a password field and cannot be automated.")

                    else -> evaluateLabel(node.label())
                }
            }

            is ActionTarget.Coordinates ->
                if (!inBounds(target.x, target.y)) {
                    SafetyDecision.Reject("The tap coordinates are outside the screen.")
                } else {
                    val node = snapshot.nodeAt(target.x, target.y)
                    if (node?.password == true) {
                        SafetyDecision.Block("This target is a password field and cannot be automated.")
                    } else {
                        evaluateLabel(node?.label())
                    }
                }

            ActionTarget.Focused -> {
                val node = snapshot.nodes.firstOrNull { it.focused }
                if (node?.password == true) {
                    SafetyDecision.Block("The focused field is a password field.")
                } else {
                    evaluateLabel(node?.label())
                }
            }
        }

    private fun inBounds(
        x: Int,
        y: Int,
    ): Boolean = x in 0..ActionBounds.DEFAULT_MAX_COORDINATE && y in 0..ActionBounds.DEFAULT_MAX_COORDINATE

    private fun evaluateLabel(label: String?): SafetyDecision {
        val keyword = riskyIntent.match(label)
        return if (keyword == null) {
            SafetyDecision.Allow
        } else {
            SafetyDecision.Confirm("This looks like a \"$keyword\" action.")
        }
    }
}

/** Finds the node matching a semantic selector, preferring the first match and honouring index. */
fun ScreenSnapshot.resolve(target: ActionTarget.Node): NodeSnapshot? {
    val matches =
        nodes.filter { node ->
            when {
                !target.text.isNullOrBlank() -> node.text.equals(target.text, ignoreCase = true)
                !target.contentDescription.isNullOrBlank() ->
                    node.contentDescription.equals(target.contentDescription, ignoreCase = true)

                !target.viewId.isNullOrBlank() -> node.viewId == target.viewId
                else -> false
            }
        }
    return matches.getOrNull(target.index)
}

/** Finds the smallest visible node containing the given point. */
fun ScreenSnapshot.nodeAt(
    x: Int,
    y: Int,
): NodeSnapshot? =
    nodes
        .filter { node ->
            !node.bounds.isEmpty &&
                x >= node.bounds.left &&
                x <= node.bounds.right &&
                y >= node.bounds.top &&
                y <= node.bounds.bottom
        }.minByOrNull { node -> node.bounds.width.toLong() * node.bounds.height }
