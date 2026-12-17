package com.quraeshi.sarathi.core.data.repository

import com.quraeshi.sarathi.core.data.db.ScheduledTaskDao
import com.quraeshi.sarathi.core.data.db.ScheduledTaskEntity
import com.quraeshi.sarathi.core.data.db.ScheduledTaskRunEntity
import com.quraeshi.sarathi.core.data.db.ScheduledTaskRunRow
import com.quraeshi.sarathi.core.data.di.IoDispatcher
import com.quraeshi.sarathi.core.model.schedule.RecurrenceCalculator
import com.quraeshi.sarathi.core.model.schedule.ScheduledRunStatus
import com.quraeshi.sarathi.core.model.schedule.ScheduledTask
import com.quraeshi.sarathi.core.model.schedule.TaskKind
import com.quraeshi.sarathi.core.model.schedule.TaskRecurrence
import com.quraeshi.sarathi.core.model.schedule.TaskScheduler
import com.quraeshi.sarathi.core.model.schedule.TaskStatus
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/** Room-backed schedule store; every write also reconciles the WorkManager alarm. */
@Singleton
class RoomScheduledTaskRepository
    @Inject
    constructor(
        private val dao: ScheduledTaskDao,
        private val scheduler: TaskScheduler,
        private val clock: ConversationClock,
        @IoDispatcher private val io: CoroutineDispatcher,
        private val zone: ZoneId = ZoneId.systemDefault(),
    ) : ScheduledTaskRepository {
        override fun observeTasks(): Flow<List<ScheduledTask>> =
            dao.observeAll().map { rows -> rows.map(ScheduledTaskEntity::toModel) }.flowOn(io)

        override fun observeRuns(limit: Int): Flow<List<ScheduledTaskRun>> =
            dao
                .observeRuns(limit.coerceIn(1, MAX_HISTORY_LIMIT))
                .map { rows -> rows.map(ScheduledTaskRunRow::toRun) }
                .flowOn(io)

        override suspend fun find(id: Long): ScheduledTask? = withContext(io) { dao.find(id)?.toModel() }

        override suspend fun createReminder(
            title: String,
            triggerAt: Long,
            recurrence: TaskRecurrence,
            sourceSessionId: Long?,
        ): ScheduledTaskResult = create(TaskKind.REMINDER, title, "", triggerAt, recurrence, sourceSessionId)

        override suspend fun createAutomation(
            title: String,
            prompt: String,
            triggerAt: Long,
            recurrence: TaskRecurrence,
            sourceSessionId: Long?,
        ): ScheduledTaskResult = create(TaskKind.AUTOMATION, title, prompt, triggerAt, recurrence, sourceSessionId)

        @Suppress("ReturnCount")
        override suspend fun update(
            id: Long,
            title: String,
            triggerAt: Long,
            recurrence: TaskRecurrence,
        ): ScheduledTaskResult {
            val cleaned = cleanTitle(title)
            if (cleaned.isEmpty()) {
                return ScheduledTaskResult.Rejected(ScheduledTaskError.EMPTY_TITLE)
            }
            if (triggerAt <= 0L) {
                return ScheduledTaskResult.Rejected(ScheduledTaskError.INVALID_TIME)
            }
            return withContext(io) {
                val existing =
                    dao.find(id) ?: return@withContext ScheduledTaskResult.Rejected(ScheduledTaskError.INVALID_TIME)
                val updated =
                    existing.copy(
                        title = cleaned,
                        triggerAt = triggerAt,
                        recurrence = recurrence.name,
                        status = TaskStatus.ACTIVE.name,
                    )
                dao.update(updated)
                scheduler.schedule(updated.toModel())
                ScheduledTaskResult.Saved(updated.toModel())
            }
        }

        override suspend fun pause(id: Long) {
            withContext(io) {
                val existing = dao.find(id) ?: return@withContext
                dao.setStatus(id, TaskStatus.PAUSED.name)
                scheduler.cancel(id)
            }
        }

        override suspend fun resume(id: Long) {
            withContext(io) {
                val existing = dao.find(id) ?: return@withContext
                if (existing.status != TaskStatus.PAUSED.name) {
                    return@withContext
                }
                val now = clock.now()
                val next =
                    if (existing.triggerAt > now) {
                        existing.triggerAt
                    } else {
                        nextAfter(existing.triggerAt, TaskRecurrence.valueOf(existing.recurrence), now, zone)
                            ?: existing.triggerAt
                    }
                val resumed =
                    existing.copy(
                        status = TaskStatus.ACTIVE.name,
                        triggerAt = next,
                    )
                dao.update(resumed)
                scheduler.schedule(resumed.toModel())
            }
        }

        override suspend fun snooze(
            id: Long,
            until: Long,
        ) {
            withContext(io) {
                val existing = dao.find(id) ?: return@withContext
                val snoozed =
                    existing.copy(
                        triggerAt = until,
                        status = TaskStatus.ACTIVE.name,
                    )
                dao.update(snoozed)
                scheduler.schedule(snoozed.toModel())
            }
        }

        override suspend fun delete(id: Long) {
            withContext(io) {
                scheduler.cancel(id)
                dao.deleteRunsFor(id)
                dao.delete(id)
            }
        }

        @Suppress("ReturnCount")
        override suspend fun recordRun(
            taskId: Long,
            status: ScheduledRunStatus,
            reason: String?,
            ranAt: Long,
            historyLimit: Int,
        ): ScheduledTask? =
            withContext(io) {
                val existing = dao.find(taskId) ?: return@withContext null
                val recurrence = TaskRecurrence.valueOf(existing.recurrence)
                val next =
                    if (recurrence == TaskRecurrence.ONCE) {
                        null
                    } else {
                        nextAfter(existing.triggerAt, recurrence, ranAt, zone)
                    }
                val taskStatus =
                    when {
                        recurrence != TaskRecurrence.ONCE && next != null -> TaskStatus.ACTIVE
                        status == ScheduledRunStatus.BLOCKED -> TaskStatus.BLOCKED
                        status == ScheduledRunStatus.MISSED -> TaskStatus.MISSED
                        status == ScheduledRunStatus.FAILED -> TaskStatus.FAILED
                        else -> TaskStatus.COMPLETED
                    }
                val updated =
                    existing.copy(
                        triggerAt = next ?: existing.triggerAt,
                        status = taskStatus.name,
                        lastRunAt = ranAt,
                        lastRunStatus = status.name,
                        lastRunReason = reason,
                    )
                dao.update(updated)
                dao.insertRun(
                    ScheduledTaskRunEntity(
                        taskId = taskId,
                        status = status.name,
                        reason = reason,
                        scheduledFor = existing.triggerAt,
                        ranAt = ranAt,
                    ),
                )
                dao.trimRuns(historyLimit.coerceIn(1, MAX_HISTORY_LIMIT))
                if (taskStatus == TaskStatus.ACTIVE) {
                    scheduler.schedule(updated.toModel())
                } else {
                    scheduler.cancel(taskId)
                }
                updated.toModel()
            }

        @Suppress("ReturnCount")
        private suspend fun create(
            kind: TaskKind,
            title: String,
            prompt: String,
            triggerAt: Long,
            recurrence: TaskRecurrence,
            sourceSessionId: Long?,
        ): ScheduledTaskResult {
            val cleaned = cleanTitle(title)
            if (cleaned.isEmpty()) {
                return ScheduledTaskResult.Rejected(ScheduledTaskError.EMPTY_TITLE)
            }
            if (triggerAt <= 0L) {
                return ScheduledTaskResult.Rejected(ScheduledTaskError.INVALID_TIME)
            }
            return withContext(io) {
                val now = clock.now()
                val existing =
                    dao.all()
                if (existing.any { task ->
                        task.status == TaskStatus.ACTIVE.name &&
                            task.triggerAt == triggerAt &&
                            task.title.equals(cleaned, ignoreCase = true)
                    }
                ) {
                    return@withContext ScheduledTaskResult.Rejected(ScheduledTaskError.ALREADY_EXISTS)
                }
                val entity =
                    ScheduledTaskEntity(
                        kind = kind.name,
                        title = cleaned,
                        prompt = prompt.trim().take(ScheduledTask.MAX_PROMPT_LENGTH),
                        triggerAt = triggerAt,
                        recurrence = recurrence.name,
                        status = TaskStatus.ACTIVE.name,
                        createdAt = now,
                        sourceSessionId = sourceSessionId,
                    )
                val id = dao.insert(entity)
                val saved = entity.copy(id = id).toModel()
                scheduler.schedule(saved)
                ScheduledTaskResult.Saved(saved)
            }
        }

        private fun cleanTitle(title: String): String =
            title
                .trim()
                .replace(WHITESPACE, " ")
                .take(ScheduledTask.MAX_TITLE_LENGTH)
                .trim()

        private fun nextAfter(
            triggerAt: Long,
            recurrence: TaskRecurrence,
            now: Long,
            zone: ZoneId,
        ): Long? {
            var candidate = Instant.ofEpochMilli(triggerAt).atZone(zone)
            var guard = 0
            while (candidate.toInstant().toEpochMilli() <= now && guard < MAX_CATCH_UP_STEPS) {
                candidate = RecurrenceCalculator.nextOccurrence(recurrence, candidate) ?: return null
                guard++
            }
            return if (candidate.toInstant().toEpochMilli() > triggerAt) {
                candidate.toInstant().toEpochMilli()
            } else {
                null
            }
        }

        private companion object {
            const val MAX_HISTORY_LIMIT = 1_000
            const val MAX_CATCH_UP_STEPS = 100_000
            val WHITESPACE = Regex("""\s+""")
        }
    }

/** Maps a stored task row to its domain model. */
fun ScheduledTaskEntity.toModel(): ScheduledTask =
    ScheduledTask(
        id = id,
        kind = TaskKind.valueOf(kind),
        title = title,
        prompt = prompt,
        triggerAt = triggerAt,
        recurrence = TaskRecurrence.valueOf(recurrence),
        status = TaskStatus.valueOf(status),
        createdAt = createdAt,
        lastRunAt = lastRunAt,
        lastRunStatus = lastRunStatus?.let(ScheduledRunStatus::valueOf),
        lastRunReason = lastRunReason,
        sourceSessionId = sourceSessionId,
    )

private fun ScheduledTaskRunRow.toRun(): ScheduledTaskRun =
    ScheduledTaskRun(
        id = id,
        taskId = taskId,
        taskTitle = taskTitle,
        kind = TaskKind.valueOf(kind),
        status = ScheduledRunStatus.valueOf(status),
        reason = reason,
        scheduledFor = scheduledFor,
        ranAt = ranAt,
    )
