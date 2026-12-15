package com.quraeshi.sarathi.service.accessibility

import android.accessibilityservice.AccessibilityService
import android.content.ActivityNotFoundException
import android.content.Intent
import android.view.accessibility.AccessibilityNodeInfo
import com.quraeshi.sarathi.core.agent.ActionExecutionResult
import com.quraeshi.sarathi.core.agent.ActionExecutor
import com.quraeshi.sarathi.core.model.action.ActionTarget
import com.quraeshi.sarathi.core.model.action.AgentAction
import com.quraeshi.sarathi.core.model.action.KeyAction
import com.quraeshi.sarathi.core.model.action.ScrollDirection
import kotlinx.coroutines.delay

/** Executes validated actions through the accessibility service. */
class AccessibilityActionExecutor(
    private val serviceProvider: () -> SarathiAccessibilityService? = { AccessibilityBridge.current() },
) : ActionExecutor {
    override suspend fun execute(action: AgentAction): ActionExecutionResult {
        val service =
            serviceProvider()
                ?: return ActionExecutionResult.Unavailable(
                    "Turn on the Sarathi accessibility service so I can control the screen.",
                )

        return when (action) {
            is AgentAction.Tap -> tap(service, action.target)
            is AgentAction.LongPress -> longPress(service, action)
            is AgentAction.Swipe -> swipe(service, action)
            is AgentAction.Scroll -> scroll(service, action)
            is AgentAction.TypeText -> typeText(service, action)
            is AgentAction.PressKey -> pressKey(service, action.key)
            is AgentAction.OpenApp -> openApp(service, action.packageName)
            is AgentAction.Wait -> {
                delay(action.durationMillis.toLong())
                ActionExecutionResult.Success
            }

            is AgentAction.AskUser, is AgentAction.Done -> ActionExecutionResult.Success
        }
    }

    private suspend fun tap(
        service: AccessibilityService,
        target: ActionTarget,
    ): ActionExecutionResult {
        val point = service.resolvePoint(target) ?: return notFound()
        return gesture(
            service,
            gesture = strokeGesture(point.first, point.second, point.first, point.second, TAP_MILLIS),
        )
    }

    private suspend fun longPress(
        service: AccessibilityService,
        action: AgentAction.LongPress,
    ): ActionExecutionResult {
        val point = service.resolvePoint(action.target) ?: return notFound()
        val duration = action.durationMillis.toLong().coerceAtLeast(MIN_LONG_PRESS_MILLIS)
        return gesture(
            service,
            gesture = strokeGesture(point.first, point.second, point.first, point.second, duration),
        )
    }

    private suspend fun swipe(
        service: AccessibilityService,
        action: AgentAction.Swipe,
    ): ActionExecutionResult =
        gesture(
            service,
            gesture =
                strokeGesture(
                    startX = action.from.x,
                    startY = action.from.y,
                    endX = action.to.x,
                    endY = action.to.y,
                    durationMillis = action.durationMillis.toLong(),
                ),
        )

    private suspend fun scroll(
        service: AccessibilityService,
        action: AgentAction.Scroll,
    ): ActionExecutionResult {
        val metrics = service.resources.displayMetrics
        val width = metrics.widthPixels.toFloat()
        val height = metrics.heightPixels.toFloat()
        val percent = action.distancePercent.coerceIn(MIN_SCROLL_PERCENT, MAX_SCROLL_PERCENT)
        val distance = height * (percent / FULL_PERCENT)
        val centreX = width / 2f
        val centreY = height / 2f
        val half = distance / 2f

        val points =
            when (action.direction) {
                ScrollDirection.DOWN -> ScrollPoints(centreX, centreY + half, centreX, centreY - half)
                ScrollDirection.UP -> ScrollPoints(centreX, centreY - half, centreX, centreY + half)
                ScrollDirection.LEFT -> ScrollPoints(centreX + half, centreY, centreX - half, centreY)
                ScrollDirection.RIGHT -> ScrollPoints(centreX - half, centreY, centreX + half, centreY)
            }

        return gesture(
            service,
            gesture =
                strokeGesture(
                    startX = points.startX.toInt(),
                    startY = points.startY.toInt(),
                    endX = points.endX.toInt(),
                    endY = points.endY.toInt(),
                    durationMillis = SCROLL_MILLIS,
                ),
        )
    }

    private suspend fun gesture(
        service: AccessibilityService,
        gesture: android.accessibilityservice.GestureDescription,
    ): ActionExecutionResult =
        if (service.dispatchGestureSuspend(gesture)) {
            ActionExecutionResult.Success
        } else {
            ActionExecutionResult.Failure("The system did not accept the gesture.")
        }

    private suspend fun typeText(
        service: AccessibilityService,
        action: AgentAction.TypeText,
    ): ActionExecutionResult {
        val target = service.findTextTarget() ?: service.openSearchAndRetry()
        return when {
            target == null -> ActionExecutionResult.Failure(NO_TEXT_BOX)
            !service.setTextInto(target, action.text) ->
                ActionExecutionResult.Failure("This screen does not accept typed text.")

            !action.submit -> ActionExecutionResult.Success
            service.submit(target) -> ActionExecutionResult.Success
            else -> ActionExecutionResult.Failure(SUBMIT_UNSUPPORTED)
        }
    }

    private fun pressKey(
        service: AccessibilityService,
        key: KeyAction,
    ): ActionExecutionResult =
        when (key) {
            KeyAction.BACK -> globalAction(service, AccessibilityService.GLOBAL_ACTION_BACK)
            KeyAction.HOME -> globalAction(service, AccessibilityService.GLOBAL_ACTION_HOME)
            KeyAction.RECENTS -> globalAction(service, AccessibilityService.GLOBAL_ACTION_RECENTS)
            KeyAction.ENTER ->
                if (service.findTextTarget()?.let(service::submit) == true) {
                    ActionExecutionResult.Success
                } else {
                    ActionExecutionResult.Failure("No field is ready to submit.")
                }

            KeyAction.DELETE ->
                if (service.findTextTarget()?.let(service::deleteFrom) == true) {
                    ActionExecutionResult.Success
                } else {
                    ActionExecutionResult.Failure("I cannot find a text box to edit on this screen.")
                }
        }

    private fun globalAction(
        service: AccessibilityService,
        action: Int,
    ): ActionExecutionResult =
        if (service.performGlobalAction(action)) {
            ActionExecutionResult.Success
        } else {
            ActionExecutionResult.Failure("The system did not accept that key.")
        }

    private fun openApp(
        service: AccessibilityService,
        packageName: String,
    ): ActionExecutionResult {
        val intent = service.packageManager.getLaunchIntentForPackage(packageName)
        if (intent == null) {
            return ActionExecutionResult.Failure("That app is not installed on this phone ($packageName).")
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            service.startActivity(intent)
            ActionExecutionResult.Success
        } catch (error: ActivityNotFoundException) {
            ActionExecutionResult.Failure("That app is not installed (${error.message ?: "no launcher"}).")
        } catch (error: SecurityException) {
            ActionExecutionResult.Failure(
                "Android blocked that app from being launched (${error.message ?: "denied"}).",
            )
        }
    }

    /** Taps a visible search control and looks for the text box again. */
    private suspend fun AccessibilityService.openSearchAndRetry(): AccessibilityNodeInfo? {
        val activator = findSearchActivator() ?: return null
        if (!clickNode(activator)) {
            return null
        }
        delay(SEARCH_OPEN_DELAY_MILLIS)
        return findTextTarget()
    }

    private fun notFound(): ActionExecutionResult =
        ActionExecutionResult.Failure("I could not find that on the current screen.")

    private data class ScrollPoints(
        val startX: Float,
        val startY: Float,
        val endX: Float,
        val endY: Float,
    )

    private companion object {
        const val TAP_MILLIS = 60L
        const val MIN_LONG_PRESS_MILLIS = 400L
        const val SCROLL_MILLIS = 300L
        const val SEARCH_OPEN_DELAY_MILLIS = 400L
        const val NO_TEXT_BOX =
            "I cannot find a text box on this screen. Open the app you want to search in first, " +
                "then try again."
        const val SUBMIT_UNSUPPORTED =
            "The text was typed, but this Android version cannot submit it automatically. " +
                "Tap the search button."
        const val MIN_SCROLL_PERCENT = 1
        const val MAX_SCROLL_PERCENT = 100
        const val FULL_PERCENT = 100f
    }
}
