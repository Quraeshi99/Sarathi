package com.quraeshi.sarathi.core.data.db

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.io.File
import java.sql.Connection
import java.sql.DriverManager

/** Verifies the version 3 to 4 migration against a real SQLite database on the JVM. */
class ScheduledTaskMigrationTest {
    private lateinit var connection: Connection

    @BeforeEach
    fun openDatabase() {
        connection = DriverManager.getConnection("jdbc:sqlite::memory:")
        connection.createStatement().use { statement -> statement.execute("PRAGMA foreign_keys = ON") }
        createSchemaOf(version = 3)
    }

    @AfterEach
    fun closeDatabase() {
        connection.close()
    }

    @Test
    fun `version 4 schema contains the scheduled tables and their indices`() {
        applyMigration()

        listOf(TASK_TABLE, RUN_TABLE).forEach { table ->
            val expected = entityOf(version = 4, table = table)
            assertEquals(
                columnsOf(expected.createSql),
                actualColumns(table),
                "$table columns must match",
            )
            assertEquals(
                expected.indices.map(::indexNameOf).toSet(),
                actualIndexNames(table),
                "$table indices must match",
            )
        }
    }

    @Test
    fun `migration keeps existing conversations and soul notes untouched`() {
        connection
            .createStatement()
            .use { statement ->
                statement.executeUpdate(
                    "INSERT INTO sessions (id, threadType, title, startedAt, outcome) " +
                        "VALUES (7, 'MAIN', 'open settings', 1000, 'OPEN')",
                )
                statement.executeUpdate(
                    "INSERT INTO soul_notes (content, createdAt) VALUES ('Always reply in Hindi', 1000)",
                )
            }

        applyMigration()

        assertEquals(listOf("open settings"), queryStrings("SELECT title FROM sessions"))
        assertEquals(listOf("Always reply in Hindi"), queryStrings("SELECT content FROM soul_notes"))
        assertTrue(foreignKeyViolations().isEmpty(), "no foreign key violations")
    }

    @Test
    fun `deleting a session clears the source link and deleting a task cascades its runs`() {
        connection
            .createStatement()
            .use { statement ->
                statement.executeUpdate(
                    "INSERT INTO sessions (id, threadType, title, startedAt, outcome) " +
                        "VALUES (7, 'MAIN', 'chat', 1000, 'OPEN')",
                )
            }
        applyMigration()
        connection
            .createStatement()
            .use { statement ->
                statement.executeUpdate(
                    """
                    INSERT INTO scheduled_tasks
                        (id, kind, title, prompt, triggerAt, recurrence, status, createdAt, sourceSessionId)
                    VALUES (1, 'REMINDER', 'drink water', '', 5000, 'ONCE', 'ACTIVE', 1000, 7)
                    """.trimIndent(),
                )
                statement.executeUpdate(
                    """
                    INSERT INTO scheduled_task_runs (taskId, status, reason, scheduledFor, ranAt)
                    VALUES (1, 'SUCCEEDED', NULL, 5000, 5000)
                    """.trimIndent(),
                )
                statement.executeUpdate("DELETE FROM sessions WHERE id = 7")
            }

        assertEquals(listOf("1"), queryStrings("SELECT COUNT(*) FROM scheduled_tasks"))
        assertEquals(listOf<String?>(null), queryStringsNullable("SELECT sourceSessionId FROM scheduled_tasks"))

        connection
            .createStatement()
            .use { statement -> statement.executeUpdate("DELETE FROM scheduled_tasks WHERE id = 1") }
        assertEquals(listOf("0"), queryStrings("SELECT COUNT(*) FROM scheduled_task_runs"))
    }

    @Test
    fun `migration does not change the exported schema version marker`() {
        assertEquals(3, schemaVersion(3))
        assertEquals(4, schemaVersion(4))
    }

    private fun applyMigration() {
        connection.createStatement().use { statement ->
            MIGRATION_3_4_STATEMENTS.forEach(statement::execute)
        }
    }

    private fun createSchemaOf(version: Int) {
        val entities = entitiesOf(version)
        connection.createStatement().use { statement ->
            entities.forEach { entity ->
                statement.execute(entity.createSql.replace(TABLE_PLACEHOLDER, entity.tableName))
                entity.indices.forEach { index ->
                    statement.execute(index.replace(TABLE_PLACEHOLDER, entity.tableName))
                }
            }
        }
    }

    private fun queryStrings(sql: String): List<String> =
        connection.createStatement().use { statement ->
            statement.executeQuery(sql).use { rows ->
                buildList { while (rows.next()) add(rows.getString(1) ?: "null") }
            }
        }

    private fun queryStringsNullable(sql: String): List<String?> =
        connection.createStatement().use { statement ->
            statement.executeQuery(sql).use { rows ->
                buildList { while (rows.next()) add(rows.getString(1)) }
            }
        }

