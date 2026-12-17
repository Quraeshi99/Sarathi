package com.quraeshi.sarathi.feature.chat

import com.quraeshi.sarathi.core.data.db.MemoryCategory
import com.quraeshi.sarathi.core.data.repository.MemoryEditResult
import com.quraeshi.sarathi.core.data.repository.MemoryExtractor
import com.quraeshi.sarathi.core.data.repository.MemoryItem
import com.quraeshi.sarathi.core.data.repository.MemoryRepository
import com.quraeshi.sarathi.core.data.repository.RememberResult
import com.quraeshi.sarathi.core.data.repository.SettingsRepository
import com.quraeshi.sarathi.core.model.domain.AvatarChoice
import com.quraeshi.sarathi.core.model.domain.RoutingMode
import com.quraeshi.sarathi.core.model.profile.AssistantProfile
import com.quraeshi.sarathi.core.model.settings.AppTheme
import com.quraeshi.sarathi.core.model.settings.OnboardingStep
import com.quraeshi.sarathi.core.model.settings.ProviderSelection
import com.quraeshi.sarathi.core.model.settings.SafetyLimits
import com.quraeshi.sarathi.core.model.settings.StorageLimits
import com.quraeshi.sarathi.core.model.settings.ThemeMode
import com.quraeshi.sarathi.core.model.settings.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AutoMemoryRecorderTest {
    @Test
    fun `an enabled recorder stores an extracted fact with its category and session`() =
        runTest {
            val memories = FakeMemoryRepository()
            val recorder = AutoMemoryRecorder(MemoryExtractor(), memories, FakeSettingsRepository(enabled = true))

            val stored = recorder.record("I live in Pune", sessionId = 7L)

            assertTrue(stored)
            assertEquals(listOf(Triple("I live in Pune", MemoryCategory.IDENTITY, 7L)), memories.remembered)
        }

    @Test
    fun `a disabled recorder keeps facts out of memory`() =
        runTest {
            val memories = FakeMemoryRepository()
            val recorder = AutoMemoryRecorder(MemoryExtractor(), memories, FakeSettingsRepository(enabled = false))

            val stored = recorder.record("I live in Pune", sessionId = 7L)

            assertFalse(stored)
            assertTrue(memories.remembered.isEmpty())
        }

    @Test
    fun `a message without a durable fact is ignored`() =
        runTest {
            val memories = FakeMemoryRepository()
            val recorder = AutoMemoryRecorder(MemoryExtractor(), memories, FakeSettingsRepository(enabled = true))

            val stored = recorder.record("open settings", sessionId = 7L)

            assertFalse(stored)
            assertTrue(memories.remembered.isEmpty())
        }

    @Test
    fun `an explicit remember message is left to the explicit path`() =
        runTest {
            val memories = FakeMemoryRepository()
            val recorder = AutoMemoryRecorder(MemoryExtractor(), memories, FakeSettingsRepository(enabled = true))

            val stored = recorder.record("remember that I live in Pune", sessionId = 7L)

            assertFalse(stored)
            assertTrue(memories.remembered.isEmpty())
        }

    @Test
    fun `a rejected or failing write never throws`() =
        runTest {
            val rejected = FakeMemoryRepository(result = RememberResult.Rejected)
            val recorder = AutoMemoryRecorder(MemoryExtractor(), rejected, FakeSettingsRepository(enabled = true))

            assertFalse(recorder.record("I live in Pune", sessionId = null))

            val failing = FakeMemoryRepository(failure = true)
            val recorderWithFailingStore =
                AutoMemoryRecorder(MemoryExtractor(), failing, FakeSettingsRepository(enabled = true))

            assertFalse(recorderWithFailingStore.record("I live in Pune", sessionId = null))
        }

    @Test
    fun `a pinned conflict is not reported as stored`() =
        runTest {
            val kept =
                MemoryItem(
                    id = 9,
                    category = MemoryCategory.IDENTITY,
                    text = "Lives in Pune",
                    pinned = true,
                    createdAt = 0,
                    expiresAt = null,
                    sourceSessionId = null,
                )
            val memories = FakeMemoryRepository(result = RememberResult.Conflict(kept))
            val recorder = AutoMemoryRecorder(MemoryExtractor(), memories, FakeSettingsRepository(enabled = true))

            assertFalse(recorder.record("I live in Mumbai", sessionId = 7L))
        }

    @Test
    fun `a failing settings read counts as disabled and never throws`() =
        runTest {
            val memories = FakeMemoryRepository()
            val recorder = AutoMemoryRecorder(MemoryExtractor(), memories, BrokenSettingsRepository())

            val stored = recorder.record("I live in Pune", sessionId = 7L)

            assertFalse(stored)
            assertTrue(memories.remembered.isEmpty())
        }

    private class FakeSettingsRepository(
        private val enabled: Boolean,
    ) : SettingsRepository {
        override val settings: Flow<UserSettings> = flowOf(UserSettings(automaticMemory = enabled))

        override suspend fun updateAssistantProfile(profile: AssistantProfile) = Unit

        override suspend fun updateVoiceProvider(selection: ProviderSelection) = Unit

        override suspend fun updateActionProvider(selection: ProviderSelection) = Unit

        override suspend fun updateAvatarChoice(choice: AvatarChoice) = Unit

        override suspend fun updateRoutingMode(mode: RoutingMode) = Unit

        override suspend fun setOnboardingStep(step: OnboardingStep) = Unit

        override suspend fun setOnboardingCompleted(completed: Boolean) = Unit

        override suspend fun updateSafetyLimits(limits: SafetyLimits) = Unit

        override suspend fun updateThemeMode(mode: ThemeMode) = Unit

        override suspend fun updateAppTheme(theme: AppTheme) = Unit

        override suspend fun updateAutomaticMemory(enabled: Boolean) = Unit

        override suspend fun updateStorageLimits(limits: StorageLimits) = Unit
    }

    private class BrokenSettingsRepository : SettingsRepository by FakeSettingsRepository(enabled = true) {
        override val settings: Flow<UserSettings> = flow { error("disk damaged") }
    }

    private class FakeMemoryRepository(
        private val result: RememberResult? = null,
        private val failure: Boolean = false,
    ) : MemoryRepository {
        val remembered = mutableListOf<Triple<String, MemoryCategory, Long?>>()

        override fun observeMemories(): Flow<List<MemoryItem>> = flowOf(emptyList())

        override fun search(query: String): Flow<List<MemoryItem>> = flowOf(emptyList())

        override suspend fun remember(
            text: String,
            category: MemoryCategory,
            sourceSessionId: Long?,
            expiresAt: Long?,
        ): RememberResult {
            if (failure) error("disk full")
            remembered += Triple(text, category, sourceSessionId)
            return result
                ?: RememberResult.Stored(
                    item =
                        MemoryItem(
                            id = 1,
                            category = category,
                            text = text,
                            pinned = false,
                            createdAt = 0,
                            expiresAt = null,
                            sourceSessionId = sourceSessionId,
                        ),
                    redacted = false,
                )
        }

        override suspend fun edit(
            id: Long,
            text: String,
        ): MemoryEditResult = MemoryEditResult.NotFound

        override suspend fun setPinned(
            id: Long,
            pinned: Boolean,
        ) = Unit

        override suspend fun forget(id: Long) = Unit

        override suspend fun forgetAll() = Unit

        override suspend fun count(): Int = 0
    }
}
