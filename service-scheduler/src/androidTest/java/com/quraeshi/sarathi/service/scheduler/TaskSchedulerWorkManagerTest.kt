package com.quraeshi.sarathi.service.scheduler

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.Configuration
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Compiles the WorkManager test harness; it runs on a device or emulator. */
@RunWith(AndroidJUnit4::class)
class TaskSchedulerWorkManagerTest {
    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val config =
            Configuration
                .Builder()
                .setExecutor(SynchronousExecutor())
                .build()
        WorkManagerTestInitHelper.initializeTestWorkManager(context, config)
    }

    @Test
    fun workManagerIsInitializedForSchedulerTests() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        assertNotNull(androidx.work.WorkManager.getInstance(context))
    }
}
