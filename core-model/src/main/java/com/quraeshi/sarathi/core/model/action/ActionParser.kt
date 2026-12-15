package com.quraeshi.sarathi.core.model.action

import com.quraeshi.sarathi.core.common.result.AppError
import com.quraeshi.sarathi.core.common.result.ErrorCode
import com.quraeshi.sarathi.core.common.result.Outcome
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject

/**
 * Strict parser for planner output.
 *
 * The wire format is flat (`action` discriminator plus optional `reason` and `confidence`).
 * Unknown actions, unknown fields, missing fields, and wrong types are rejected instead of being
 * coerced silently.
 */
class ActionParser(
    private val validator: ActionValidator = ActionValidator(),
) {
    fun parse(raw: String): Outcome<ActionPlan> =
        when (val root = decodeObject(raw)) {
            is Outcome.Failure -> root
            is Outcome.Success -> buildPlan(root.value)
        }

    private fun decodeObject(raw: String): Outcome<JsonObject> =
        when {
            raw.isBlank() -> failure("planner returned an empty response")
            else ->
                runCatching { JSON.parseToJsonElement(raw).jsonObject }
                    .fold(
                        onSuccess = { root -> Outcome.Success(root) },
                        onFailure = { error ->
                            failure("planner output is not a JSON object: ${error.safeMessage()}")
                        },
                    )
        }

    private fun buildPlan(root: JsonObject): Outcome<ActionPlan> =
        when (val action = decodeAction(root)) {
            is Outcome.Failure -> action
            is Outcome.Success -> validatePlan(root, action.value)
        }

    private fun validatePlan(
        root: JsonObject,
        action: AgentAction,
    ): Outcome<ActionPlan> =
        when (val reason = readReason(root)) {
            is Outcome.Failure -> reason
            is Outcome.Success -> combine(root, action, reason.value)
        }

    private fun combine(
        root: JsonObject,
        action: AgentAction,
        reason: String,
    ): Outcome<ActionPlan> =
        when (val confidence = readConfidence(root)) {
            is Outcome.Failure -> confidence
            is Outcome.Success ->
                validator.validate(
                    ActionPlan(action = action, reason = reason, confidence = confidence.value),
                )
        }

    private fun decodeAction(root: JsonObject): Outcome<AgentAction> =
        runCatching { JSON.decodeFromJsonElement<AgentAction>(actionOnly(root)) }
            .fold(
                onSuccess = { action -> Outcome.Success(action) },
                onFailure = { error ->
                    failure("unsupported or malformed action: ${error.safeMessage()}")
                },
            )

    private fun readReason(root: JsonObject): Outcome<String> =
        when (val element = root[REASON_KEY]) {
            null -> Outcome.Success("")
            is JsonPrimitive -> stringValue(element, "reason")
            else -> failure("reason must be a string")
        }

    private fun readConfidence(root: JsonObject): Outcome<Double> =
        when (val element = root[CONFIDENCE_KEY]) {
            null -> Outcome.Success(ActionPlan.DEFAULT_CONFIDENCE)
            is JsonPrimitive -> numberValue(element)
            else -> failure("confidence must be a number")
        }

    private fun stringValue(
        element: JsonPrimitive,
        field: String,
    ): Outcome<String> =
        if (element.isString) {
            Outcome.Success(element.content)
        } else {
            failure("$field must be a string")
        }

    private fun numberValue(element: JsonPrimitive): Outcome<Double> {
        val value = element.doubleOrNull
        return if (value == null) failure("confidence must be a number") else Outcome.Success(value)
    }

    /** Strips the plan envelope so the action decoder stays strict about action fields. */
    private fun actionOnly(root: JsonObject): JsonObject =
        buildJsonObject {
            root.forEach { (key, value) ->
                if (key != REASON_KEY && key != CONFIDENCE_KEY) {
                    put(key, value)
                }
            }
        }

    private fun Throwable.safeMessage(): String = (message ?: this::class.simpleName.orEmpty()).take(MAX_ERROR_CHARS)

    private fun <T> failure(message: String): Outcome<T> =
        Outcome.Failure(AppError(code = ErrorCode.VALIDATION, message = message))

    private companion object {
        const val REASON_KEY = "reason"
        const val CONFIDENCE_KEY = "confidence"
        const val MAX_ERROR_CHARS = 200

        val JSON =
            Json {
                classDiscriminator = "action"
                ignoreUnknownKeys = false
                isLenient = false
                coerceInputValues = false
            }
    }
}
