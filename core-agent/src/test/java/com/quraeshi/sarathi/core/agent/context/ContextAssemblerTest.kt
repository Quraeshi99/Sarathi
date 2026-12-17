package com.quraeshi.sarathi.core.agent.context

import com.quraeshi.sarathi.core.model.profile.AssistantProfile
import com.quraeshi.sarathi.core.model.profile.AssistantRole
import com.quraeshi.sarathi.core.model.profile.AssistantTone
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ContextAssemblerTest {
    private val persona =
        AssistantProfile(
            assistantName = "Mitra",
            role = AssistantRole.STUDY_PARTNER,
            tone = AssistantTone.CALM,
            customInstructions = "Prefer short answers.",
            userPreferredName = "Alex",
        )

    @Test
    fun `persona fields reach the prompt`() {
        val prompt = ContextAssembler.assemble(ContextRequest(persona = persona)).systemPrompt

        assertTrue(prompt.contains("You are Mitra, a study partner."), prompt)
        assertTrue(prompt.contains("Tone: calm."), prompt)
        assertTrue(prompt.contains("Address the user as \"Alex\"."), prompt)
        assertTrue(prompt.contains("Prefer short answers."), prompt)
    }

    @Test
    fun `user profile fields reach the prompt`() {
        val prompt =
            ContextAssembler
                .assemble(
                    ContextRequest(
                        persona =
                            AssistantProfile(
                                userPreferredName = "Alex",
                                userCity = "Pune",
                                userLanguages = "Hindi, English",
                                userAbout = "Works night shifts.",
                            ),
                    ),
                ).systemPrompt

        assertTrue(prompt.contains("User profile:"), prompt)
        assertTrue(prompt.contains("Lives in: Pune"), prompt)
        assertTrue(prompt.contains("Languages: Hindi, English"), prompt)
        assertTrue(prompt.contains("About: Works night shifts."), prompt)
    }

    @Test
    fun `a blank user profile adds no lines`() {
        val prompt =
            ContextAssembler
                .assemble(ContextRequest(persona = AssistantProfile(userCity = " ", userAbout = " ")))
                .systemPrompt

        assertFalse(prompt.contains("User profile:"), prompt)
        assertFalse(prompt.contains("Lives in:"), prompt)
        assertFalse(prompt.contains("About:"), prompt)
    }

    @Test
    fun `a long user profile field is bounded`() {
        val prompt =
            ContextAssembler
                .assemble(
                    ContextRequest(
                        persona = AssistantProfile(userAbout = "a".repeat(ContextAssembler.MAX_USER_ABOUT_CHARS + 50)),
                    ),
                ).systemPrompt

        assertTrue(prompt.contains("a".repeat(ContextAssembler.MAX_USER_ABOUT_CHARS)), prompt)
        assertFalse(prompt.contains("a".repeat(ContextAssembler.MAX_USER_ABOUT_CHARS + 1)), prompt)
    }

    @Test
    fun `a cleared assistant name falls back to the default`() {
        val prompt =
            ContextAssembler
                .assemble(ContextRequest(persona = AssistantProfile(assistantName = "   ")))
                .systemPrompt

        assertTrue(prompt.contains("You are ${AssistantProfile.DEFAULT_ASSISTANT_NAME},"), prompt)
    }

    @Test
    fun `a blank preferred name and blank instructions add no lines`() {
        val prompt =
            ContextAssembler
                .assemble(ContextRequest(persona = AssistantProfile(userPreferredName = " ", customInstructions = " ")))
                .systemPrompt

        assertFalse(prompt.contains("Address the user as"), prompt)
        assertFalse(prompt.contains("Custom instructions:"), prompt)
    }

    @Test
    fun `soul rules reach the prompt newest first`() {
        val prompt =
            ContextAssembler
                .assemble(
                    ContextRequest(
                        persona = persona,
                        rules =
                            listOf(
                                ContextRule(text = "Older rule", createdAt = 1),
                                ContextRule(text = "Newer rule", createdAt = 2),
                            ),
                    ),
                ).systemPrompt

        assertTrue(prompt.contains("- Newer rule"), prompt)
        assertTrue(prompt.contains("- Older rule"), prompt)
        assertTrue(prompt.indexOf("Newer rule") < prompt.indexOf("Older rule"), prompt)
    }

    @Test
    fun `pinned memory is separated from other memory`() {
        val prompt =
            ContextAssembler
                .assemble(
                    ContextRequest(
                        persona = persona,
                        memories =
                            listOf(
                                ContextMemory("Likes filter coffee", "PREFERENCE", pinned = false, createdAt = 2),
                                ContextMemory("Home is in Pune", "FACT", pinned = true, createdAt = 1),
                            ),
                    ),
                ).systemPrompt

        assertTrue(prompt.contains("Pinned memory:"), prompt)
        assertTrue(prompt.contains("Other memory:"), prompt)
        assertTrue(prompt.indexOf("Home is in Pune") < prompt.indexOf("Likes filter coffee"), prompt)
    }

    @Test
    fun `recent turns keep chronological order for the model`() {
        val context =
            ContextAssembler.assemble(
                ContextRequest(
                    persona = persona,
                    turns =
                        listOf(
                            ContextTurn(ContextAuthor.USER, "first", createdAt = 1),
                            ContextTurn(ContextAuthor.ASSISTANT, "second", createdAt = 2),
                            ContextTurn(ContextAuthor.USER, "third", createdAt = 3),
                        ),
                ),
            )

        assertEquals(listOf("first", "second", "third"), context.turns.map { turn -> turn.text })
        assertEquals(0, context.omittedTurns)
    }

    @Test
    fun `the same request always produces the same prompt`() {
        val request =
            ContextRequest(
                persona = persona,
                rules = listOf(ContextRule("Be brief", 3), ContextRule("Always reply in Hindi", 1)),
                memories = listOf(ContextMemory("Likes tea", "PREFERENCE", pinned = true, createdAt = 5)),
                turns = listOf(ContextTurn(ContextAuthor.USER, "hello", createdAt = 1)),
            )

        assertEquals(
            ContextAssembler.assemble(request).systemPrompt,
            ContextAssembler.assemble(request).systemPrompt,
        )
    }

    @Test
    fun `a tight budget drops the oldest turns and stays inside the limit`() {
        val turns =
            (1..40).map { index ->
                ContextTurn(
                    author = if (index % 2 == 0) ContextAuthor.ASSISTANT else ContextAuthor.USER,
                    text = "turn $index " + "x".repeat(200),
                    createdAt = index.toLong(),
                )
            }

        val context =
            ContextAssembler.assemble(
                ContextRequest(
                    persona = persona,
                    turns = turns,
                    budgetTokens = ContextAssembler.MIN_BUDGET_TOKENS,
                ),
            )

        assertTrue(context.usedTokens <= context.budgetTokens, "used ${context.usedTokens} of ${context.budgetTokens}")
        assertTrue(context.omittedTurns > 0)
        assertTrue(context.turns.any { turn -> turn.text.startsWith("turn 40 ") }, "newest turn must survive")
        assertFalse(context.turns.any { turn -> turn.text.startsWith("turn 1 ") }, "oldest turn must be dropped")
    }

    @Test
    fun `a tight budget drops rules and memory instead of overflowing`() {
        val rules = (1..30).map { index -> ContextRule("rule $index " + "r".repeat(120), createdAt = index.toLong()) }
        val memories =
            (1..30).map { index ->
                ContextMemory(
                    "memory $index " + "m".repeat(120),
                    "FACT",
                    pinned = index % 2 == 0,
                    createdAt = index.toLong(),
                )
            }

        val context =
            ContextAssembler.assemble(
                ContextRequest(
                    persona = persona,
                    rules = rules,
                    memories = memories,
                    turns = listOf(ContextTurn(ContextAuthor.USER, "hello", 1)),
                    budgetTokens = ContextAssembler.MIN_BUDGET_TOKENS,
                ),
            )

        assertTrue(context.usedTokens <= context.budgetTokens)
        assertTrue(context.omittedRules > 0)
        assertTrue(context.omittedMemories > 0)
        assertTrue(context.systemPrompt.contains("You are Mitra,"), "persona must never be dropped")
    }

    @Test
    fun `a long custom instruction is bounded`() {
        val prompt =
            ContextAssembler
                .assemble(
                    ContextRequest(
                        persona = AssistantProfile(customInstructions = "a".repeat(2000)),
                    ),
                ).systemPrompt

        assertTrue(
            prompt.contains("a".repeat(ContextAssembler.MAX_CUSTOM_INSTRUCTIONS_CHARS)),
            "the allowed instruction length must be present",
        )
        assertFalse(prompt.contains("a".repeat(ContextAssembler.MAX_CUSTOM_INSTRUCTIONS_CHARS + 1)))
    }

    @Test
    fun `an empty request produces only the persona block`() {
        val context = ContextAssembler.assemble(ContextRequest(persona = persona))

        assertFalse(context.systemPrompt.contains("Standing rules"), context.systemPrompt)
        assertFalse(context.systemPrompt.contains("Pinned memory"), context.systemPrompt)
        assertTrue(context.turns.isEmpty())
        assertEquals(0, context.omittedRules)
        assertEquals(0, context.omittedMemories)
    }

    @Test
    fun `token estimates round up and never return zero for text`() {
        assertEquals(0, ContextAssembler.estimateTokens(""))
        assertEquals(1, ContextAssembler.estimateTokens("a"))
        assertEquals(1, ContextAssembler.estimateTokens("abcd"))
        assertEquals(2, ContextAssembler.estimateTokens("abcde"))
    }

    @Test
    fun `a tiny requested budget is raised to the safe minimum`() {
        val context = ContextAssembler.assemble(ContextRequest(persona = persona, budgetTokens = 1))

        assertEquals(ContextAssembler.MIN_BUDGET_TOKENS, context.budgetTokens)
    }
}
