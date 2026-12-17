package com.quraeshi.sarathi.core.data.repository

import com.quraeshi.sarathi.core.data.db.ScheduledTaskDao
import com.quraeshi.sarathi.core.data.db.ScheduledTaskEntity
import com.quraeshi.sarathi.core.data.db.ScheduledTaskRunEntity
import com.quraeshi.sarathi.core.data.db.ScheduledTaskRunRow
import com.quraeshi.sarathi.core.model.schedule.ScheduledRunStatus
import com.quraeshi.sarathi.core.model.schedule.ScheduledTask
import com.quraeshi.sarathi.core.model.schedule.TaskRecurrence
import com.quraeshi.sarathi.core.model.schedule.TaskScheduler
import com.quraeshi.sarathi.core.model.schedule.TaskStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.ZoneId
import java.util.concurrent.TimeUnit

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class RoomScheduledTaskRepositoryTest {
    private val dao = FakeScheduledTaskDao()
    private val scheduler = RecordingTaskScheduler()
    private val now = 1_760_000_000_000L
    private val zone = ZoneId.of("Asia/Kolkata")
    private val repository =
        RoomScheduledTaskRepository(
            dao = dao,
            scheduler = scheduler,
            clock = { now },
            io = UnconfinedTestDispatcher(),
            zone = zone,
        )

    @Test
    fun `creating a reminder stores it and schedules work`() =
        runTest {
            val result =
                repository.createReminder(
                    title = "  Drink   water ",
                    triggerAt = now + HOUR,
                    recurrence = TaskRecurrence.ONCE,
                    sourceSessionId = 4,
                )

            val saved = (result as ScheduledTaskResult.Saved).task
            assertEquals("Drink water", saved.title)
            assertEquals(now, saved.createdAt)
            assertEquals(4, saved.sourceSessionId)
            assertEquals(listOf(saved), scheduler.scheduled)
            assertEquals(saved, repository.observeTasks().first().single())
        }

    @Test
    fun `blank titles and non-positive times are rejected before touching storage`() =
        runTest {
            assertEquals(
                ScheduledTaskResult.Rejected(ScheduledTaskError.EMPTY_TITLE),
                repository.createReminder("  ", now + HOUR),
            )
            assertEquals(
                ScheduledTaskResult.Rejected(ScheduledTaskError.INVALID_TIME),
                repository.createReminder("drink water", 0L),
            )
            assertTrue(dao.rows.value.isEmpty())
            assertTrue(scheduler.scheduled.isEmpty())
        }

    @Test
    fun `a duplicate active reminder at the same time and title is rejected`() =
        runTest {
            repository.createReminder("Drink water", now + HOUR)

            assertEquals(
                ScheduledTaskResult.Rejected(ScheduledTaskError.ALREADY_EXISTS),
                repository.createReminder("drink water", now + HOUR),
            )
            assertEquals(1, dao.rows.value.size)
        }

    @Test
    fun `pause cancels the alarm and resume re-arms it`() =
        runTest {
            val task = createdReminder("Drink water", now + HOUR)

            repository.pause(task.id)
            assertEquals(
                TaskStatus.PAUSED.name,
                dao.rows.value
                    .single()
                    .status,
            )
            assertEquals(listOf(task.id), scheduler.cancelled)

            repository.resume(task.id)
            assertEquals(
                TaskStatus.ACTIVE.name,
                dao.rows.value
                    .single()
                    .status,
            )
            assertEquals(
                now + HOUR,
                dao.rows.value
                    .single()
                    .triggerAt,
            )
            assertEquals(2, scheduler.scheduled.size)
        }

    @Test
    fun `resuming a past recurring task advances it to a future occurrence`() =
        runTest {
            val past = now - DAY
            val created = repository.createReminder("medicine", past, TaskRecurrence.DAILY)
            val task = (created as ScheduledTaskResult.Saved).task
            repository.pause(task.id)

            repository.resume(task.id)

            assertTrue(
                dao.rows.value
                    .single()
                    .triggerAt > now,
                "resumed trigger must be in the future",
            )
        }

    @Test
    fun `a one-time run completes the task and records history`() =
        runTest {
            val task = createdReminder("Drink water", now + HOUR)

            repository.recordRun(task.id, ScheduledRunStatus.SUCCEEDED, null, now + HOUR)

            val stored = dao.rows.value.single()
            assertEquals(TaskStatus.COMPLETED.name, stored.status)
            assertEquals(ScheduledRunStatus.SUCCEEDED.name, stored.lastRunStatus)
            assertEquals(task.id, scheduler.cancelled.last())
            val runs = repository.observeRuns().first()
            assertEquals(1, runs.size)
            assertEquals("Drink water", runs.single().taskTitle)
        }

    @Test
    fun `a recurring run moves the trigger forward and keeps the task active`() =
        runTest {
            val start = now + HOUR
            val created = repository.createReminder("medicine", start, TaskRecurrence.DAILY)
            val task = (created as ScheduledTaskResult.Saved).task

            repository.recordRun(task.id, ScheduledRunStatus.SUCCEEDED, null, start)

            val stored = dao.rows.value.single()
            assertEquals(TaskStatus.ACTIVE.name, stored.status)
            assertEquals(start + DAY, stored.triggerAt)
            assertEquals(start + DAY, scheduler.scheduled.last().triggerAt)
        }

    @Test
    fun `blocked and missed runs keep their status and reason`() =
        runTest {
            val one = createdReminder("blocked", now + HOUR)
            val two = createdReminder("missed", now + 2 * HOUR)

            repository.recordRun(one.id, ScheduledRunStatus.BLOCKED, "financial_action", now + HOUR)
            repository.recordRun(two.id, ScheduledRunStatus.MISSED, "missed", now + 2 * HOUR)

            val stored = dao.rows.value.associateBy { it.id }
            assertEquals(TaskStatus.BLOCKED.name, stored.getValue(one.id).status)
            assertEquals("financial_action", stored.getValue(one.id).lastRunReason)
            assertEquals(TaskStatus.MISSED.name, stored.getValue(two.id).status)
            assertEquals(2, dao.runs.value.size)
        }

    @Test
    fun `snooze moves the task and schedules a new alarm`() =
        runTest {
            val task = createdReminder("Drink water", now + HOUR)

            repository.snooze(task.id, now + SNOOZE)

            assertEquals(
                now + SNOOZE,
                dao.rows.value
                    .single()
                    .triggerAt,
            )
            assertEquals(
                TaskStatus.ACTIVE.name,
                dao.rows.value
                    .single()
                    .status,
            )
            assertEquals(now + SNOOZE, scheduler.scheduled.last().triggerAt)
        }

    @Test
    fun `editing updates title and recurrence and schedules the new form`() =
        runTest {
            val task = createdReminder("Drink water", now + HOUR)

            val result = repository.update(task.id, "Drink more water", task.triggerAt, TaskRecurrence.WEEKDAYS)

            val updated = (result as ScheduledTaskResult.Saved).task
            assertEquals("Drink more water", updated.title)
            assertEquals(TaskRecurrence.WEEKDAYS, updated.recurrence)
            assertEquals(updated, scheduler.scheduled.last())
            assertEquals(
                ScheduledTaskResult.Rejected(ScheduledTaskError.EMPTY_TITLE),
                repository.update(task.id, "   ", task.triggerAt, TaskRecurrence.ONCE),
            )
        }

    @Test
    fun `delete cancels the alarm and removes the task and its runs`() =
        runTest {
            val task = createdReminder("Drink water", now + HOUR)
            repository.recordRun(task.id, ScheduledRunStatus.SUCCEEDED, null, now + HOUR)

            repository.delete(task.id)

            assertTrue(dao.rows.value.isEmpty())
            assertTrue(dao.runs.value.isEmpty())
            assertNull(repository.find(task.id))
            assertEquals(task.id, scheduler.cancelled.last())
        }

    @Test
    fun `run history is trimmed to the requested limit`() =
        runTest {
            val created = repository.createReminder("Drink water", now + HOUR, TaskRecurrence.DAILY)
            val task = (created as ScheduledTaskResult.Saved).task

            repeat(5) { index ->
                repository.recordRun(task.id, ScheduledRunStatus.SUCCEEDED, null, now + index, historyLimit = 3)
            }

            assertEquals(3, dao.runs.value.size)
            assertEquals((now + 4), dao.runs.value.maxOf { it.ranAt })
        }

    private suspend fun createdReminder(
        title: String,
        triggerAt: Long,
        recurrence: TaskRecurrence = TaskRecurrence.ONCE,
    ): ScheduledTask = (repository.createReminder(title, triggerAt, recurrence) as ScheduledTaskResult.Saved).task

    private companion object {
        val HOUR = TimeUnit.HOURS.toMillis(1)
        val DAY = TimeUnit.DAYS.toMillis(1)
        val SNOOZE = TimeUnit.MINUTES.toMillis(10)
    }
}

