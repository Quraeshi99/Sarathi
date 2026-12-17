package com.quraeshi.sarathi.core.agent.context

import com.quraeshi.sarathi.core.common.text.TokenEstimator
import com.quraeshi.sarathi.core.model.profile.AssistantProfile

/**
 * Builds the prompt for one request inside a fixed token budget.
 *
 * The order is fixed so the same input always produces the same prompt:
 * 1. persona (name, role, tone, preferred form of address, custom instructions),
 * 2. soul rules, newest first,
 * 3. pinned memory, newest first,
 * 4. recent conversation, newest first and then restored to chronological order,
 * 5. remaining memory, newest first, with whatever budget is left.
 *
 * A section stops at the first item that does not fit; it never skips ahead to a smaller item, so
 * the truncation is predictable. The persona block is capped as well, so a very long custom
 * instruction cannot squeeze out the conversation. The final prompt is measured again and cut to
 * the budget, which makes the token limit a guarantee rather than an estimate.
 */
object ContextAssembler {
    /** Default budget for one prompt; leaves room for persona, rules, memory and recent turns. */
    const val DEFAULT_BUDGET_TOKENS = 1200

    /** Smallest budget the assembler accepts; below this nothing useful fits. */
    const val MIN_BUDGET_TOKENS = 200

    /** A custom instruction longer than this is cut; it is a note, not an essay. */
    const val MAX_CUSTOM_INSTRUCTIONS_CHARS = 400

    /** Adds the optional user profile lines; a blank profile adds nothing. */
    private fun appendUserProfile(
        builder: StringBuilder,
        persona: AssistantProfile,
    ) {
        val city = persona.userCity.trim().take(MAX_USER_CITY_CHARS)
        val languages = persona.userLanguages.trim().take(MAX_USER_LANGUAGES_CHARS)
        val about = persona.userAbout.trim().take(MAX_USER_ABOUT_CHARS)
        if (city.isBlank() && languages.isBlank() && about.isBlank()) return
        builder.append(USER_PROFILE_HEADER).append('\n')
        if (city.isNotEmpty()) builder.append(CITY_LABEL).append(city).append('\n')
        if (languages.isNotEmpty()) builder.append(LANGUAGES_LABEL).append(languages).append('\n')
        if (about.isNotEmpty()) builder.append(ABOUT_LABEL).append(about).append('\n')
    }

    /** One conversation turn longer than this is cut before it reaches the prompt. */
    const val MAX_TURN_CHARS = 2000

    /** Names are short; anything longer is a paste accident. */
    const val MAX_NAME_CHARS = 60

    /** Profile fields are context, not an essay; they share the model's limits. */
    const val MAX_USER_CITY_CHARS = AssistantProfile.MAX_USER_CITY_CHARS
    const val MAX_USER_LANGUAGES_CHARS = AssistantProfile.MAX_USER_LANGUAGES_CHARS
    const val MAX_USER_ABOUT_CHARS = AssistantProfile.MAX_USER_ABOUT_CHARS

    private const val PERCENT_DIVISOR = 100
    private const val LINE_OVERHEAD_TOKENS = 1
    private const val PERSONA_BUDGET_PERCENT = 40
    private const val SOUL_BUDGET_PERCENT = 25
    private const val PINNED_BUDGET_PERCENT = 20
    private const val TURNS_BUDGET_PERCENT = 50
    private const val ELLIPSIS = "…"
    private const val USER_PROFILE_HEADER = "User profile:"
    private const val CITY_LABEL = "Lives in: "
    private const val LANGUAGES_LABEL = "Languages: "
    private const val ABOUT_LABEL = "About: "
    private const val RULES_HEADER = "Standing rules (newest first):"
    private const val PINNED_HEADER = "Pinned memory:"
    private const val OTHER_HEADER = "Other memory:"
    private const val BULLET = "- "
    private val WHITESPACE = Regex("\\s+")

