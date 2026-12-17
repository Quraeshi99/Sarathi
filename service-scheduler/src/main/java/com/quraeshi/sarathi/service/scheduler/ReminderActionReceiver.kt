package com.quraeshi.sarathi.service.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

/** Handles the Snooze, Retry, and Done buttons on scheduled notifications. */
class ReminderActionReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val action = intent.action ?: return
        if (!action.startsWith(ACTION_PREFIX)) {
            return
        }
        val taskId = intent.getLongExtra(EXTRA_TASK_ID, 0L)
        if (taskId <= 0L) {
            return
        }
        val entryPoint =
            EntryPointAccessors.fromApplication(
                context.applicationContext,
                ScheduledTaskEntryPoint::class.java,
            )
        ReminderNotifier(context).cancel(taskId)
        val kind = action.removePrefix(ACTION_PREFIX)
        if (kind == ReminderNotifier.Action.DONE.name || kind == ReminderNotifier.Action.OPEN.name) {
            return
        }
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val repository = entryPoint.scheduledTaskRepository()
                val until = entryPoint.conversationClock().now() + TimeUnit.MINUTES.toMillis(SNOOZE_MINUTES)
                if (kind == ReminderNotifier.Action.SNOOZE.name || kind == ReminderNotifier.Action.RETRY.name) {
                    repository.snooze(taskId, until)
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_PREFIX = "com.quraeshi.sarathi.scheduler.action."
        const val EXTRA_TASK_ID = "task_id"
        const val SNOOZE_MINUTES = 10L
    }
}
