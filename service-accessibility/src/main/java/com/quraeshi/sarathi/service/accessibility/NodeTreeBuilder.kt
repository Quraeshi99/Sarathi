package com.quraeshi.sarathi.service.accessibility

import com.quraeshi.sarathi.core.model.action.NodeBounds
import com.quraeshi.sarathi.core.model.action.NodeSnapshot

/**
 * Minimal node view the snapshot builder needs. Keeping it separate from
 * [android.view.accessibility.AccessibilityNodeInfo] makes the tree building logic testable
 * without a device.
 */
interface AccessibilityNode {
    val text: CharSequence?
    val contentDescription: CharSequence?
    val viewIdResourceName: String?
    val className: String?
    val isPassword: Boolean
    val isEditable: Boolean
    val isClickable: Boolean
    val isScrollable: Boolean
    val isFocused: Boolean
    val isEnabled: Boolean
    val isVisibleToUser: Boolean
    val bounds: NodeBounds
    val childCount: Int

    fun childAt(index: Int): AccessibilityNode?
}

/**
 * Flattens a window hierarchy into a bounded list of snapshots.
 *
 * Rules: invisible nodes and their subtrees are skipped, the node count is capped, long labels are
 * truncated, and password fields never carry text so credentials cannot leak into a planner
 * request or the step log.
 */
class NodeTreeBuilder(
    private val maxNodes: Int = DEFAULT_MAX_NODES,
    private val maxLabelChars: Int = MAX_LABEL_CHARS,
) {
    fun build(root: AccessibilityNode): List<NodeSnapshot> {
        val snapshots = mutableListOf<NodeSnapshot>()
        val queue = ArrayDeque<AccessibilityNode>()
        queue.addLast(root)

        while (queue.isNotEmpty() && snapshots.size < maxNodes) {
            val node = queue.removeFirst()
            if (!node.isVisibleToUser) {
                continue
            }
            snapshots += node.toSnapshot(index = snapshots.size)
            for (childIndex in 0 until node.childCount) {
                node.childAt(childIndex)?.let(queue::addLast)
            }
        }
        return snapshots
    }

    private fun AccessibilityNode.toSnapshot(index: Int): NodeSnapshot {
        val password = isPassword
        return NodeSnapshot(
            index = index,
            text = if (password) null else text.clean(),
            contentDescription = if (password) null else contentDescription.clean(),
            viewId = viewIdResourceName,
            className = className,
            bounds = bounds,
            clickable = isClickable,
            editable = isEditable,
            scrollable = isScrollable,
            focused = isFocused,
            enabled = isEnabled,
            password = password,
        )
    }

    private fun CharSequence?.clean(): String? {
        val value = this?.toString()?.trim().orEmpty()
        if (value.isEmpty()) {
            return null
        }
        return if (value.length > maxLabelChars) value.take(maxLabelChars) else value
    }

    companion object {
        const val DEFAULT_MAX_NODES = 200
        const val MAX_LABEL_CHARS = 200
    }
}
