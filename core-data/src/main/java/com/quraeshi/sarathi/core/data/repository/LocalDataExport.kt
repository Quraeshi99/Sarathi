package com.quraeshi.sarathi.core.data.repository

import com.quraeshi.sarathi.core.data.db.MemoryDao
import com.quraeshi.sarathi.core.data.db.MessageDao
import com.quraeshi.sarathi.core.data.db.ScheduledTaskDao
import com.quraeshi.sarathi.core.data.db.SessionDao
import com.quraeshi.sarathi.core.data.di.IoDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import javax.inject.Inject
import javax.inject.Singleton

/** Builds a complete, readable copy of the user's local data for export to a chosen file. */
interface LocalDataExporter {
    /**
     * Serialises memories, conversations with messages, and scheduled tasks with their run
     * history as pretty-printed JSON. Nothing is uploaded; the caller writes the returned text to
     * a file the user picked through the system document picker.
     */
    suspend fun exportJson(exportedAt: Long): String
}

/** Room-backed exporter; content was already redacted on write, so no extra masking is needed. */
@Singleton
class RoomLocalDataExporter
    @Inject
    constructor(
        private val memoryDao: MemoryDao,
        private val sessionDao: SessionDao,
        private val messageDao: MessageDao,
        private val scheduledTaskDao: ScheduledTaskDao,
        @IoDispatcher private val io: CoroutineDispatcher,
    ) : LocalDataExporter {
        @Suppress("LongMethod", "CyclomaticComplexMethod")
        override suspend fun exportJson(exportedAt: Long): String =
            withContext(io) {
                val memories = memoryDao.all()
                val sessions = sessionDao.allForExport()
                val messages = messageDao.allForExport()
                val tasks = scheduledTaskDao.all()
                val runs = scheduledTaskDao.allRuns()
                val root =
                    buildJsonObject {
                        put("app", EXPORT_APP_NAME)
                        put("schemaVersion", EXPORT_SCHEMA_VERSION)
                        put("exportedAt", exportedAt)
                        putJsonArray("memories") {
                            memories.forEach { item ->
                                addJsonObject {
                                    put("id", item.id)
                                    put("category", item.category.name)
                                    put("text", item.content)
                                    put("pinned", item.pinned)
                                    put("createdAt", item.createdAt)
                                    item.expiresAt?.let { put("expiresAt", it) }
                                    item.sourceSessionId?.let { put("sourceSessionId", it) }
                                }
                            }
                        }
                        putJsonArray("sessions") {
                            sessions.forEach { session ->
                                addJsonObject {
                                    put("id", session.id)
                                    put("threadType", session.threadType.name)
                                    put("title", session.title)
                                    put("startedAt", session.startedAt)
                                    session.endedAt?.let { put("endedAt", it) }
                                    put("outcome", session.outcome.name)
                                    session.summary?.let { put("summary", it) }
                                    session.providerId?.let { put("providerId", it) }
                                    session.modelId?.let { put("modelId", it) }
                                }
                            }
                        }
                        putJsonArray("messages") {
                            messages.forEach { message ->
                                addJsonObject {
                                    put("id", message.id)
                                    put("sessionId", message.sessionId)
                                    put("author", message.author.name)
                                    put("content", message.content)
                                    put("createdAt", message.createdAt)
                                }
                            }
                        }
                        putJsonArray("scheduledTasks") {
                            tasks.forEach { task ->
                                addJsonObject {
                                    put("id", task.id)
                                    put("kind", task.kind)
                                    put("title", task.title)
                                    put("prompt", task.prompt)
                                    put("triggerAt", task.triggerAt)
                                    put("recurrence", task.recurrence)
                                    put("status", task.status)
                                    put("createdAt", task.createdAt)
                                    task.lastRunAt?.let { put("lastRunAt", it) }
                                    task.lastRunStatus?.let { put("lastRunStatus", it) }
                                    task.lastRunReason?.let { put("lastRunReason", it) }
                                    task.sourceSessionId?.let { put("sourceSessionId", it) }
                                }
                            }
                        }
                        putJsonArray("scheduledRuns") {
                            runs.forEach { run ->
                                addJsonObject {
                                    put("id", run.id)
                                    put("taskId", run.taskId)
                                    put("taskTitle", run.taskTitle)
                                    put("kind", run.kind)
                                    put("status", run.status)
                                    run.reason?.let { put("reason", it) }
                                    put("scheduledFor", run.scheduledFor)
                                    put("ranAt", run.ranAt)
                                }
                            }
                        }
                    }
                PRETTY_JSON.encodeToString(JsonObject.serializer(), root)
            }

        private companion object {
            const val EXPORT_APP_NAME = "Sarathi"
            const val EXPORT_SCHEMA_VERSION = 1
            val PRETTY_JSON = Json { prettyPrint = true }
        }
    }
