@file:OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)

package com.quraeshi.sarathi.core.model.action

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator

/**
 * Where an action points to. Semantic targets are preferred and resolved against the current
 * screen snapshot; raw coordinates are only used when a semantic target cannot be found.
 */
@Serializable
@JsonClassDiscriminator("kind")
sealed interface ActionTarget {
    /** Absolute screen coordinates in pixels. */
    @Serializable
    @SerialName("coordinates")
    data class Coordinates(
        val x: Int,
        val y: Int,
    ) : ActionTarget

    /**
     * Semantic target resolved from the accessibility tree. At least one selector must be set;
     * [index] picks the n-th match when several nodes share the same selector.
     */
    @Serializable
    @SerialName("node")
    data class Node(
        val text: String? = null,
        val contentDescription: String? = null,
        val viewId: String? = null,
        val index: Int = 0,
    ) : ActionTarget

    /** The node that currently holds input focus. */
    @Serializable
    @SerialName("focused")
    data object Focused : ActionTarget
}

/** Absolute point used by gestures that always work in screen coordinates. */
@Serializable
data class Point(
    val x: Int,
    val y: Int,
)

/** Direction of a scroll gesture. */
@Serializable
enum class ScrollDirection {
    @SerialName("up")
    UP,

    @SerialName("down")
    DOWN,

    @SerialName("left")
    LEFT,

    @SerialName("right")
    RIGHT,
}

/** System key actions the agent may press. */
@Serializable
enum class KeyAction {
    @SerialName("back")
    BACK,

    @SerialName("home")
    HOME,

    @SerialName("recents")
    RECENTS,

    @SerialName("enter")
    ENTER,

    @SerialName("delete")
    DELETE,
}

/** Strongly typed action produced by a planner and validated before execution. */
@Serializable
@JsonClassDiscriminator("action")
sealed interface AgentAction {
    @Serializable
    @SerialName("tap")
    data class Tap(
        val target: ActionTarget,
    ) : AgentAction

    @Serializable
    @SerialName("long_press")
    data class LongPress(
        val target: ActionTarget,
        val durationMillis: Int = DEFAULT_LONG_PRESS_MILLIS,
    ) : AgentAction

    @Serializable
    @SerialName("swipe")
    data class Swipe(
        val from: Point,
        val to: Point,
        val durationMillis: Int = DEFAULT_SWIPE_MILLIS,
    ) : AgentAction

    @Serializable
    @SerialName("scroll")
    data class Scroll(
        val direction: ScrollDirection,
        val distancePercent: Int = DEFAULT_SCROLL_PERCENT,
    ) : AgentAction

    @Serializable
    @SerialName("type")
    data class TypeText(
        val text: String,
        val submit: Boolean = false,
    ) : AgentAction

    @Serializable
    @SerialName("key")
    data class PressKey(
        val key: KeyAction,
    ) : AgentAction

    @Serializable
    @SerialName("open_app")
    data class OpenApp(
        val packageName: String,
    ) : AgentAction

    @Serializable
    @SerialName("wait")
    data class Wait(
        val durationMillis: Int = DEFAULT_WAIT_MILLIS,
    ) : AgentAction

    @Serializable
    @SerialName("ask_user")
    data class AskUser(
        val question: String,
    ) : AgentAction

    @Serializable
    @SerialName("done")
    data class Done(
        val summary: String,
    ) : AgentAction

    companion object {
        const val DEFAULT_LONG_PRESS_MILLIS = 600
        const val DEFAULT_SWIPE_MILLIS = 300
        const val DEFAULT_SCROLL_PERCENT = 60
        const val DEFAULT_WAIT_MILLIS = 800
    }
}
