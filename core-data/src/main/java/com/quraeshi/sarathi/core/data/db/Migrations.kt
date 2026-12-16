package com.quraeshi.sarathi.core.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Schema change 1 to 2: add the memory store.
 *
 * The statements live in a constant so a JVM test can run the exact same SQL against a real SQLite
 * database and compare the result with the exported schema, without a device or an emulator.
 */
internal val MIGRATION_1_2_STATEMENTS: List<String> =
    listOf(
        """
        CREATE TABLE IF NOT EXISTS `memory_items` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `category` TEXT NOT NULL,
            `content` TEXT NOT NULL,
            `pinned` INTEGER NOT NULL,
            `sourceSessionId` INTEGER,
            `createdAt` INTEGER NOT NULL,
            `expiresAt` INTEGER,
            FOREIGN KEY(`sourceSessionId`) REFERENCES `sessions`(`id`)
                ON UPDATE NO ACTION ON DELETE SET NULL
        )
        """.trimIndent(),
        """
        CREATE INDEX IF NOT EXISTS `index_memory_items_category_createdAt`
            ON `memory_items` (`category`, `createdAt`)
        """.trimIndent(),
        """
        CREATE INDEX IF NOT EXISTS `index_memory_items_sourceSessionId`
            ON `memory_items` (`sourceSessionId`)
        """.trimIndent(),
    )

/** Adds the memory table to a database created by version 1. */
val MIGRATION_1_2: Migration =
    object : Migration(1, 2) {
        override fun migrate(database: SupportSQLiteDatabase) {
            MIGRATION_1_2_STATEMENTS.forEach(database::execSQL)
        }
    }

/**
 * Schema change 2 to 3: add the assistant's own rules.
 *
 * The statements live in a constant so a JVM test can run the same SQL against a real SQLite
 * database and compare the result with the exported schema, without a device or an emulator.
 */
internal val MIGRATION_2_3_STATEMENTS: List<String> =
    listOf(
        """
        CREATE TABLE IF NOT EXISTS `soul_notes` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `content` TEXT NOT NULL,
            `createdAt` INTEGER NOT NULL
        )
        """.trimIndent(),
        """
        CREATE INDEX IF NOT EXISTS `index_soul_notes_createdAt`
            ON `soul_notes` (`createdAt`)
        """.trimIndent(),
    )

/** Adds the soul notes table to a database created by version 2. */
val MIGRATION_2_3: Migration =
    object : Migration(2, 3) {
        override fun migrate(database: SupportSQLiteDatabase) {
            MIGRATION_2_3_STATEMENTS.forEach(database::execSQL)
        }
    }
