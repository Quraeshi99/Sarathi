package com.quraeshi.sarathi.di

import com.quraeshi.sarathi.core.agent.ActionExecutor
import com.quraeshi.sarathi.core.agent.ActionPlanner
import com.quraeshi.sarathi.core.agent.AgentAvailability
import com.quraeshi.sarathi.core.agent.AgentCancellation
import com.quraeshi.sarathi.core.agent.AgentRunner
import com.quraeshi.sarathi.core.agent.ScreenObserver
import com.quraeshi.sarathi.core.agent.planner.RuleBasedPlanner
import com.quraeshi.sarathi.core.agent.safety.DefaultSafetyGuard
import com.quraeshi.sarathi.core.agent.safety.SafetyGuard
import com.quraeshi.sarathi.service.accessibility.AccessibilityActionExecutor
import com.quraeshi.sarathi.service.accessibility.AccessibilityBridge
import com.quraeshi.sarathi.service.accessibility.ScreenSnapshotReader
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Singleton

/** Wires the agent runtime to the accessibility service implementation. */
@Module
@InstallIn(SingletonComponent::class)
object AgentModule {
    @Provides
    @Singleton
    fun provideActionPlanner(): ActionPlanner = RuleBasedPlanner()

    @Provides
    @Singleton
    fun provideSafetyGuard(): SafetyGuard = DefaultSafetyGuard()

    @Provides
    @Singleton
    fun provideScreenObserver(): ScreenObserver = ScreenSnapshotReader()

    @Provides
    @Singleton
    fun provideActionExecutor(): ActionExecutor = AccessibilityActionExecutor()

    @Provides
    @Singleton
    fun provideAgentCancellation(): AgentCancellation = AgentCancellation()

    @Provides
    @Singleton
    fun provideAgentAvailability(): AgentAvailability =
        object : AgentAvailability {
            override val connected: StateFlow<Boolean> = AccessibilityBridge.connected
        }

    @Provides
    @Singleton
    fun provideAgentRunner(
        planner: ActionPlanner,
        safetyGuard: SafetyGuard,
        executor: ActionExecutor,
        observer: ScreenObserver,
        cancellation: AgentCancellation,
        availability: AgentAvailability,
    ): AgentRunner =
        AgentRunner(
            planner = planner,
            safetyGuard = safetyGuard,
            executor = executor,
            observer = observer,
            cancellation = cancellation,
            availability = availability,
        )
}
