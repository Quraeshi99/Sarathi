package com.quraeshi.sarathi.service.scheduler

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.quraeshi.sarathi.core.model.schedule.ScheduledTask

/**
 * Builds and posts the local notifications for scheduled reminders and automations.
 *
 * Every notification carries only the task title and a short reason; no screen contents or
 * personal details are added here.
 */
class ReminderNotifier(
    private val context: Context,
) {
    fun ensureChannel() {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel =
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.scheduler_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.scheduler_channel_description)
            }
        manager.createNotificationChannel(channel)
    }

    fun notifyReminder(task: ScheduledTask) {
        post(
            task = task,
            title = context.getString(R.string.scheduler_notification_reminder),
            body = task.title,
            actions = listOf(Action.SNOOZE, Action.DONE),
        )
    }

    fun notifyMissed(task: ScheduledTask) {
        post(
            task = task,
            title = context.getString(R.string.scheduler_notification_missed),
            body = context.getString(R.string.scheduler_missed_body, task.title),
            actions = listOf(Action.RETRY, Action.OPEN),
        )
    }

    fun notifyBlocked(
        task: ScheduledTask,
        reason: String,
    ) {
        post(
            task = task,
            title = context.getString(R.string.scheduler_notification_blocked),
            body = context.getString(R.string.scheduler_blocked_body, task.title, reason),
            actions = listOf(Action.OPEN),
        )
    }

    fun notifyAutomationResult(
        task: ScheduledTask,
        succeeded: Boolean,
        summary: String,
    ) {
        post(
            task = task,
            title =
                context.getString(
                    if (succeeded) {
                        R.string.scheduler_notification_done
                    } else {
                        R.string.scheduler_notification_failed
                    },
                ),
            body = summary.ifBlank { task.title },
            actions = listOf(Action.OPEN),
        )
    }

    fun cancel(taskId: Long) {
        NotificationManagerCompat.from(context).cancel(taskId.toInt())
    }

    private fun post(
        task: ScheduledTask,
        title: String,
        body: String,
        actions: List<Action>,
    ) {
        ensureChannel()
        if (!Notifications.allowed(context)) {
            return
        }
        val openIntent =
            context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
        val contentIntent =
            PendingIntent.getActivity(
                context,
                task.id.toInt(),
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        val builder =
            NotificationCompat
                .Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setContentIntent(contentIntent)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
        actions.forEach { action -> builder.addAction(action.notificationAction(context, task.id)) }
        NotificationManagerCompat.from(context).notify(task.id.toInt(), builder.build())
    }

    /** Notification button kinds; each maps to a broadcast handled by [ReminderActionReceiver]. */
    enum class Action {
        OPEN,
        SNOOZE,
        DONE,
        RETRY,
        ;

        fun notificationAction(
            context: Context,
            taskId: Long,
        ): NotificationCompat.Action {
            val icon =
                when (this) {
                    OPEN -> R.string.scheduler_action_open
                    SNOOZE -> R.string.scheduler_action_snooze
                    DONE -> R.string.scheduler_action_done
                    RETRY -> R.string.scheduler_action_retry
                }
            val requestCode = taskId.toInt() * ACTION_CODE_MULTIPLIER + ordinal
            val intent =
                Intent(context, ReminderActionReceiver::class.java).apply {
                    action = ReminderActionReceiver.ACTION_PREFIX + name
                    putExtra(ReminderActionReceiver.EXTRA_TASK_ID, taskId)
                }
            val pendingIntent =
                PendingIntent.getBroadcast(
                    context,
                    requestCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            return NotificationCompat.Action(android.R.drawable.ic_dialog_info, context.getString(icon), pendingIntent)
        }
    }

    companion object {
        const val CHANNEL_ID = "sarathi_scheduled"
        private const val ACTION_CODE_MULTIPLIER = 10
    }
}
