package com.quraeshi.sarathi.core.agent.planner

import com.quraeshi.sarathi.core.agent.ActionPlanner
import com.quraeshi.sarathi.core.agent.PlanContext
import com.quraeshi.sarathi.core.agent.StepRecord
import com.quraeshi.sarathi.core.agent.StepStatus
import com.quraeshi.sarathi.core.common.result.AppError
import com.quraeshi.sarathi.core.common.result.ErrorCode
import com.quraeshi.sarathi.core.common.result.Outcome
import com.quraeshi.sarathi.core.model.action.ActionPlan
import com.quraeshi.sarathi.core.model.action.ActionTarget
import com.quraeshi.sarathi.core.model.action.AgentAction
import com.quraeshi.sarathi.core.model.action.KeyAction
import com.quraeshi.sarathi.core.model.action.ScreenSnapshot
import com.quraeshi.sarathi.core.model.action.ScrollDirection

/**
 * Deterministic planner for the text-mode command set. It intentionally understands a small,
 * predictable grammar instead of guessing: model-backed planning arrives with the BYOK phase.
 */
class RuleBasedPlanner(
    private val catalog: AppCatalog = AppCatalog.DEFAULT,
) : ActionPlanner {
    override suspend fun plan(context: PlanContext): Outcome<ActionPlan> {
        val previous = context.completedSteps.lastOrNull()
        val next = splitIntent(context.intent).getOrNull(context.completedSteps.size)
        return when {
            previous != null && previous.status != StepStatus.SUCCEEDED ->
                failure(previous.failureReason ?: "The previous step did not succeed.")

            next != null -> parseIntent(next, context.snapshot)
            previous != null -> finished(previous)
            else -> failure("Type a command first.")
        }
    }

    private fun finished(step: StepRecord): Outcome<ActionPlan> =
        Outcome.Success(
            ActionPlan(
                action = AgentAction.Done(summary = ActionSummary.of(step.action)),
                reason = "The command finished.",
            ),
        )

    /**
     * Splits a chained command such as "open settings and search battery" into one intent per
     * step, so a single sentence can drive more than one action.
     */
    private fun splitIntent(rawIntent: String): List<String> {
        val parts = mutableListOf<String>()
        var rest = rawIntent.trim()
        while (rest.isNotEmpty()) {
            val separator = SEPARATORS.firstOrNull { candidate -> rest.contains(candidate, ignoreCase = true) }
            if (separator == null) {
                parts += rest
                break
            }
            val index = rest.indexOf(separator, ignoreCase = true)
            val head = rest.substring(0, index).trim()
            if (head.isNotEmpty()) {
                parts += head
            }
            rest = rest.substring(index + separator.length).trim()
        }
        return parts.ifEmpty { listOf(rawIntent.trim()) }
    }

    private fun parseIntent(
        rawIntent: String,
        snapshot: ScreenSnapshot,
    ): Outcome<ActionPlan> {
        val intent = rawIntent.trim()
        if (intent.isEmpty()) {
            return failure("Type a command first.")
        }

        val lower = intent.lowercase()
        return when {
            lower in BACK_COMMANDS -> allow(AgentAction.PressKey(KeyAction.BACK), "Go back.")
            lower in HOME_COMMANDS -> allow(AgentAction.PressKey(KeyAction.HOME), "Go to the home screen.")
            lower in RECENTS_COMMANDS -> allow(AgentAction.PressKey(KeyAction.RECENTS), "Open recent apps.")
            lower in STOP_COMMANDS -> allow(AgentAction.Done("Stopped."), "Stopped on request.")
            lower.startsWith("scroll") -> scroll(lower)
            lower.startsWith("wait") -> allow(AgentAction.Wait(), "Wait for the screen to settle.")
            hasAnyPrefix(lower, OPEN_PREFIXES) -> openApp(intent)
            hasAnyPrefix(lower, SEARCH_PREFIXES) -> typeText(intent, submit = true)
            hasAnyPrefix(lower, TYPE_PREFIXES) -> typeText(intent, submit = false)
            hasAnyPrefix(lower, TAP_PREFIXES) -> tap(intent, snapshot)
            else -> failure(UNSUPPORTED_MESSAGE)
        }
    }

    private fun openApp(intent: String): Outcome<ActionPlan> {
        val name = intent.substringAfter(' ', "").trim()
        val packageName = catalog.resolve(name)
        val correction = if (packageName == null) catalog.correctedLabel(name) else null
        val correctedPackage = correction?.let(catalog::resolve)
        return when {
            name.isEmpty() -> failure("Tell me which app to open.")
            packageName != null -> allow(AgentAction.OpenApp(packageName), "Open $name.")
            correction != null && correctedPackage != null ->
                allow(
                    AgentAction.OpenApp(correctedPackage),
                    "Open $correction (you wrote \"$name\").",
                )

            else -> failure(unknownAppMessage(name))
        }
    }

    private fun unknownAppMessage(name: String): String =
        "I do not know an app called \"$name\". Try \"open settings\", \"open youtube\", " +
            "or the app's package name."

    private fun tap(
        intent: String,
        snapshot: ScreenSnapshot,
    ): Outcome<ActionPlan> {
        val label = intent.substringAfter(' ', "").trim()
        if (label.isEmpty()) {
            return failure("Tell me what to tap.")
        }
        val exact = snapshot.nodes.any { node -> node.label().equals(label, ignoreCase = true) }
        val partial =
            snapshot.nodes.firstOrNull { node -> node.label().contains(label, ignoreCase = true) }
        val target = if (!exact && partial != null) partial.label() else label
        val reason =
            if (target != label) {
                "Tap \"$target\" (matched \"$label\")."
            } else {
                "Tap \"$label\"."
            }
        return allow(AgentAction.Tap(ActionTarget.Node(text = target)), reason)
    }

    private fun typeText(
        intent: String,
        submit: Boolean,
    ): Outcome<ActionPlan> {
        val text = intent.substringAfter(' ', "").trim()
        if (text.isEmpty()) {
            return failure("Tell me what to type.")
        }
        return allow(
            AgentAction.TypeText(text = text, submit = submit),
            if (submit) "Search for \"$text\"." else "Type \"$text\".",
        )
    }

    private fun scroll(lowerIntent: String): Outcome<ActionPlan> {
        val direction =
            when {
                lowerIntent.contains("up") -> ScrollDirection.UP
                lowerIntent.contains("left") -> ScrollDirection.LEFT
                lowerIntent.contains("right") -> ScrollDirection.RIGHT
                else -> ScrollDirection.DOWN
            }
        return allow(AgentAction.Scroll(direction), "Scroll ${direction.name.lowercase()}.")
    }

    private fun hasAnyPrefix(
        value: String,
        prefixes: List<String>,
    ): Boolean = prefixes.any { prefix -> value.startsWith("$prefix ") }

    private fun allow(
        action: AgentAction,
        reason: String,
    ): Outcome<ActionPlan> = Outcome.Success(ActionPlan(action = action, reason = reason))

    private fun failure(message: String): Outcome<ActionPlan> =
        Outcome.Failure(AppError(code = ErrorCode.VALIDATION, message = message))

    private companion object {
        val SEPARATORS = listOf(" and then ", " then ", " and ", ", ", " फिर ", " aur ", " और ")

        val BACK_COMMANDS = setOf("back", "go back", "wapas", "पीछे")
        val HOME_COMMANDS = setOf("home", "go home", "होम")
        val RECENTS_COMMANDS = setOf("recents", "recent apps", "recent", "हाल के ऐप्स")
        val STOP_COMMANDS = setOf("stop", "cancel", "done", "रुको", "बंद")
        val OPEN_PREFIXES = listOf("open", "launch", "khol", "kholo", "खोलो", "चालू करो")
        val SEARCH_PREFIXES = listOf("search", "find", "khojo", "खोजो")
        val TYPE_PREFIXES = listOf("type", "write", "enter", "likho", "लिखो")
        val TAP_PREFIXES = listOf("tap", "click", "press", "dabao", "दबाओ")

        const val UNSUPPORTED_MESSAGE =
            "I can follow a small command set right now: open <app>, tap <text>, type <text>, " +
                "search <text>, back, home, recents, scroll, wait. Model-backed commands arrive " +
                "with the provider phase."
    }
}
