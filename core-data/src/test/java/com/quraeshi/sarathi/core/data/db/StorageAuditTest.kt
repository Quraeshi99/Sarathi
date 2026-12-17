package com.quraeshi.sarathi.core.data.db

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.io.File
import java.sql.Connection
import java.sql.DriverManager

/**
 * Cross-table audit on the real version 4 schema: deleting a conversation clears the links from
 * memories and scheduled tasks without deleting them, while messages, steps and runs are removed
 * with their parent row. Deleting memories never touches chats or scheduled tasks.
 */
class StorageAuditTest {
    private lateinit var connection: Connection

    @BeforeEach
    fun openDatabase() {
        connection = DriverManager.getConnection("jdbc:sqlite::memory:")
        connection.createStatement().use { statement -> statement.execute("PRAGMA foreign_keys = ON") }
        createSchema()
        seedRows()
    }

    @AfterEach
    fun closeDatabase() {
        connection.close()
    }

    @Test
    fun `deleting a session cascades messages and steps and nulls source links`() {
        connection.createStatement().use { statement ->
            statement.executeUpdate("DELETE FROM sessions WHERE id = 1")
        }

        assertEquals(listOf("0"), count("messages"))
        assertEquals(listOf("0"), count("steps"))
        assertEquals(listOf("1"), count("memory_items"))
        assertEquals(listOf("1"), count("scheduled_tasks"))
        assertEquals(listOf("1"), count("scheduled_task_runs"))
        assertEquals(listOf("1"), count("soul_notes"))
        assertNull(singleNullable("SELECT sourceSessionId FROM memory_items WHERE id = 1"))
        assertNull(singleNullable("SELECT sourceSessionId FROM scheduled_tasks WHERE id = 1"))
    }

    @Test
    fun `deleting all memories leaves conversations and scheduled tasks intact`() {
        connection.createStatement().use { statement ->
            statement.executeUpdate("DELETE FROM memory_items")
        }

        assertEquals(listOf("0"), count("memory_items"))
        assertEquals(listOf("1"), count("sessions"))
        assertEquals(listOf("1"), count("messages"))
        assertEquals(listOf("1"), count("scheduled_tasks"))
        assertEquals(listOf("1"), count("soul_notes"))
    }

    @Test
    fun `deleting a scheduled task cascades its run history`() {
        connection.createStatement().use { statement ->
            statement.executeUpdate("DELETE FROM scheduled_tasks WHERE id = 1")
        }

        assertEquals(listOf("0"), count("scheduled_task_runs"))
        assertEquals(listOf("1"), count("memory_items"))
        assertEquals(listOf("1"), count("sessions"))
    }

    private fun seedRows() {
        connection.createStatement().use { statement ->
            statement.executeUpdate(
                "INSERT INTO sessions (id, threadType, title, startedAt, outcome) " +
                    "VALUES (1, 'MAIN', 'chat', 1000, 'OPEN')",
            )
            statement.executeUpdate(
                "INSERT INTO messages (id, sessionId, author, content, createdAt) " +
                    "VALUES (1, 1, 'USER', 'hello', 1000)",
            )
            statement.executeUpdate(
                "INSERT INTO steps " +
                    "(id, sessionId, stepIndex, actionType, summary, outcome, failureReason, createdAt) " +
                    "VALUES (1, 1, 0, 'OPEN_APP', 'Opened app', 'SUCCEEDED', NULL, 1000)",
            )
            statement.executeUpdate(
                "INSERT INTO memory_items (id, category, content, pinned, sourceSessionId, createdAt, expiresAt) " +
                    "VALUES (1, 'FACT', 'Lives in Pune', 0, 1, 1000, NULL)",
            )
            statement.executeUpdate(
                "INSERT INTO soul_notes (id, content, createdAt) VALUES (1, 'Be brief', 1000)",
            )
            statement.executeUpdate(
                "INSERT INTO scheduled_tasks " +
                    "(id, kind, title, prompt, triggerAt, recurrence, status, createdAt, sourceSessionId) " +
                    "VALUES (1, 'REMINDER', 'Drink water', '', 5000, 'ONCE', 'ACTIVE', 1000, 1)",
            )
            statement.executeUpdate(
                "INSERT INTO scheduled_task_runs (id, taskId, status, reason, scheduledFor, ranAt) " +
                    "VALUES (1, 1, 'SUCCEEDED', NULL, 5000, 5000)",
            )
        }
    }

    private fun count(table: String): List<String> =
        connection.createStatement().use { statement ->
            statement.executeQuery("SELECT COUNT(*) FROM $table").use { rows ->
                buildList { while (rows.next()) add(rows.getInt(1).toString()) }
            }
        }

    @Suppress("NestedBlockDepth")
    private fun singleNullable(sql: String): Long? =
        connection.createStatement().use { statement ->
            statement.executeQuery(sql).use { rows ->
                if (!rows.next()) {
                    null
                } else {
                    val value = rows.getLong(1)
                    if (rows.wasNull()) null else value
                }
            }
        }

    private fun createSchema() {
        val schemaFile = File(SCHEMA_DIRECTORY, "4.json")
        check(schemaFile.isFile) { "missing exported schema: ${schemaFile.absolutePath}" }
        val entities =
            Json
                .parseToJsonElement(schemaFile.readText())
                .jsonObject
                .getValue("database")
                .jsonObject
                .getValue("entities")
                .jsonArray
                .map { element -> element.jsonObject }
        connection.createStatement().use { statement ->
            entities.forEach { entity ->
                val table = entity.getValue("tableName").jsonPrimitive.content
                val createSql =
                    entity
                        .getValue("createSql")
                        .jsonPrimitive.content
                        .replace(TABLE_PLACEHOLDER, table)
                statement.execute(createSql)
                entity["indices"]?.jsonArray?.forEach { index ->
                    val indexSql =
                        index.jsonObject
                            .getValue("createSql")
                            .jsonPrimitive.content
                    statement.execute(indexSql.replace(TABLE_PLACEHOLDER, table))
                }
            }
        }
    }

    private companion object {
        const val SCHEMA_DIRECTORY = "schemas/com.quraeshi.sarathi.core.data.db.SarathiDatabase"
        const val TABLE_PLACEHOLDER = "\${TABLE_NAME}"
    }
}