    private fun actualColumns(table: String): List<String> =
        connection.createStatement().use { statement ->
            statement.executeQuery("PRAGMA table_info($table)").use { rows ->
                buildList {
                    while (rows.next()) {
                        val name = rows.getString("name")
                        val type = rows.getString("type").uppercase()
                        val notNull = rows.getInt("notnull") != 0
                        val primaryKey = rows.getInt("pk") != 0
                        add("$name:$type:notNull=$notNull:pk=$primaryKey")
                    }
                }
            }
        }

    private fun columnsOf(createSql: String): List<String> {
        val body = createSql.substringAfter('(').substringBeforeLast(')')
        return splitDefinitions(body)
            .filterNot { definition ->
                definition.startsWith("FOREIGN KEY")
            }.map { definition ->
                val name =
                    COLUMN_NAME
                        .find(definition)
                        ?.groupValues
                        ?.get(1)
                        .orEmpty()
                val type =
                    COLUMN_TYPE
                        .find(definition)
                        ?.groupValues
                        ?.get(1)
                        ?.uppercase()
                        .orEmpty()
                val notNull = definition.contains("NOT NULL")
                val primaryKey = definition.contains("PRIMARY KEY")
                "$name:$type:notNull=$notNull:pk=$primaryKey"
            }
    }

    private fun actualIndexNames(table: String): Set<String> =
        connection.createStatement().use { statement ->
            statement.executeQuery("PRAGMA index_list($table)").use { rows ->
                buildSet {
                    while (rows.next()) {
                        val name = rows.getString("name")
                        if (!name.startsWith("sqlite_autoindex")) {
                            add(name)
                        }
                    }
                }
            }
        }

    private fun foreignKeyViolations(): List<String> =
        connection.createStatement().use { statement ->
            statement.executeQuery("PRAGMA foreign_key_check").use { rows ->
                buildList { while (rows.next()) add(rows.getString(1)) }
            }
        }

    private fun indexNameOf(createSql: String): String =
        INDEX_NAME.find(createSql)?.groupValues?.get(1) ?: error("index without a name: $createSql")

    private fun schemaVersion(version: Int): Int =
        schemaFile(version)
            .readText()
            .let { Json.parseToJsonElement(it).jsonObject }
            .getValue("database")
            .jsonObject
            .getValue("version")
            .jsonPrimitive
            .content
            .toInt()

    private fun entitiesOf(version: Int): List<ExpectedEntity> =
        schemaFile(version)
            .readText()
            .let { Json.parseToJsonElement(it).jsonObject }
            .getValue("database")
            .jsonObject
            .getValue("entities")
            .jsonArray
            .map { element ->
                val entity = element.jsonObject
                ExpectedEntity(
                    tableName = entity.string("tableName"),
                    createSql = entity.string("createSql"),
                    indices = entity["indices"]?.jsonArray?.map { it.jsonObject.string("createSql") }.orEmpty(),
                )
            }

    private fun entityOf(
        version: Int,
        table: String,
    ): ExpectedEntity =
        entitiesOf(version).firstOrNull { it.tableName == table }
            ?: error("table $table is missing from the version $version schema")

    private fun JsonObject.string(key: String): String = getValue(key).jsonPrimitive.content

    private fun schemaFile(version: Int): File =
        File(SCHEMA_DIRECTORY, "$version.json").also { file ->
            check(file.isFile) { "missing exported schema: ${file.absolutePath}" }
        }

    private fun splitDefinitions(body: String): List<String> {
        val parts = mutableListOf<String>()
        var depth = 0
        var start = 0
        body.forEachIndexed { index, character ->
            when (character) {
                '(' -> depth++
                ')' -> depth--
                ',' ->
                    if (depth == 0) {
                        parts += body.substring(start, index)
                        start = index + 1
                    }
            }
        }
        parts += body.substring(start)
        return parts.map { it.trim() }.filter { it.isNotEmpty() }
    }

    private data class ExpectedEntity(
        val tableName: String,
        val createSql: String,
        val indices: List<String>,
    )

    private companion object {
        const val SCHEMA_DIRECTORY = "schemas/com.quraeshi.sarathi.core.data.db.SarathiDatabase"
        const val TASK_TABLE = "scheduled_tasks"
        const val RUN_TABLE = "scheduled_task_runs"
        const val TABLE_PLACEHOLDER = "\${TABLE_NAME}"
        val COLUMN_NAME = Regex("`(\\w+)`")
        val COLUMN_TYPE = Regex("`\\w+` (\\w+)")
        val INDEX_NAME = Regex("CREATE INDEX IF NOT EXISTS `(\\w+)`")
    }
}
