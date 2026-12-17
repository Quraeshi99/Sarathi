package com.quraeshi.sarathi.core.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Schema change 3 to 4: add scheduled tasks and their run history.
 *
 * Kept as SQL constants so a JVM SQLite test can apply the exact statements and compare the
 * result with the exported schema.
 */
internal val MIGRATION_3_4_STATEMENTS: List<String> =
    listOf(
        """
        CREATE TABLE IF NOT EXISTS `scheduled_tasks` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `kind` TEXT NOT NULL,
            `title` TEXT NOT NULL,
            `prompt` TEXT NOT NULL,
            `triggerAt` INTEGER NOT NULL,
            `recurrence` TEXT NOT NULL,
            `status` TEXT NOT NULL,
            `createdAt` INTEGER NOT NULL,
            `lastRunAt` INTEGER,
            `lastRunStatus` TEXT,
            `lastRunReason` TEXT,
            `sourceSessionId` INTEGER,
            FOREIGN KEY(`sourceSessionId`) REFERENCES `sessions`(`id`)
                ON UPDATE NO ACTION ON DELETE SET NULL
        )
        """.trimIndent(),
        "CREATE INDEX IF NOT EXISTS `index_scheduled_tasks_triggerAt` " +
            "ON `scheduled_tasks` (`triggerAt`)",
        "CREATE INDEX IF NOT EXISTS `index_scheduled_tasks_sourceSessionId` " +
            "ON `scheduled_tasks` (`sourceSessionId`)",
        """
        CREATE TABLE IF NOT EXISTS `scheduled_task_runs` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `taskId` INTEGER NOT NULL,
            `status` TEXT NOT NULL,
            `reason` TEXT,
            `scheduledFor` INTEGER NOT NULL,
            `ranAt` INTEGER NOT NULL,
            FOREIGN KEY(`taskId`) REFERENCES `scheduled_tasks`(`id`)
                ON UPDATE NO ACTION ON DELETE CASCADE
        )
        """.trimIndent(),
        "CREATE INDEX IF NOT EXISTS `index_scheduled_task_runs_taskId_ranAt` " +
            "ON `scheduled_task_runs` (`taskId`, `ranAt`)",
    )

/** Adds the scheduling tables to a database created by version 3. */
val MIGRATION_3_4: Migration =
    object : Migration(3, 4) {
        override fun migrate(database: SupportSQLiteDatabase) {
            MIGRATION_3_4_STATEMENTS.forEach(database::execSQL)
        }
    }
