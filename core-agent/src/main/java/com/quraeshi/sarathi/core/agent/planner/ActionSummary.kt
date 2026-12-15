package com.quraeshi.sarathi.core.agent.planner

import com.quraeshi.sarathi.core.model.action.ActionTarget
import com.quraeshi.sarathi.core.model.action.AgentAction

/** Short human-readable summaries used by the planner and the step log. */
object ActionSummary {
    fun of(action: AgentAction): String =
        when (action) {
            is AgentAction.Tap -> "Tapped ${target(action.target)}"
            is AgentAction.LongPress -> "Long-pressed ${target(action.target)}"
            is AgentAction.Swipe -> "Swiped from ${action.from.x},${action.from.y} to ${action.to.x},${action.to.y}"
            is AgentAction.Scroll -> "Scrolled ${action.direction.name.lowercase()}"
            is AgentAction.TypeText ->
                if (action.submit) "Searched for \"${action.text}\"" else "Typed \"${action.text}\""
            is AgentAction.PressKey -> "Pressed ${action.key.name.lowercase()}"
            is AgentAction.OpenApp -> "Opened ${action.packageName}"
            is AgentAction.Wait -> "Waited ${action.durationMillis} ms"
            is AgentAction.AskUser -> "Asked: ${action.question}"
            is AgentAction.Done -> action.summary
        }

    private fun target(target: ActionTarget): String =
        when (target) {
            is ActionTarget.Node ->
                target.text ?: target.contentDescription ?: target.viewId ?: "the selected element"
            is ActionTarget.Coordinates -> "${target.x},${target.y}"
            ActionTarget.Focused -> "the focused field"
        }
}
