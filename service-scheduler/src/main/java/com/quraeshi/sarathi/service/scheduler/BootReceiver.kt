package com.quraeshi.sarathi.service.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Re-enqueues active tasks after reboot, an app update, a clock change, or a time-zone change.
 *
 * WorkManager does not keep its queue across some of these events, and local trigger times must be
 * recalculated after a zone change, so the whole active set is reconciled from the database.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        if (intent.action !in HANDLED_ACTIONS) {
            return
        }
        val pending = goAsync()
        val entryPoint =
            EntryPointAccessors.fromApplication(
                context.applicationContext,
                ScheduledTaskEntryPoint::class.java,
            )
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                runCatching { entryPoint.taskScheduler().reconcile() }
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        val HANDLED_ACTIONS =
            setOf(
                Intent.ACTION_BOOT_COMPLETED,
                Intent.ACTION_MY_PACKAGE_REPLACED,
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED,
            )
    }
}
