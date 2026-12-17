package com.quraeshi.sarathi.core.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * The on-device database. Everything Sarathi remembers lives here and never leaves the phone.
 */
@Database(
    entities = [
        SessionEntity::class,
        MessageEntity::class,
        StepEntity::class,
        MemoryItemEntity::class,
        SoulNoteEntity::class,
        ScheduledTaskEntity::class,
        ScheduledTaskRunEntity::class,
    ],
    version = 4,
    exportSchema = true,
)
@TypeConverters(ConversationConverters::class)
abstract class SarathiDatabase : RoomDatabase() {
    abstract fun sessionDao(): SessionDao

    abstract fun messageDao(): MessageDao

    abstract fun stepDao(): StepDao

    abstract fun memoryDao(): MemoryDao

    abstract fun soulDao(): SoulDao

    abstract fun scheduledTaskDao(): ScheduledTaskDao
}
