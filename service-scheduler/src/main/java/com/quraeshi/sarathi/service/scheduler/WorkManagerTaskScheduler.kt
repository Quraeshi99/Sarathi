package com.quraeshi.sarathi.service.scheduler

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.quraeshi.sarathi.core.data.db.ScheduledTaskDao
import com.quraeshi.sarathi.core.data.repository.ConversationClock
import com.quraeshi.sarathi.core.data.repository.toModel
import com.quraeshi.sarathi.core.model.schedule.ScheduledTask
import com.quraeshi.sarathi.core.model.schedule.TaskScheduler
import java.util.concurrent.TimeUnit

/**
 * Schedules one WorkManager job per task.
 *
 * Replacing the unique work keeps exactly one alarm per task id, and a cancelled or paused task
 * leaves nothing behind. Every job re-reads the task when it fires, so stale jobs are harmless.
 */
class WorkManagerTaskScheduler(
    context: Context,
    private val dao: ScheduledTaskDao,
    private val clock: ConversationClock,
    private val workManager: () -> WorkManager = { WorkManager.getInstance(context.applicationContext) },
) : TaskScheduler {
    override suspend fun schedule(task: ScheduledTask) {
        val delay = (task.triggerAt - clock.now()).coerceAtLeast(0L)
        val request =
            OneTimeWorkRequestBuilder<TaskWorker>()
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .setInputData(workDataOf(TaskWorker.KEY_TASK_ID to task.id))
                .addTag(TAG)
                .build()
        workManager().enqueueUniqueWork(uniqueName(task.id), ExistingWorkPolicy.REPLACE, request)
    }

    override suspend fun cancel(taskId: Long) {
        workManager().cancelUniqueWork(uniqueName(taskId))
    }

    override suspend fun reconcile() {
        dao.active().forEach { entity ->
            schedule(entity.toModel())
        }
    }

    companion object {
        const val TAG = "sarathi_scheduled_task"

        fun uniqueName(taskId: Long): String = "sarathi_task_$taskId"
    }
}
