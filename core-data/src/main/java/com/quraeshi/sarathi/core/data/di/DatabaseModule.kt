package com.quraeshi.sarathi.core.data.di

import android.content.Context
import androidx.room.Room
import com.quraeshi.sarathi.core.data.db.MIGRATION_1_2
import com.quraeshi.sarathi.core.data.db.MIGRATION_2_3
import com.quraeshi.sarathi.core.data.db.MIGRATION_3_4
import com.quraeshi.sarathi.core.data.db.MemoryDao
import com.quraeshi.sarathi.core.data.db.MessageDao
import com.quraeshi.sarathi.core.data.db.SarathiDatabase
import com.quraeshi.sarathi.core.data.db.ScheduledTaskDao
import com.quraeshi.sarathi.core.data.db.SessionDao
import com.quraeshi.sarathi.core.data.db.SoulDao
import com.quraeshi.sarathi.core.data.db.StepDao
import com.quraeshi.sarathi.core.data.repository.ConversationRepository
import com.quraeshi.sarathi.core.data.repository.DatabaseMaintenance
import com.quraeshi.sarathi.core.data.repository.LocalDataExporter
import com.quraeshi.sarathi.core.data.repository.LocalSessionSummarizer
import com.quraeshi.sarathi.core.data.repository.LocalStorageManager
import com.quraeshi.sarathi.core.data.repository.MemoryRepository
import com.quraeshi.sarathi.core.data.repository.RoomConversationRepository
import com.quraeshi.sarathi.core.data.repository.RoomLocalDataExporter
import com.quraeshi.sarathi.core.data.repository.RoomLocalStorageManager
import com.quraeshi.sarathi.core.data.repository.RoomMemoryRepository
import com.quraeshi.sarathi.core.data.repository.RoomScheduledTaskRepository
import com.quraeshi.sarathi.core.data.repository.RoomSoulRepository
import com.quraeshi.sarathi.core.data.repository.ScheduledTaskRepository
import com.quraeshi.sarathi.core.data.repository.SessionSummarizer
import com.quraeshi.sarathi.core.data.repository.SoulRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton

/** Provides the on-device database and its data access objects. */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    const val DATABASE_NAME = "sarathi.db"

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
    ): SarathiDatabase =
        Room
            .databaseBuilder(context, SarathiDatabase::class.java, DATABASE_NAME)
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
            .build()

    @Provides
    fun provideSessionDao(database: SarathiDatabase): SessionDao = database.sessionDao()

    @Provides
    fun provideMemoryDao(database: SarathiDatabase): MemoryDao = database.memoryDao()

    @Provides
    fun provideMessageDao(database: SarathiDatabase): MessageDao = database.messageDao()

    @Provides
    fun provideStepDao(database: SarathiDatabase): StepDao = database.stepDao()

    @Provides
    fun provideSoulDao(database: SarathiDatabase): SoulDao = database.soulDao()

    @Provides
    fun provideScheduledTaskDao(database: SarathiDatabase): ScheduledTaskDao = database.scheduledTaskDao()

    @Provides
    @Singleton
    fun provideDatabaseMaintenance(
        database: SarathiDatabase,
        @ApplicationContext context: Context,
    ): DatabaseMaintenance =
        object : DatabaseMaintenance {
            override fun sizeBytes(): Long {
                val path = context.getDatabasePath(DATABASE_NAME)
                val files = listOf(path, File(path.path + "-wal"), File(path.path + "-shm"))
                return files.sumOf { file -> if (file.exists()) file.length() else 0L }
            }

            override fun compact() {
                runCatching { database.openHelper.writableDatabase.execSQL("VACUUM") }
            }
        }
}

/** Binds the conversation repository interface to its Room implementation. */
@Module
@InstallIn(SingletonComponent::class)
abstract class DatabaseBindingModule {
    @Binds
    @Singleton
    abstract fun bindConversationRepository(implementation: RoomConversationRepository): ConversationRepository

    @Binds
    @Singleton
    abstract fun bindMemoryRepository(implementation: RoomMemoryRepository): MemoryRepository

    @Binds
    @Singleton
    abstract fun bindSoulRepository(implementation: RoomSoulRepository): SoulRepository

    @Binds
    @Singleton
    abstract fun bindSessionSummarizer(implementation: LocalSessionSummarizer): SessionSummarizer

    @Binds
    @Singleton
    abstract fun bindScheduledTaskRepository(implementation: RoomScheduledTaskRepository): ScheduledTaskRepository

    @Binds
    @Singleton
    abstract fun bindLocalDataExporter(implementation: RoomLocalDataExporter): LocalDataExporter

    @Binds
    @Singleton
    abstract fun bindLocalStorageManager(implementation: RoomLocalStorageManager): LocalStorageManager
}
