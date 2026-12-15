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

/**
 * Finds the field to type into.
 *
 * The focused field wins, but many screens (the Settings search bar, for example) do not focus
 * their input until it is tapped. Falling back to a visible editable node means a plain
 * "search battery" still works right after an app opens.
 */
internal fun AccessibilityService.findTextTarget(): AccessibilityNodeInfo? = focusedEditable() ?: firstVisibleEditable()

private fun AccessibilityService.focusedEditable(): AccessibilityNodeInfo? =
    findFocus(AccessibilityNodeInfo.FOCUS_INPUT)?.takeIf { node -> node.isEditable }

private fun AccessibilityService.firstVisibleEditable(): AccessibilityNodeInfo? {
    val root = rootInActiveWindow ?: return null
    val editable = mutableListOf<AccessibilityNodeInfo>()
    val queue = ArrayDeque<AccessibilityNodeInfo>()
    queue.addLast(root)
    while (queue.isNotEmpty() && editable.size < MAX_TEXT_CANDIDATES) {
        val node = queue.removeFirst()
        if (node.isEditable && node.isVisibleToUser && node.isEnabled) {
            editable += node
        }
        for (childIndex in 0 until node.childCount) {
            node.getChild(childIndex)?.let(queue::addLast)
        }
    }
    return editable.firstOrNull { node -> node.looksLikeSearchField() } ?: editable.firstOrNull()
}

private fun AccessibilityNodeInfo.looksLikeSearchField(): Boolean {
    val viewId = viewIdResourceName?.lowercase().orEmpty()
    val label =
        (text?.toString().orEmpty() + " " + contentDescription?.toString().orEmpty()).lowercase()
    return viewId.contains("search") || label.contains("search") || label.contains("खोज")
}

/** Writes text into a field, focusing it first so the keyboard and cursor agree. */
internal fun AccessibilityService.setTextInto(
    node: AccessibilityNodeInfo,
    text: String,
): Boolean {
    node.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
    val arguments =
        Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
    return node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, arguments)
}

/** Submits a field through the IME, falling back to whatever currently holds input focus. */
internal fun AccessibilityService.submit(node: AccessibilityNodeInfo): Boolean =
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
        false
    } else {
        val action = AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id
        node.performAction(action) || (findFocus(AccessibilityNodeInfo.FOCUS_INPUT)?.performAction(action) == true)
    }

/** Deletes one character from a field by rewriting its text. */
internal fun AccessibilityService.deleteFrom(node: AccessibilityNodeInfo): Boolean {
    val current = node.text?.toString() ?: return false
    val arguments =
        Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, current.dropLast(1))
        }
    return node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, arguments)
}

private const val MAX_TEXT_CANDIDATES = 40
