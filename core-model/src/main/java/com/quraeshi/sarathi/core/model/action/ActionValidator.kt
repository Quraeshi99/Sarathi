package com.quraeshi.sarathi.core.model.action

import com.quraeshi.sarathi.core.common.result.AppError
import com.quraeshi.sarathi.core.common.result.ErrorCode
import com.quraeshi.sarathi.core.common.result.Outcome

/** Validates a parsed plan against coordinate, duration, text, and confidence bounds. */
class ActionValidator(
    private val bounds: ActionBounds = ActionBounds(),
) {
    fun validate(plan: ActionPlan): Outcome<ActionPlan> {
        if (plan.confidence < 0.0 || plan.confidence > 1.0) {
            return invalid("confidence must be between 0 and 1")
        }
        if (plan.reason.length > bounds.maxReasonLength) {
            return invalid("reason is longer than ${bounds.maxReasonLength} characters")
        }
        return when (val action = plan.action) {
            is AgentAction.Tap -> validateTarget(action.target).mapTo(plan)
            is AgentAction.LongPress -> validateLongPress(action, plan)
            is AgentAction.Swipe -> validateSwipe(action, plan)
            is AgentAction.Scroll -> validateScroll(action, plan)
            is AgentAction.TypeText -> validateTypeText(action, plan)
            is AgentAction.PressKey -> Outcome.Success(plan)
            is AgentAction.OpenApp -> validateOpenApp(action, plan)
            is AgentAction.Wait -> validateDuration(action.durationMillis, plan)
            is AgentAction.AskUser -> validateText(action.question, "question", plan)
            is AgentAction.Done -> validateText(action.summary, "summary", plan)
        }
    }

    private fun validateLongPress(
        action: AgentAction.LongPress,
        plan: ActionPlan,
    ): Outcome<ActionPlan> {
        val target = validateTarget(action.target)
        if (target is Outcome.Failure) {
            return target
        }
        return validateDuration(action.durationMillis, plan)
    }

    private fun validateSwipe(
        action: AgentAction.Swipe,
        plan: ActionPlan,
    ): Outcome<ActionPlan> {
        val from = validatePoint(action.from, "from")
        val to = validatePoint(action.to, "to")
        return when {
            from is Outcome.Failure -> from
            to is Outcome.Failure -> to
            action.from == action.to -> invalid("swipe start and end points must differ")
            else -> validateDuration(action.durationMillis, plan)
        }
    }

    private fun validateScroll(
        action: AgentAction.Scroll,
        plan: ActionPlan,
    ): Outcome<ActionPlan> {
        if (action.distancePercent !in MIN_SCROLL_PERCENT..MAX_SCROLL_PERCENT) {
            return invalid("scroll distance must be between $MIN_SCROLL_PERCENT and $MAX_SCROLL_PERCENT")
        }
        return Outcome.Success(plan)
    }

    private fun validateTypeText(
        action: AgentAction.TypeText,
        plan: ActionPlan,
    ): Outcome<ActionPlan> {
        if (action.text.isBlank()) {
            return invalid("text must not be blank")
        }
        if (action.text.length > bounds.maxTextLength) {
            return invalid("text is longer than ${bounds.maxTextLength} characters")
        }
        return Outcome.Success(plan)
    }

    private fun validateOpenApp(
        action: AgentAction.OpenApp,
        plan: ActionPlan,
    ): Outcome<ActionPlan> {
        if (!PACKAGE_PATTERN.matches(action.packageName)) {
            return invalid("package name is not a valid Android package")
        }
        return Outcome.Success(plan)
    }

    private fun validateDuration(
        durationMillis: Int,
        plan: ActionPlan,
    ): Outcome<ActionPlan> {
        if (durationMillis < 0 || durationMillis > bounds.maxDurationMillis) {
            return invalid("duration must be between 0 and ${bounds.maxDurationMillis} ms")
        }
        return Outcome.Success(plan)
    }

    private fun validateText(
        text: String,
        field: String,
        plan: ActionPlan,
    ): Outcome<ActionPlan> {
        if (text.isBlank()) {
            return invalid("$field must not be blank")
        }
        if (text.length > bounds.maxTextLength) {
            return invalid("$field is longer than ${bounds.maxTextLength} characters")
        }
        return Outcome.Success(plan)
    }

    private fun validateTarget(target: ActionTarget): Outcome<ActionTarget> =
        when (target) {
            is ActionTarget.Coordinates -> validateCoordinates(target, "target")
            is ActionTarget.Node -> {
                if (!target.hasSelector()) {
                    invalid("node target needs text, content description, or view id")
                } else if (target.index < 0) {
                    invalid("node index must not be negative")
                } else {
                    Outcome.Success(target)
                }
            }

            ActionTarget.Focused -> Outcome.Success(target)
        }

    private fun validateCoordinates(
        target: ActionTarget.Coordinates,
        field: String,
    ): Outcome<ActionTarget> {
        if (target.x !in 0..bounds.maxX) {
            return invalid("$field x must be between 0 and ${bounds.maxX}")
        }
        if (target.y !in 0..bounds.maxY) {
            return invalid("$field y must be between 0 and ${bounds.maxY}")
        }
        return Outcome.Success(target)
    }

    private fun validatePoint(
        target: Point,
        field: String,
    ): Outcome<Point> {
        if (target.x !in 0..bounds.maxX) {
            return invalidPoint("$field x must be between 0 and ${bounds.maxX}")
        }
        if (target.y !in 0..bounds.maxY) {
            return invalidPoint("$field y must be between 0 and ${bounds.maxY}")
        }
        return Outcome.Success(target)
    }

    private fun ActionTarget.Node.hasSelector(): Boolean =
        !text.isNullOrBlank() || !contentDescription.isNullOrBlank() || !viewId.isNullOrBlank()

    private fun <T> Outcome<T>.mapTo(plan: ActionPlan): Outcome<ActionPlan> =
        when (this) {
            is Outcome.Success -> Outcome.Success(plan)
            is Outcome.Failure -> this
        }

    private fun <T> invalid(message: String): Outcome<T> =
        Outcome.Failure(AppError(code = ErrorCode.VALIDATION, message = message))

    private fun <T> invalidPoint(message: String): Outcome<T> = invalid(message)

    private companion object {
        const val MIN_SCROLL_PERCENT = 1
        const val MAX_SCROLL_PERCENT = 100
        val PACKAGE_PATTERN = Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*)+$")
    }
}
