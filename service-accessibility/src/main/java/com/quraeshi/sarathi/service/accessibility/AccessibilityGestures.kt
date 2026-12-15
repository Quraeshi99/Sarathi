package com.quraeshi.sarathi.service.accessibility

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.view.accessibility.AccessibilityNodeInfo
import com.quraeshi.sarathi.core.model.action.ActionTarget
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/** Dispatches a gesture and suspends until the system reports the result. */
internal suspend fun AccessibilityService.dispatchGestureSuspend(gesture: GestureDescription): Boolean =
    suspendCancellableCoroutine { continuation ->
        val callback =
            object : AccessibilityService.GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription?) {
                    if (continuation.isActive) {
                        continuation.resume(true)
                    }
                }

                override fun onCancelled(gestureDescription: GestureDescription?) {
                    if (continuation.isActive) {
                        continuation.resume(false)
                    }
                }
            }
        val accepted = dispatchGesture(gesture, callback, null)
        if (!accepted && continuation.isActive) {
            continuation.resume(false)
        }
    }

/** Builds a straight-line gesture between two points. */
internal fun strokeGesture(
    startX: Int,
    startY: Int,
    endX: Int,
    endY: Int,
    durationMillis: Long,
): GestureDescription {
    val path =
        Path().apply {
            moveTo(startX.toFloat(), startY.toFloat())
            lineTo(endX.toFloat(), endY.toFloat())
        }
    val stroke = GestureDescription.StrokeDescription(path, 0L, durationMillis.coerceAtLeast(1L))
    return GestureDescription.Builder().addStroke(stroke).build()
}

/** Finds a node by semantic selector, honouring the requested index. */
internal fun AccessibilityService.findNode(target: ActionTarget.Node): AccessibilityNodeInfo? {
    val rootNode = rootInActiveWindow ?: return null
    val matches = mutableListOf<AccessibilityNodeInfo>()
    val queue = ArrayDeque<AccessibilityNodeInfo>()
    queue.addLast(rootNode)

    while (queue.isNotEmpty() && matches.size <= target.index) {
        val node = queue.removeFirst()
        if (node.matches(target)) {
            matches += node
        }
        for (childIndex in 0 until node.childCount) {
            node.getChild(childIndex)?.let(queue::addLast)
        }
    }
    return matches.getOrNull(target.index)
}

private fun AccessibilityNodeInfo.matches(target: ActionTarget.Node): Boolean =
    when {
        !target.text.isNullOrBlank() -> text?.toString()?.equals(target.text, ignoreCase = true) == true
        !target.contentDescription.isNullOrBlank() ->
            contentDescription?.toString()?.equals(target.contentDescription, ignoreCase = true) == true

        !target.viewId.isNullOrBlank() -> viewIdResourceName == target.viewId
        else -> false
    }

/** Resolves any target to a screen point, or null when the target is not present. */
internal fun AccessibilityService.resolvePoint(target: ActionTarget): Pair<Int, Int>? =
    when (target) {
        is ActionTarget.Coordinates -> target.x to target.y
        is ActionTarget.Node -> findNode(target)?.let { node -> node.centre() }
        ActionTarget.Focused -> findFocus(AccessibilityNodeInfo.FOCUS_INPUT)?.let { node -> node.centre() }
    }

private fun AccessibilityNodeInfo.centre(): Pair<Int, Int> {
    val rect = Rect()
    getBoundsInScreen(rect)
    return rect.centerX() to rect.centerY()
}

/** Types into the focused editable field. */
internal fun AccessibilityService.setTextIntoFocus(text: String): Boolean {
    val focused = findFocus(AccessibilityNodeInfo.FOCUS_INPUT) ?: return false
    if (!focused.isEditable) {
        return false
    }
    val arguments =
        Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
    return focused.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, arguments)
}

/** Submits the focused field, or types there when the platform supports it. */
internal fun AccessibilityService.submitFocusedField(): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
        return false
    }
    val focused = findFocus(AccessibilityNodeInfo.FOCUS_INPUT) ?: return false
    return focused.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id)
}

/** Deletes one character from the focused field by rewriting its text. */
internal fun AccessibilityService.deleteFromFocus(): Boolean {
    val focused = findFocus(AccessibilityNodeInfo.FOCUS_INPUT) ?: return false
    val current = focused.text?.toString() ?: return false
    val reduced = current.dropLast(1)
    val arguments =
        Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, reduced)
        }
    return focused.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, arguments)
}
