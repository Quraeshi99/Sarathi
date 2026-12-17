package com.quraeshi.sarathi.service.scheduler

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.KeyguardManager
import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.quraeshi.sarathi.core.agent.AgentConfig
import com.quraeshi.sarathi.core.agent.AgentEvent
import com.quraeshi.sarathi.core.agent.ConfirmationGate
import com.quraeshi.sarathi.core.model.schedule.ScheduledAutomationGate
import com.quraeshi.sarathi.core.model.schedule.ScheduledRunStatus
import com.quraeshi.sarathi.core.model.schedule.ScheduledTask
import com.quraeshi.sarathi.core.model.schedule.TaskKind
import com.quraeshi.sarathi.core.model.schedule.TaskStatus
import com.quraeshi.sarathi.core.model.schedule.UnattendedBlockReason
import com.quraeshi.sarathi.core.model.schedule.UnattendedDecision
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/**
 * Executes one scheduled task when its alarm fires.
 *
 * Reminders are posted as local notifications. Automations pass the unattended safety gate first
 * and run with [ConfirmationGate.DenyAll], so any risky action still needs the user. Every attempt
 * is recorded with its outcome and short reason.
 */
class TaskWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    @Suppress("ReturnCount")
    override suspend fun doWork(): Result {
        val taskId = inputData.getLong(KEY_TASK_ID, 0L)
        if (taskId <= 0L) {
            return Result.success()
        }
        val entryPoint =
            EntryPointAccessors.fromApplication(applicationContext, ScheduledTaskEntryPoint::class.java)
        val repository = entryPoint.scheduledTaskRepository()
        val task = repository.find(taskId) ?: return Result.success()
        if (task.status != TaskStatus.ACTIVE) {
            return Result.success()
        }
        val now = entryPoint.conversationClock().now()
        val notifier = ReminderNotifier(applicationContext)
        when (task.kind) {
            TaskKind.REMINDER -> handleReminder(task, now, repository, notifier)
            TaskKind.AUTOMATION -> handleAutomation(task, now, entryPoint, notifier)
        }
        return Result.success()
    }

    private suspend fun handleReminder(
        task: ScheduledTask,
        now: Long,
        repository: com.quraeshi.sarathi.core.data.repository.ScheduledTaskRepository,
        notifier: ReminderNotifier,
    ) {
        val allowed = Notifications.allowed(applicationContext)
        when {
            now - task.triggerAt > MISSED_GRACE_MILLIS -> {
                repository.recordRun(task.id, ScheduledRunStatus.MISSED, REASON_MISSED, now)
                if (allowed) {
                    notifier.notifyMissed(task)
                }
            }

            !allowed -> {
                repository.recordRun(task.id, ScheduledRunStatus.BLOCKED, REASON_NOTIFICATIONS_OFF, now)
            }

            else -> {
                notifier.notifyReminder(task)
                repository.recordRun(task.id, ScheduledRunStatus.SUCCEEDED, null, now)
            }
        }
    }

    @Suppress("ReturnCount", "LongMethod")
    private suspend fun handleAutomation(
        task: ScheduledTask,
        now: Long,
        entryPoint: ScheduledTaskEntryPoint,
        notifier: ReminderNotifier,
    ) {
        val repository = entryPoint.scheduledTaskRepository()
        val notificationsAllowed = Notifications.allowed(applicationContext)
        val decision =
            ScheduledAutomationGate.evaluate(
                prompt = task.prompt.ifBlank { task.title },
                deviceLocked = isDeviceLocked(),
                notificationsAllowed = notificationsAllowed,
                accessibilityEnabled = isAccessibilityEnabled(),
            )
        if (decision is UnattendedDecision.Blocked) {
            val reason = ScheduledAutomationGate.reasonKey(decision.reason)
            repository.recordRun(task.id, ScheduledRunStatus.BLOCKED, reason, now)
            if (notificationsAllowed) {
                notifier.notifyBlocked(task, describe(decision.reason))
            }
            return
        }
        val limits =
            entryPoint
                .settingsRepository()
                .settings
                .first()
                .safetyLimits
        var status = ScheduledRunStatus.FAILED
        var summary = ""
        entryPoint
            .agentRunner()
            .run(
                intent = task.prompt.ifBlank { task.title },
                config = AgentConfig.from(limits),
                confirmations = ConfirmationGate.DenyAll,
            ).collect { event ->
                when (event) {
                    is AgentEvent.Finished -> {
                        status = ScheduledRunStatus.SUCCEEDED
                        summary = event.summary
                    }

                    is AgentEvent.Blocked -> {
                        status = ScheduledRunStatus.BLOCKED
                        summary = event.reason
                    }

                    is AgentEvent.Failed -> {
                        status = ScheduledRunStatus.FAILED
                        summary = event.reason
                    }

                    is AgentEvent.Question -> {
                        status = ScheduledRunStatus.FAILED
                        summary = event.question
                    }

                    AgentEvent.Cancelled -> {
                        status = ScheduledRunStatus.FAILED
                        summary = CANCELLED_REASON
                    }

                    else -> Unit
                }
            }
        repository.recordRun(task.id, status, summary.take(MAX_REASON_LENGTH), now)
        if (notificationsAllowed) {
            notifier.notifyAutomationResult(task, status == ScheduledRunStatus.SUCCEEDED, summary)
        }
    }

    private fun isDeviceLocked(): Boolean {
        val keyguard = applicationContext.getSystemService(KeyguardManager::class.java)
        return keyguard?.isDeviceLocked == true
    }

    private fun isAccessibilityEnabled(): Boolean {
        val manager = applicationContext.getSystemService(AccessibilityManager::class.java) ?: return false
        return manager
            .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { info -> info.resolveInfo.serviceInfo.packageName == applicationContext.packageName }
    }

    private fun describe(reason: UnattendedBlockReason): String =
        applicationContext.getString(
            when (reason) {
                UnattendedBlockReason.DEVICE_LOCKED -> R.string.scheduler_reason_device_locked
                UnattendedBlockReason.NOTIFICATIONS_OFF -> R.string.scheduler_reason_notifications_off
                UnattendedBlockReason.ACCESSIBILITY_OFF -> R.string.scheduler_reason_accessibility_off
                UnattendedBlockReason.FINANCIAL_ACTION -> R.string.scheduler_reason_financial
                UnattendedBlockReason.DESTRUCTIVE_ACTION -> R.string.scheduler_reason_destructive
                UnattendedBlockReason.ACCOUNT_CHANGE -> R.string.scheduler_reason_account_change
            },
        )

    companion object {
        const val KEY_TASK_ID = "task_id"
        val MISSED_GRACE_MILLIS = TimeUnit.MINUTES.toMillis(15)
        private const val REASON_MISSED = "missed"
        private const val REASON_NOTIFICATIONS_OFF = "notifications_off"
        private const val CANCELLED_REASON = "Cancelled."
        private const val MAX_REASON_LENGTH = 200
    }
}
