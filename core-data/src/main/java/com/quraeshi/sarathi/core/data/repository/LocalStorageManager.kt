package com.quraeshi.sarathi.core.data.repository

import com.quraeshi.sarathi.core.data.db.MemoryDao
import com.quraeshi.sarathi.core.data.db.ScheduledTaskDao
import com.quraeshi.sarathi.core.data.di.IoDispatcher
import com.quraeshi.sarathi.core.model.settings.StorageLimits
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/** Current local footprint shown on the Privacy and data screen. */
data class StorageUsage(
    val databaseBytes: Long,
    val memoryCount: Int,
    val scheduledRunCount: Int,
)

/** What one pruning pass removed and whether the size ceiling was met. */
data class PruneReport(
    val deletedMemories: Int,
    val trimmedRuns: Int,
    val databaseBytes: Long,
    val withinLimit: Boolean,
)

/** Thin wrapper around the database file and compaction, replaced by a fake in JVM tests. */
interface DatabaseMaintenance {
    /** Size of the database file plus its write-ahead log, in bytes. */
    fun sizeBytes(): Long

    /** Reclaims free pages so the file shrinks after deletions. */
    fun compact()
}

/** Reports local storage usage and enforces the user's limits. */
interface LocalStorageManager {
    suspend fun usage(limits: StorageLimits): StorageUsage

    /**
     * Applies retention and history limits, then deletes the oldest non-pinned memories until
     * the database fits under its size ceiling. Pinned memories and active tasks are never
     * removed; if the ceiling still cannot be met the report says so instead of deleting more.
     */
    suspend fun prune(limits: StorageLimits): PruneReport
}

/** Room-backed storage manager; pinned memories are always left alone. */
@Singleton
class RoomLocalStorageManager
    @Inject
    constructor(
        private val memoryDao: MemoryDao,
        private val scheduledTaskDao: ScheduledTaskDao,
        private val maintenance: DatabaseMaintenance,
        private val clock: ConversationClock,
        @IoDispatcher private val io: CoroutineDispatcher,
    ) : LocalStorageManager {
        override suspend fun usage(limits: StorageLimits): StorageUsage =
            withContext(io) {
                StorageUsage(
                    databaseBytes = maintenance.sizeBytes(),
                    memoryCount = memoryDao.count(),
                    scheduledRunCount = scheduledTaskDao.allRuns().size,
                )
            }

        @Suppress("LoopWithTooManyJumpStatements")
        override suspend fun prune(limits: StorageLimits): PruneReport =
            withContext(io) {
                val safe =
                    StorageLimits.sanitized(
                        maxDatabaseBytes = limits.maxDatabaseBytes,
                        memoryRetentionDays = limits.memoryRetentionDays,
                        scheduledHistoryLimit = limits.scheduledHistoryLimit,
                    )
                var deleted = 0
                if (safe.memoryRetentionDays > 0) {
                    val cutoff =
                        clock.now() - TimeUnit.DAYS.toMillis(safe.memoryRetentionDays.toLong())
                    deleted += memoryDao.deleteOlderThan(cutoff)
                }
                val runsBefore = scheduledTaskDao.allRuns().size
                scheduledTaskDao.trimRuns(safe.scheduledHistoryLimit)
                val runsAfter = scheduledTaskDao.allRuns().size
                var bytes = maintenance.sizeBytes()
                var passes = 0
                while (bytes > safe.maxDatabaseBytes && passes < MAX_PASSES) {
                    val batch = memoryDao.oldestUnpinned(BATCH_SIZE)
                    if (batch.isEmpty()) {
                        break
                    }
                    memoryDao.deleteByIds(batch.map { item -> item.id })
                    deleted += batch.size
                    maintenance.compact()
                    bytes = maintenance.sizeBytes()
                    passes++
                }
                PruneReport(
                    deletedMemories = deleted,
                    trimmedRuns = (runsBefore - runsAfter).coerceAtLeast(0),
                    databaseBytes = bytes,
                    withinLimit = bytes <= safe.maxDatabaseBytes,
                )
            }

        private companion object {
            const val BATCH_SIZE = 50
            const val MAX_PASSES = 200
        }
    }
