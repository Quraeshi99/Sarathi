package com.quraeshi.sarathi.service.accessibility

import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import com.quraeshi.sarathi.core.model.action.NodeBounds

/** Wraps the framework node so the tree builder stays free of Android types. */
class AndroidNode(
    private val info: AccessibilityNodeInfo,
) : AccessibilityNode {
    override val text: CharSequence?
        get() = info.text

    override val contentDescription: CharSequence?
        get() = info.contentDescription

    override val viewIdResourceName: String?
        get() = info.viewIdResourceName

    override val className: String?
        get() = info.className?.toString()

    override val isPassword: Boolean
        get() = info.isPassword

    override val isEditable: Boolean
        get() = info.isEditable

    override val isClickable: Boolean
        get() = info.isClickable

    override val isScrollable: Boolean
        get() = info.isScrollable

    override val isFocused: Boolean
        get() = info.isFocused

    override val isEnabled: Boolean
        get() = info.isEnabled

    override val isVisibleToUser: Boolean
        get() = info.isVisibleToUser

    override val bounds: NodeBounds
        get() {
            val rect = Rect()
            info.getBoundsInScreen(rect)
            return NodeBounds(rect.left, rect.top, rect.right, rect.bottom)
        }

    override val childCount: Int
        get() = info.childCount

    override fun childAt(index: Int): AccessibilityNode? = info.getChild(index)?.let(::AndroidNode)
}
