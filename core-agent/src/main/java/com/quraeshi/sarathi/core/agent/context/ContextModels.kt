package com.quraeshi.sarathi.core.agent.context

import com.quraeshi.sarathi.core.model.profile.AssistantProfile

/** Who wrote one turn of the conversation. */
enum class ContextAuthor {
    USER,
    ASSISTANT,
}

/** One standing rule from the assistant's soul, newest first in the prompt. */
data class ContextRule(
    val text: String,
    val createdAt: Long,
)

/** One durable fact about the user, projected for the prompt. */
data class ContextMemory(
    val text: String,
    val category: String,
    val pinned: Boolean,
    val createdAt: Long,
)

/** One recent message of the active thread. */
data class ContextTurn(
    val author: ContextAuthor,
    val text: String,
    val createdAt: Long,
)

/** Everything the assembler needs to build one prompt. */
data class ContextRequest(
    val persona: AssistantProfile,
    val rules: List<ContextRule> = emptyList(),
    val memories: List<ContextMemory> = emptyList(),
    val turns: List<ContextTurn> = emptyList(),
    val budgetTokens: Int = ContextAssembler.DEFAULT_BUDGET_TOKENS,
)

/**
 * The prompt the model receives and a record of what was left out.
 *
 * [systemPrompt] carries the persona, the soul rules and the remembered facts. [turns] carries the
 * recent conversation in chronological order. [omittedRules], [omittedMemories] and [omittedTurns]
 * exist so a caller can tell the user what did not fit instead of silently losing context.
 */
data class AssembledContext(
    val systemPrompt: String,
    val turns: List<ContextTurn>,
    val usedTokens: Int,
    val budgetTokens: Int,
    val omittedRules: Int,
    val omittedMemories: Int,
    val omittedTurns: Int,
)
