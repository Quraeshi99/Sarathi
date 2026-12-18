package com.quraeshi.sarathi.core.model.action

/** Bounds of one accessibility node in screen pixels. */
data class NodeBounds(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
) {
    val width: Int
        get() = (right - left).coerceAtLeast(0)

    val height: Int
        get() = (bottom - top).coerceAtLeast(0)

    val centerX: Int
        get() = left + width / 2

    val centerY: Int
        get() = top + height / 2

    val isEmpty: Boolean
        get() = width == 0 || height == 0
}

/**
 * One node of the current window hierarchy. Password fields never carry text: the builder clears
 * their content and marks them, so the planner cannot read or leak credentials.
 */
data class NodeSnapshot(
    val index: Int,
    val text: String? = null,
    val contentDescription: String? = null,
    val viewId: String? = null,
    val className: String? = null,
    val bounds: NodeBounds = NodeBounds(0, 0, 0, 0),
    val clickable: Boolean = false,
    val editable: Boolean = false,
    val scrollable: Boolean = false,
    val focused: Boolean = false,
    val enabled: Boolean = true,
    val password: Boolean = false,
) {
    val isProtected: Boolean
        get() = password

    val hasSelector: Boolean
        get() = !text.isNullOrBlank() || !contentDescription.isNullOrBlank() || !viewId.isNullOrBlank()

    /** Short label used in the step log and the compact snapshot text. */
    fun label(): String =
        text?.takeIf { it.isNotBlank() }
            ?: contentDescription?.takeIf { it.isNotBlank() }
            ?: viewId?.takeIf { it.isNotBlank() }
            ?: className.orEmpty()
}

/** Immutable snapshot of the screen handed to the planner. */
data class ScreenSnapshot(
    val packageName: String? = null,
    val windowTitle: String? = null,
    val isSecure: Boolean = false,
    val nodes: List<NodeSnapshot> = emptyList(),
    val capturedAtMillis: Long = 0L,
) {
    val hasPasswordField: Boolean
        get() = nodes.any { it.password }

    /** True when a password field exists and therefore typing must be blocked. */
    val isSensitive: Boolean
        get() = isSecure || hasPasswordField

    /** True when visible, non-password text looks like an instruction aimed at the model. */
    val hasInjectionLikeText: Boolean
        get() =
            nodes.any { node ->
                !node.password && ScreenContentGuard.looksLikePromptInjection(node.label())
            }

    /**
     * Compact, token-bounded rendering for providers. Password nodes and their text are excluded,
     * and the whole output is capped so a huge screen cannot blow up a request.
     */
    fun toCompactText(maxChars: Int = DEFAULT_MAX_CHARS): String {
        if (nodes.isEmpty()) {
            return "No visible nodes."
        }
        val builder = StringBuilder()
        var index = 0
        var full = false
        while (index < nodes.size && !full) {
            val node = nodes[index]
            index++
            val line = node.compactLine()
            if (line != null && builder.length + line.length <= maxChars) {
                builder.append(line)
            } else if (line != null) {
                full = true
            }
        }
        return builder.toString().trimEnd()
    }

    /** Provider-facing rendering that marks all screen text as untrusted data. */
    fun toPromptText(maxChars: Int = DEFAULT_MAX_CHARS): String =
        ScreenContentGuard.quoteUntrusted(toCompactText(maxChars))

    private fun NodeSnapshot.compactLine(): String? {
        if (isProtected) {
            return null
        }
        return buildString {
            append('[').append(index).append("] ")
            append(ScreenContentGuard.sanitizeLabel(label()))
            if (editable) append(" (editable)")
            if (clickable) append(" (clickable)")
            if (scrollable) append(" (scrollable)")
            append(" @").append(bounds.centerX).append(',').append(bounds.centerY)
            append('\n')
        }
    }

    companion object {
        const val DEFAULT_MAX_CHARS = 4_000
        const val MAX_LABEL_CHARS = 80
    }
}