/** In-memory DAO with the same ordering and cascade behavior as the Room queries. */
internal class FakeScheduledTaskDao : ScheduledTaskDao {
    val rows = MutableStateFlow<List<ScheduledTaskEntity>>(emptyList())
    val runs = MutableStateFlow<List<ScheduledTaskRunEntity>>(emptyList())
    private var nextTaskId = 1L
    private var nextRunId = 1L

    override fun observeAll(): Flow<List<ScheduledTaskEntity>> =
        rows.map { list -> list.sortedWith(compareBy({ it.triggerAt }, { it.id })) }

    override suspend fun find(id: Long): ScheduledTaskEntity? = rows.value.firstOrNull { it.id == id }

    override suspend fun all(): List<ScheduledTaskEntity> = observeAll().first()

    override suspend fun active(): List<ScheduledTaskEntity> = all().filter { it.status == TaskStatus.ACTIVE.name }

    override suspend fun insert(task: ScheduledTaskEntity): Long {
        val id = nextTaskId++
        rows.update { current -> current + task.copy(id = id) }
        return id
    }

    override suspend fun update(task: ScheduledTaskEntity) {
        rows.update { current -> current.map { row -> if (row.id == task.id) task else row } }
    }

    override suspend fun setStatus(
        id: Long,
        status: String,
    ) {
        rows.update { current -> current.map { row -> if (row.id == id) row.copy(status = status) else row } }
    }