    /** Rough token count for mixed English and Hinglish text, rounded up. */
    fun estimateTokens(text: String): Int = TokenEstimator.estimate(text)

    /** Builds the prompt and reports what did not fit. */
    fun assemble(request: ContextRequest): AssembledContext {
        val budget = request.budgetTokens.coerceAtLeast(MIN_BUDGET_TOKENS)
        val builder = StringBuilder(personaBlock(request.persona, budget))
        var used = estimateTokens(builder.toString())

        val rules =
            request.rules.sortedWith(
                compareByDescending<ContextRule> { rule -> rule.createdAt }.thenByDescending { rule -> rule.text },
            )
        used +=
            appendSection(
                builder = builder,
                header = RULES_HEADER,
                lines = rules.map { rule -> BULLET + singleLine(rule.text) },
                allowance = minOf(budget * SOUL_BUDGET_PERCENT / PERCENT_DIVISOR, budget - used),
            )

        val pinned =
            request.memories
                .filter { memory -> memory.pinned }
                .sortedWith(
                    compareByDescending<ContextMemory> { memory -> memory.createdAt }
                        .thenByDescending { memory -> memory.text },
                )
        used +=
            appendSection(
                builder = builder,
                header = PINNED_HEADER,
                lines = pinned.map(::memoryLine),
                allowance = minOf(budget * PINNED_BUDGET_PERCENT / PERCENT_DIVISOR, budget - used),
            )

        val turns = takeTurns(request.turns, budget, used)
        used += turns.tokens

        val loose =
            request.memories
                .filterNot { memory -> memory.pinned }
                .sortedWith(
                    compareByDescending<ContextMemory> { memory -> memory.createdAt }
                        .thenByDescending { memory -> memory.text },
                )
        appendSection(
            builder = builder,
            header = OTHER_HEADER,
            lines = loose.map(::memoryLine),
            allowance = budget - used,
        )

        val prompt = fitToBudget(builder.toString(), budget - turns.tokens)
        val keptRules = countBullets(prompt, RULES_HEADER)
        val keptPinned = countBullets(prompt, PINNED_HEADER)
        val keptOther = countBullets(prompt, OTHER_HEADER)
        return AssembledContext(
            systemPrompt = prompt,
            turns = turns.kept,
            usedTokens = estimateTokens(prompt) + turns.tokens,
            budgetTokens = budget,
            omittedRules = request.rules.size - keptRules,
            omittedMemories = request.memories.size - keptPinned - keptOther,
            omittedTurns = request.turns.size - turns.kept.size,
        )
    }

    /** Persona block, capped so it can never take the whole budget. */
    private fun personaBlock(
        persona: AssistantProfile,
        budget: Int,
    ): String {
        val name = persona.resolvedAssistantName.trim().take(MAX_NAME_CHARS)
        val role =
            persona.role.name
                .lowercase()
                .replace('_', ' ')
        val tone = persona.tone.name.lowercase()
        val builder = StringBuilder()
        builder
            .append("You are ")
            .append(name)
            .append(", a ")
            .append(role)
            .append(".\n")
        builder.append("Tone: ").append(tone).append(".\n")
        val preferredName = persona.userPreferredName.trim().take(MAX_NAME_CHARS)
        if (preferredName.isNotEmpty()) {
            builder.append("Address the user as \"").append(preferredName).append("\".\n")
        }
        appendUserProfile(builder, persona)
        val instructions = persona.customInstructions.trim().take(MAX_CUSTOM_INSTRUCTIONS_CHARS)
        if (instructions.isNotEmpty()) {
            builder.append("Custom instructions:\n").append(instructions).append('\n')
        }
        val cap = budget * PERSONA_BUDGET_PERCENT / PERCENT_DIVISOR
        val text = builder.toString()
        return if (estimateTokens(text) > cap) {
            text.take(cap * TokenEstimator.CHARS_PER_TOKEN - ELLIPSIS.length).trimEnd() + ELLIPSIS
        } else {
            text
        }
    }

