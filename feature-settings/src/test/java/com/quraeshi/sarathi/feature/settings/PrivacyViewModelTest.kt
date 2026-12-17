package com.quraeshi.sarathi.feature.settings

import com.quraeshi.sarathi.core.data.repository.LocalDataExporter
import com.quraeshi.sarathi.core.data.repository.LocalStorageManager
import com.quraeshi.sarathi.core.data.repository.PruneReport
import com.quraeshi.sarathi.core.data.repository.SettingsRepository
import com.quraeshi.sarathi.core.data.repository.StorageUsage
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PrivacyViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val settings = FakePrivacySettings()
    private val storage = FakeStorageManager()
    private val exporter = FakeExporter()
    private val now = 1_760_000_000_000L

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state loads usage and saved limits`() =
        runTest(dispatcher) {
            settings.state.value = UserSettings(storageLimits = StorageLimits(memoryRetentionDays = 30))

            val viewModel = createViewModel()
            advanceUntilIdle()

            assertFalse(viewModel.state.value.loading)
            assertEquals(30, viewModel.state.value.limits.memoryRetentionDays)
            assertEquals(StorageUsage(2048L, 3, 2), viewModel.state.value.usage)
        }

    @Test
    fun `export only runs after confirmation and reports the write outcome`() =
        runTest(dispatcher) {
            val viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.requestExport()
            assertTrue(viewModel.state.value.confirmExport)
            assertNull(viewModel.state.value.exportJson)

            viewModel.dismissExport()
            assertFalse(viewModel.state.value.confirmExport)
            assertEquals(0, exporter.calls)

            viewModel.requestExport()
            viewModel.confirmExport()
            advanceUntilIdle()

            assertEquals(1, exporter.calls)
            assertEquals(now, exporter.lastExportedAt)
            assertEquals("{\"ok\":true}", viewModel.state.value.exportJson)
            assertTrue(viewModel.state.value.exporting)

            viewModel.onExportWritten(success = true)
            assertNull(viewModel.state.value.exportJson)
            assertFalse(viewModel.state.value.exporting)
            assertEquals(PrivacyNotice.EXPORT_SAVED, viewModel.state.value.notice)
            viewModel.clearNotice()
            assertNull(viewModel.state.value.notice)
        }

    @Test
    fun `export failure and picker cancellation show distinct notices`() =
        runTest(dispatcher) {
            val viewModel = createViewModel()
            advanceUntilIdle()

            exporter.fail = true
            viewModel.confirmExport()
            advanceUntilIdle()
            assertFalse(viewModel.state.value.exporting)
            assertEquals(PrivacyNotice.EXPORT_FAILED, viewModel.state.value.notice)

            exporter.fail = false
            viewModel.confirmExport()
            advanceUntilIdle()
            viewModel.onExportCancelled()
            assertNull(viewModel.state.value.exportJson)
            assertEquals(PrivacyNotice.EXPORT_CANCELLED, viewModel.state.value.notice)

            viewModel.confirmExport()
            advanceUntilIdle()
            viewModel.onExportWritten(success = false)
            assertEquals(PrivacyNotice.EXPORT_FAILED, viewModel.state.value.notice)
        }

    @Test
    fun `changing limits saves sanitized values and prunes immediately`() =
        runTest(dispatcher) {
            val viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.onLimitsChange(
                StorageLimits(
                    maxDatabaseBytes = 1L,
                    memoryRetentionDays = 30,
                    scheduledHistoryLimit = 1,
                ),
            )
            advanceUntilIdle()

            val saved = settings.state.value.storageLimits
            assertEquals(StorageLimits.MIN_MAX_DATABASE_BYTES, saved.maxDatabaseBytes)
            assertEquals(30, saved.memoryRetentionDays)
            assertEquals(StorageLimits.MIN_SCHEDULED_HISTORY_LIMIT, saved.scheduledHistoryLimit)
            assertEquals(1, storage.pruneCalls)
            assertEquals(PrivacyNotice.PRUNED, viewModel.state.value.notice)
        }

    @Test
    fun `incomplete prune reports that pinned data kept the database over the limit`() =
        runTest(dispatcher) {
            storage.withinLimit = false
            val viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.pruneNow()
            advanceUntilIdle()

            assertEquals(PrivacyNotice.PRUNE_INCOMPLETE, viewModel.state.value.notice)
        }

    @Test
    fun `storage sizes are formatted deterministically`() {
        assertEquals("512.0 KB", formatStorageSize(512L * 1024L))
        assertEquals("2.0 MB", formatStorageSize(2L * 1024L * 1024L))
    }

    private fun createViewModel() =
        PrivacyViewModel(
            settings = settings,
            storage = storage,
            exporter = exporter,
            clock = { now },
        )

    private class FakeExporter : LocalDataExporter {
        var calls = 0
        var lastExportedAt = 0L
        var fail = false

        override suspend fun exportJson(exportedAt: Long): String {
            calls++
            lastExportedAt = exportedAt
            if (fail) error("disk full")
            return "{\"ok\":true}"
        }
    }

    private class FakeStorageManager : LocalStorageManager {
        var usage = StorageUsage(databaseBytes = 2048L, memoryCount = 3, scheduledRunCount = 2)
        var pruneCalls = 0
        var withinLimit = true
        var lastLimits: StorageLimits? = null

        override suspend fun usage(limits: StorageLimits): StorageUsage = usage

        override suspend fun prune(limits: StorageLimits): PruneReport {
            pruneCalls++
            lastLimits = limits
            return PruneReport(
                deletedMemories = 0,
                trimmedRuns = 0,
                databaseBytes = usage.databaseBytes,
                withinLimit = withinLimit,
            )
        }
    }

    private class FakePrivacySettings : SettingsRepository {
        val state = MutableStateFlow(UserSettings())

        override val settings: Flow<UserSettings> = state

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

        override suspend fun updateStorageLimits(limits: StorageLimits) {
            state.value = state.value.copy(storageLimits = limits)
        }
    }
}
