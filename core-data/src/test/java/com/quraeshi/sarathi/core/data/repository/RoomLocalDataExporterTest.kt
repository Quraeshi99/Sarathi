package com.quraeshi.sarathi.core.data.repository

import com.quraeshi.sarathi.core.data.db.MemoryCategory
import com.quraeshi.sarathi.core.data.db.MemoryItemEntity
import com.quraeshi.sarathi.core.data.db.MessageAuthor
import com.quraeshi.sarathi.core.data.db.MessageEntity
import com.quraeshi.sarathi.core.data.db.ScheduledTaskEntity
import com.quraeshi.sarathi.core.data.db.ScheduledTaskRunEntity
import com.quraeshi.sarathi.core.data.db.SessionEntity
import com.quraeshi.sarathi.core.data.db.SessionOutcome
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RoomLocalDataExporterTest {
    private val memoryDao = FakeMemoryDao()
    private val messageDao = FakeMessageDao()
    private val sessionDao = FakeSessionDao(messageDao)
    private val scheduledDao = FakeScheduledTaskDao()
    private val exporter =
        RoomLocalDataExporter(
            memoryDao = memoryDao,
            sessionDao = sessionDao,
            messageDao = messageDao,
            scheduledTaskDao = scheduledDao,
            io = UnconfinedTestDispatcher(),
        )

    @Test
    @Suppress("LongMethod")
    fun `export includes memories chats messages and scheduled tasks with runs`() =
        runTest {
            memoryDao.insert(
                MemoryItemEntity(
                    category = MemoryCategory.FACT,
                    content = "Lives in Pune",
                    pinned = true,
                    createdAt = 1000L,
                ),
            )
            val sessionId =
                sessionDao.insert(
                    SessionEntity(
                        title = "Morning chat",
                        startedAt = 2000L,
                        endedAt = 3000L,
                        outcome = SessionOutcome.COMPLETED,
                        summary = "Talked about tea",
                    ),
                )
            messageDao.insert(
                MessageEntity(
                    sessionId = sessionId,
                    author = MessageAuthor.USER,
                    content = "remember I live in Pune",
                    createdAt = 2100L,
                ),
            )
            val taskId =
                scheduledDao.insert(
                    ScheduledTaskEntity(
                        kind = "REMINDER",
                        title = "Drink water",
                        triggerAt = 5000L,
                        recurrence = "DAILY",
                        status = "ACTIVE",
                        createdAt = 4000L,
                    ),
                )
            scheduledDao.insertRun(
                ScheduledTaskRunEntity(
                    taskId = taskId,
                    status = "SUCCEEDED",
                    reason = null,
                    scheduledFor = 5000L,
                    ranAt = 5001L,
                ),
            )

            val root = Json.parseToJsonElement(exporter.exportJson(exportedAt = 9000L)).jsonObject

            assertEquals("Sarathi", root.string("app"))
            assertEquals(1, root.getValue("schemaVersion").jsonPrimitive.int)
            assertEquals(9000L, root.getValue("exportedAt").jsonPrimitive.long)
            val memory = root.objects("memories").single()
            assertEquals("FACT", memory.string("category"))
            assertEquals("Lives in Pune", memory.string("text"))
            assertEquals(true, memory.getValue("pinned").jsonPrimitive.boolean)
            val session = root.objects("sessions").single()
            assertEquals("Morning chat", session.string("title"))
            assertEquals("COMPLETED", session.string("outcome"))
            val message = root.objects("messages").single()
            assertEquals(sessionId, message.getValue("sessionId").jsonPrimitive.long)
            assertEquals("USER", message.string("author"))
            assertEquals("remember I live in Pune", message.string("content"))
            val task = root.objects("scheduledTasks").single()
            assertEquals("Drink water", task.string("title"))
            assertEquals("DAILY", task.string("recurrence"))
            val run = root.objects("scheduledRuns").single()
            assertEquals(taskId, run.getValue("taskId").jsonPrimitive.long)
            assertEquals("SUCCEEDED", run.string("status"))
        }

    @Test
    fun `an empty database still exports valid json with empty arrays`() =
        runTest {
            val root = Json.parseToJsonElement(exporter.exportJson(exportedAt = 1L)).jsonObject

            listOf("memories", "sessions", "messages", "scheduledTasks", "scheduledRuns").forEach { key ->
                assertEquals(0, root.getArray(key).size, "$key should be empty")
            }
            assertTrue(root.getArray("memories").isEmpty())
        }

    private fun JsonObject.string(key: String): String = getValue(key).jsonPrimitive.content

    private fun JsonObject.getArray(key: String): JsonArray = getValue(key).jsonArray

    private fun JsonObject.objects(key: String): List<JsonObject> = getArray(key).map { element -> element.jsonObject }
}