    /**
     * Appends a titled list and reports how many tokens and items it used.
     *
     * The header is reserved first, so a section is either present with a title or absent entirely.
     */
    private fun appendSection(
        builder: StringBuilder,
        header: String,
        lines: List<String>,
        allowance: Int,
    ): Int {
        var used = 0
        val headerCost = estimateTokens(header) + LINE_OVERHEAD_TOKENS
        if (lines.isNotEmpty() && allowance > 0 && headerCost < allowance) {
            var left = allowance - headerCost
            val body = StringBuilder()
            var taken = 0
            for (line in lines) {
                val cost = estimateTokens(line) + LINE_OVERHEAD_TOKENS
                if (cost > left) break
                body.append(line).append('\n')
                left -= cost
                taken++
            }
            if (taken > 0) {
                builder
                    .append('\n')
                    .append(header)
                    .append('\n')
                    .append(body)
                used = allowance - left
            }
        }
        return used
    }

    /** Picks the newest turns that fit, then restores chronological order for the model. */
    private fun takeTurns(
        turns: List<ContextTurn>,
        budget: Int,
        alreadyUsed: Int,
    ): TurnSelection {
        val allowance = minOf(budget * TURNS_BUDGET_PERCENT / PERCENT_DIVISOR, budget - alreadyUsed)
        val kept = mutableListOf<ContextTurn>()
        var left = allowance
        val newestFirst =
            turns.sortedWith(
                compareByDescending<ContextTurn> { turn -> turn.createdAt }.thenByDescending { turn -> turn.text },
            )
        for (turn in newestFirst) {
            val cost = estimateTokens(turnLine(turn)) + LINE_OVERHEAD_TOKENS
            if (cost > left) break
            kept += turn
            left -= cost
        }
        return TurnSelection(
            kept = kept.sortedWith(compareBy<ContextTurn> { turn -> turn.createdAt }.thenBy { turn -> turn.text }),
            tokens = allowance - left,
        )
    }

    private fun turnLine(turn: ContextTurn): String {
        val speaker = if (turn.author == ContextAuthor.USER) "User" else "Assistant"
        val text = turn.text.trim()
        val bounded =
            if (text.length > MAX_TURN_CHARS) {
                text.take(MAX_TURN_CHARS - ELLIPSIS.length).trimEnd() + ELLIPSIS
            } else {
                text
            }
        return "$speaker: $bounded"
    }

    private fun memoryLine(memory: ContextMemory): String =
        BULLET + "[${memory.category.lowercase()}] " + singleLine(memory.text)

    /** Collapses newlines and runs of spaces so one rule or memory stays on one prompt line. */
    private fun singleLine(text: String): String = text.replace(WHITESPACE, " ").trim()

    /** Counts the bullet lines that survived under one section header in the final prompt. */
    private fun countBullets(
        prompt: String,
        header: String,
    ): Int {
        val start = prompt.indexOf(header)
        if (start < 0) return 0
        val rest = prompt.substring(start + header.length).trimStart('\n')
        return rest.lineSequence().takeWhile { line -> line.startsWith(BULLET) }.count()
    }

    /**
     * Hard guarantee that the prompt never exceeds the budget left after the turns.
     *
     * The cut happens on a line boundary when one exists, so a bullet is never left half written and
     * the omission counts stay truthful.
     */
    private fun fitToBudget(
        prompt: String,
        budget: Int,
    ): String {
        val trimmed = prompt.trimEnd()
        if (estimateTokens(trimmed) <= budget) return trimmed
        val cut = trimmed.take(budget * TokenEstimator.CHARS_PER_TOKEN)
        val lastNewline = cut.lastIndexOf('\n')
        return if (lastNewline > 0) cut.take(lastNewline).trimEnd() else cut.trimEnd()
    }

    private data class TurnSelection(
        val kept: List<ContextTurn>,
        val tokens: Int,
    )
}
