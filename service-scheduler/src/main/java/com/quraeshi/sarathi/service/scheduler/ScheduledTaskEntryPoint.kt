package com.quraeshi.sarathi.service.scheduler

import com.quraeshi.sarathi.core.agent.AgentRunner
import com.quraeshi.sarathi.core.data.repository.ConversationClock
import com.quraeshi.sarathi.core.data.repository.ScheduledTaskRepository
import com.quraeshi.sarathi.core.data.repository.SettingsRepository
import com.quraeshi.sarathi.core.model.schedule.TaskScheduler
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Narrow Hilt entry point so workers and receivers can reach singletons without Hilt workers. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface ScheduledTaskEntryPoint {
    fun scheduledTaskRepository(): ScheduledTaskRepository

    fun taskScheduler(): TaskScheduler

    fun agentRunner(): AgentRunner

    fun settingsRepository(): SettingsRepository

    fun conversationClock(): ConversationClock
}
