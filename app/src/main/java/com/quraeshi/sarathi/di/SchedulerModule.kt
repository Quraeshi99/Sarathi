package com.quraeshi.sarathi.di

import android.content.Context
import com.quraeshi.sarathi.core.data.db.ScheduledTaskDao
import com.quraeshi.sarathi.core.data.repository.ConversationClock
import com.quraeshi.sarathi.core.model.schedule.TaskScheduler
import com.quraeshi.sarathi.service.scheduler.WorkManagerTaskScheduler
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Binds the WorkManager-backed scheduler so core data can enqueue alarms. */
@Module
@InstallIn(SingletonComponent::class)
object SchedulerModule {
    @Provides
    @Singleton
    fun provideTaskScheduler(
        @ApplicationContext context: Context,
        dao: ScheduledTaskDao,
        clock: ConversationClock,
    ): TaskScheduler = WorkManagerTaskScheduler(context, dao, clock)
}
