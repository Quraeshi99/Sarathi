package com.quraeshi.sarathi.core.data.repository

import com.quraeshi.sarathi.core.data.db.MemoryCategory
import com.quraeshi.sarathi.core.data.db.MemoryItemEntity
import com.quraeshi.sarathi.core.data.db.ScheduledTaskEntity
import com.quraeshi.sarathi.core.data.db.ScheduledTaskRunEntity
import com.quraeshi.sarathi.core.model.settings.StorageLimits
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalCoroutinesApi::class)
class RoomLocalStorageManagerTest {
    private val memoryDao = FakeMemoryDao()
    private val scheduledDao = FakeScheduledTaskDao()
    private val maintenance = FakeMaintenance()
    private val now = 1_760_000_000_000L
    private val manager =
        RoomLocalStorageManager(
            memoryDao = memoryDao,
            scheduledTaskDao = scheduledDao,
            maintenance = maintenance,
            clock = { now },
            io = UnconfinedTestDispatcher(),
        )

    @Test
    fun `usage reports database size memory count and run count`() =
        runTest {
            maintenance.size = MEGABYTE * 3
            memoryDao.insert(memory(createdAt = now))
            task()
            scheduledDao.insertRun(run(taskId = 1))

            val usage = manager.usage(StorageLimits())

            assertEquals(MEGABYTE * 3, usage.databaseBytes)
            assertEquals(1, usage.memoryCount)
            assertEquals(1, usage.scheduledRunCount)
        }

    @Test
    fun `retention removes old unpinned memories and keeps pinned and recent ones`() =
        runTest {
            val old = now - TimeUnit.DAYS.toMillis(31)
            memoryDao.insert(memory(content = "old unpinned", createdAt = old))
            memoryDao.insert(memory(content = "old pinned", createdAt = old, pinned = true))
            memoryDao.insert(memory(content = "recent", createdAt = now - TimeUnit.DAYS.toMillis(5)))

            val report =
                manager.prune(
                    StorageLimits(
                        memoryRetentionDays = 30,
                        maxDatabaseBytes = StorageLimits.MAX_MAX_DATABASE_BYTES,
                    ),
                )

            assertEquals(1, report.deletedMemories)
            assertEquals(
                setOf("old pinned", "recent"),
                memoryDao.all().map { item -> item.content }.toSet(),
            )
        }

    @Test
    fun `retention off keeps every unpinned memory`() =
        runTest {
            memoryDao.insert(memory(createdAt = now - TimeUnit.DAYS.toMillis(4000)))

            val report =
                manager.prune(
                    StorageLimits(
                        memoryRetentionDays = 0,
                        maxDatabaseBytes = StorageLimits.MAX_MAX_DATABASE_BYTES,
                    ),
                )

            assertEquals(0, report.deletedMemories)
            assertEquals(1, memoryDao.all().size)
        }

    @Test
    fun `scheduled run history is trimmed to the configured limit`() =
        runTest {
            task()
            repeat(12) { index ->
                scheduledDao.insertRun(
                    ScheduledTaskRunEntity(
                        taskId = 1,
                        status = "SUCCEEDED",
                        reason = null,
                        scheduledFor = now + index,
                        ranAt = now + index,
                    ),
                )
            }

            val report =
                manager.prune(
                    StorageLimits(
                        scheduledHistoryLimit = 5,
                        maxDatabaseBytes = StorageLimits.MAX_MAX_DATABASE_BYTES,
                    ),
                )

            assertEquals(7, report.trimmedRuns)
            assertEquals(5, scheduledDao.allRuns().size)
        }

    @Test
    fun `size ceiling deletes oldest unpinned memories first and compacts`() =
        runTest {
            maintenance.size = MEGABYTE * 10
            maintenance.bytesAfterCompact = MEGABYTE
            memoryDao.insert(memory(content = "oldest", createdAt = 1L))
            memoryDao.insert(memory(content = "newer", createdAt = 2L))
            memoryDao.insert(memory(content = "pinned", createdAt = 0L, pinned = true))

            val report =
                manager.prune(
                    StorageLimits(
                        maxDatabaseBytes = StorageLimits.MIN_MAX_DATABASE_BYTES,
                        memoryRetentionDays = 0,
                    ),
                )

            assertTrue(report.withinLimit)
            assertEquals(2, report.deletedMemories)
            assertEquals(1, maintenance.compactCalls)
            assertEquals(listOf("pinned"), memoryDao.all().map { item -> item.content })
        }

    @Test
    fun `size ceiling reports failure instead of deleting pinned memories`() =
        runTest {
            maintenance.size = MEGABYTE * 10
            maintenance.bytesAfterCompact = MEGABYTE * 10
            memoryDao.insert(memory(content = "pinned", createdAt = 0L, pinned = true))

            val report =
                manager.prune(
                    StorageLimits(
                        maxDatabaseBytes = StorageLimits.MIN_MAX_DATABASE_BYTES,
                        memoryRetentionDays = 0,
                    ),
                )

            assertFalse(report.withinLimit)
            assertEquals(1, memoryDao.all().size)
        }

    private suspend fun task(): Long =
        scheduledDao.insert(
            ScheduledTaskEntity(
                kind = "REMINDER",
                title = "Drink water",
                triggerAt = now,
                recurrence = "ONCE",
                status = "ACTIVE",
                createdAt = now,
            ),
        )

    private fun memory(
        createdAt: Long,
        content: String = "note",
        pinned: Boolean = false,
    ) = MemoryItemEntity(
        category = MemoryCategory.FACT,
        content = content,
        pinned = pinned,
        createdAt = createdAt,
    )

    private fun run(taskId: Long) =
        ScheduledTaskRunEntity(
            taskId = taskId,
            status = "SUCCEEDED",
            reason = null,
            scheduledFor = now,
            ranAt = now,
        )

    private class FakeMaintenance : DatabaseMaintenance {
        var size: Long = 0L
        var bytesAfterCompact: Long? = null
        var compactCalls = 0

        override fun sizeBytes(): Long = size

        override fun compact() {
            compactCalls++
            bytesAfterCompact?.let { size = it }
        }
    }

    private companion object {
        const val MEGABYTE = 1024L * 1024L
    }
}