    override suspend fun delete(id: Long) {
        rows.update { current -> current.filterNot { it.id == id } }
        runs.update { current -> current.filterNot { it.taskId == id } }
    }

    override suspend fun insertRun(run: ScheduledTaskRunEntity) {
        runs.update { current -> current + run.copy(id = nextRunId++) }
    }

    override fun observeRuns(limit: Int): Flow<List<ScheduledTaskRunRow>> =
        runs.map { list ->
            list
                .sortedWith(compareByDescending<ScheduledTaskRunEntity> { it.ranAt }.thenByDescending { it.id })
                .take(limit)
                .map { run ->
                    val task = rows.value.firstOrNull { it.id == run.taskId }
                    ScheduledTaskRunRow(
                        id = run.id,
                        taskId = run.taskId,
                        taskTitle = task?.title.orEmpty(),
                        kind = task?.kind.orEmpty(),
                        status = run.status,
                        reason = run.reason,
                        scheduledFor = run.scheduledFor,
                        ranAt = run.ranAt,
                    )
                }
        }

    override suspend fun trimRuns(limit: Int) {
        runs.update { current ->
            current
                .sortedWith(compareByDescending<ScheduledTaskRunEntity> { it.ranAt }.thenByDescending { it.id })
                .take(limit)
        }
    }

    override suspend fun deleteRunsFor(taskId: Long) {
        runs.update { current -> current.filterNot { it.taskId == taskId } }
    }

    override suspend fun allRuns(): List<ScheduledTaskRunRow> = observeRuns(Int.MAX_VALUE).first()
}

private class RecordingTaskScheduler : TaskScheduler {
    val scheduled = mutableListOf<ScheduledTask>()
    val cancelled = mutableListOf<Long>()
    var reconciled = 0

    override suspend fun schedule(task: ScheduledTask) {
        scheduled += task
    }

    override suspend fun cancel(taskId: Long) {
        cancelled += taskId
    }

    override suspend fun reconcile() {
        reconciled++
    }
}
