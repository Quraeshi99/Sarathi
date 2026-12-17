package com.quraeshi.sarathi.feature.settings

import com.quraeshi.sarathi.core.data.repository.ScheduledTaskError
import com.quraeshi.sarathi.core.data.repository.ScheduledTaskRepository
import com.quraeshi.sarathi.core.data.repository.ScheduledTaskResult
import com.quraeshi.sarathi.core.data.repository.ScheduledTaskRun
import com.quraeshi.sarathi.core.model.schedule.ScheduledRunStatus
import com.quraeshi.sarathi.core.model.schedule.ScheduledTask
import com.quraeshi.sarathi.core.model.schedule.TaskKind
import com.quraeshi.sarathi.core.model.schedule.TaskRecurrence
import com.quraeshi.sarathi.core.model.schedule.TaskStatus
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
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ScheduledViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val repository = FakeScheduledRepository()
    private val now = 1_000_000L

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `tasks and runs flow into state grouped by date`() =
        runTest(dispatcher) {
            repository.tasks.value = listOf(task(1, now + 1000), task(2, now + DAY))
            repository.runs.value =
                listOf(
                    ScheduledTaskRun(
                        id = 9,
                        taskId = 1,
                        taskTitle = "Task 1",
                        kind = TaskKind.REMINDER,
                        status = ScheduledRunStatus.SUCCEEDED,
                        reason = null,
                        scheduledFor = now,
                        ranAt = now,
                    ),
                )

            val viewModel = ScheduledViewModel(repository, clock = { now })
            advanceUntilIdle()

            assertEquals(false, viewModel.state.value.loading)
            assertEquals(
                listOf(1L),
                viewModel.state.value.sections.today
                    .map { it.id },
            )
            assertEquals(
                9L,
                viewModel.state.value.runs
                    .single()
                    .id,
            )
            viewModel.onTabChange(ScheduledTab.HISTORY)
            assertEquals(ScheduledTab.HISTORY, viewModel.state.value.tab)
        }

    @Test
    fun `edit sends the new title and recurrence and reports success or failure`() =
        runTest(dispatcher) {
            repository.tasks.value = listOf(task(1, now + 1000))
            val viewModel = ScheduledViewModel(repository, clock = { now })
            advanceUntilIdle()
            val item =
                viewModel.state.value.sections.today
                    .single()

            viewModel.requestEdit(item)
            assertEquals("Task 1", viewModel.state.value.editTitle)
            viewModel.onEditTitleChange("Renamed")
            viewModel.onEditRecurrenceChange(TaskRecurrence.DAILY)
            viewModel.confirmEdit()
            advanceUntilIdle()

            assertEquals(listOf(EditCall(1, "Renamed", now + 1000, TaskRecurrence.DAILY)), repository.edits)
            assertEquals(ScheduledNotice.SAVED, viewModel.state.value.notice)
            viewModel.clearNotice()
            assertNull(viewModel.state.value.notice)

            repository.rejectNextEdit = true
            viewModel.requestEdit(item)
            viewModel.onEditTitleChange("  ")
            viewModel.confirmEdit()
            advanceUntilIdle()
            assertEquals(ScheduledNotice.EDIT_FAILED, viewModel.state.value.notice)
        }

    @Test
    fun `delete is confirmed first and then delegates`() =
        runTest(dispatcher) {
            repository.tasks.value = listOf(task(1, now + 1000))
            val viewModel = ScheduledViewModel(repository, clock = { now })
            advanceUntilIdle()
            val item =
                viewModel.state.value.sections.today
                    .single()

            viewModel.requestDelete(item)
            assertEquals(item, viewModel.state.value.pendingDelete)
            viewModel.confirmDelete()
            advanceUntilIdle()

            assertEquals(listOf(1L), repository.deleted)
            assertEquals(ScheduledNotice.DELETED, viewModel.state.value.notice)
        }

    @Test
    fun `pause resume and retry call the repository with the right ids`() =
        runTest(dispatcher) {
            val active = task(1, now + 1000)
            val missed = task(2, now - 1000, TaskStatus.MISSED)
            repository.tasks.value = listOf(active, missed)
            val viewModel = ScheduledViewModel(repository, clock = { now })
            advanceUntilIdle()

            viewModel.pause(active)
            viewModel.resume(active)
            viewModel.retry(missed)
            advanceUntilIdle()

            assertEquals(listOf(1L), repository.paused)
            assertEquals(listOf(1L), repository.resumed)
            assertEquals(listOf(2L to (now + RETRY_DELAY)), repository.snoozed)
        }

    private fun task(
        id: Long,
        triggerAt: Long,
        status: TaskStatus = TaskStatus.ACTIVE,
    ) = ScheduledTask(
        id = id,
        title = "Task $id",
        triggerAt = triggerAt,
        status = status,
    )

    private data class EditCall(
        val id: Long,
        val title: String,
        val triggerAt: Long,
        val recurrence: TaskRecurrence,
    )

    private class FakeScheduledRepository : ScheduledTaskRepository {
        val tasks = MutableStateFlow<List<ScheduledTask>>(emptyList())
        val runs = MutableStateFlow<List<ScheduledTaskRun>>(emptyList())
        val deleted = mutableListOf<Long>()
        val paused = mutableListOf<Long>()
        val resumed = mutableListOf<Long>()
        val snoozed = mutableListOf<Pair<Long, Long>>()
        val edits = mutableListOf<EditCall>()
        var rejectNextEdit = false

        override fun observeTasks(): Flow<List<ScheduledTask>> = tasks

        override fun observeRuns(limit: Int): Flow<List<ScheduledTaskRun>> = runs

        override suspend fun find(id: Long): ScheduledTask? = tasks.value.firstOrNull { it.id == id }

        override suspend fun createReminder(
            title: String,
            triggerAt: Long,
            recurrence: TaskRecurrence,
            sourceSessionId: Long?,
        ): ScheduledTaskResult = ScheduledTaskResult.Rejected(ScheduledTaskError.EMPTY_TITLE)

        override suspend fun createAutomation(
            title: String,
            prompt: String,
            triggerAt: Long,
            recurrence: TaskRecurrence,
            sourceSessionId: Long?,
        ): ScheduledTaskResult = ScheduledTaskResult.Rejected(ScheduledTaskError.EMPTY_TITLE)

        override suspend fun update(
            id: Long,
            title: String,
            triggerAt: Long,
            recurrence: TaskRecurrence,
        ): ScheduledTaskResult {
            if (rejectNextEdit) {
                return ScheduledTaskResult.Rejected(ScheduledTaskError.EMPTY_TITLE)
            }
            edits += EditCall(id, title, triggerAt, recurrence)
            return ScheduledTaskResult.Saved(
                tasks.value.first { it.id == id }.copy(title = title, recurrence = recurrence),
            )
        }

        override suspend fun pause(id: Long) {
            paused += id
        }

        override suspend fun resume(id: Long) {
            resumed += id
        }

        override suspend fun snooze(
            id: Long,
            until: Long,
        ) {
            snoozed += id to until
        }

        override suspend fun delete(id: Long) {
            deleted += id
        }

        override suspend fun recordRun(
            taskId: Long,
            status: ScheduledRunStatus,
            reason: String?,
            ranAt: Long,
            historyLimit: Int,
        ): ScheduledTask? = null
    }

    private companion object {
        const val DAY = 24L * 60L * 60L * 1000L
        const val RETRY_DELAY = 10L * 60L * 1000L
    }
}
