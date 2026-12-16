package com.quraeshi.sarathi.core.data.db

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.io.File
import java.sql.Connection
import java.sql.DriverManager

/**
 * Verifies the version 1 to 2 migration against a real SQLite database.
 *
 * Room validates the schema on the device, which needs an emulator. This test runs the same SQL on
 * a JVM SQLite build instead and compares the result with the schema Room exported, so the
 * migration cannot drift from the entities without a red test.
 */
class MemoryMigrationTest {
    private lateinit var connection: Connection

    @BeforeEach
    fun openDatabase() {
        connection = DriverManager.getConnection("jdbc:sqlite::memory:")
        connection.createStatement().use { statement -> statement.execute("PRAGMA foreign_keys = ON") }
        createVersionOneSchema()
    }

    @AfterEach
    fun closeDatabase() {
        connection.close()
    }

    @Test
    fun `version 2 schema contains the memory table and its indices`() {
        applyMigration()

        val expected = entityOf(version = 2, table = MEMORY_TABLE)
        assertEquals(
            columnsOf(expected.createSql),
            actualColumns(MEMORY_TABLE),
            "memory_items columns must match the exported schema",
        )
        assertEquals(
            expected.indices.flatMap { index -> indexNamesOf(index) }.toSet(),
            actualIndexNames(MEMORY_TABLE),
            "memory_items indices must match the exported schema",
        )
    }

    @Test
    fun `migration keeps existing conversations untouched`() {
        insertSession(id = 7, title = "open settings")

        applyMigration()

        val expected = entityOf(version = 1, table = SESSIONS_TABLE)
        assertEquals(columnsOf(expected.createSql), actualColumns(SESSIONS_TABLE))
        val titles =
            connection
                .createStatement()
                .use { statement ->
                    statement.executeQuery("SELECT title FROM sessions WHERE id = 7").use { rows ->
                        buildList { while (rows.next()) add(rows.getString(1)) }
                    }
                }
        assertEquals(listOf("open settings"), titles)
    }

    @Test
    fun `deleting a conversation keeps its memories and clears the source link`() {
        insertSession(id = 7, title = "open settings")
        applyMigration()
        connection
            .createStatement()
            .use { statement ->
                statement.executeUpdate(
                    """
                    INSERT INTO memory_items (category, content, pinned, sourceSessionId, createdAt)
                    VALUES ('PREFERENCE', 'Prefers dark mode', 0, 7, 1000)
                    """.trimIndent(),
                )
            }

        connection.createStatement().use { statement -> statement.executeUpdate("DELETE FROM sessions WHERE id = 7") }

        connection
            .createStatement()
            .use { statement ->
                statement.executeQuery("SELECT content, sourceSessionId FROM memory_items").use { rows ->
                    assertTrue(rows.next(), "the memory must survive the deleted conversation")
                    assertEquals("Prefers dark mode", rows.getString(1))
                    assertNull(rows.getObject(2), "the source link must be cleared")
                }
            }
        assertTrue(foreignKeyViolations().isEmpty(), "no foreign key violations")
    }

    @Test
    fun `migration does not change the exported schema version marker`() {
        assertEquals(1, schemaVersion(1))
        assertEquals(2, schemaVersion(2))
    }

    private fun applyMigration() {
        connection.createStatement().use { statement ->
            MIGRATION_1_2_STATEMENTS.forEach(statement::execute)
        }
    }

    private fun createVersionOneSchema() {
        val entities = entitiesOf(version = 1)
        connection.createStatement().use { statement ->
            entities.forEach { entity ->
                statement.execute(entity.createSql.forTable(entity.tableName))
                entity.indices.forEach { index -> statement.execute(index.forTable(entity.tableName)) }
            }
        }
    }

    private fun insertSession(
        id: Long,
        title: String,
    ) {
        connection
            .createStatement()
            .use { statement ->
                statement.executeUpdate(
                    """
                    INSERT INTO sessions (id, threadType, title, startedAt, outcome)
                    VALUES ($id, 'MAIN', '$title', 1000, 'OPEN')
                    """.trimIndent(),
                )
            }
    }

    private fun actualColumns(table: String): List<Column> =
        connection.createStatement().use { statement ->
            statement.executeQuery("PRAGMA table_info($table)").use { rows ->
                buildList {
                    while (rows.next()) {
                        add(
                            Column(
                                name = rows.getString("name"),
                                type = rows.getString("type").uppercase(),
                                notNull = rows.getInt("notnull") != 0,
                                primaryKey = rows.getInt("pk") != 0,
                            ),
                        )
                    }
                }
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
                    indices = entity.indices(),
                )
            }

    private fun entityOf(
        version: Int,
        table: String,
    ): ExpectedEntity =
        entitiesOf(version).firstOrNull { it.tableName == table }
            ?: error("table $table is missing from the version $version schema")

    private fun JsonObject.indices(): List<String> =
        this["indices"]?.jsonArray?.map { it.jsonObject.string("createSql") }.orEmpty()

    private fun JsonObject.string(key: String): String = getValue(key).jsonPrimitive.content

    private fun schemaFile(version: Int): File =
        File(SCHEMA_DIRECTORY, "$version.json").also { file ->
            check(file.isFile) { "missing exported schema: ${file.absolutePath}" }
        }

    /** Splits the body of a CREATE TABLE statement on the commas that separate definitions. */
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

    private fun columnsOf(createSql: String): List<Column> {
        val body = createSql.substringAfter('(').substringBeforeLast(')')
        return splitDefinitions(body).mapNotNull { definition ->
            if (CONSTRAINT_KEYWORDS.any { definition.startsWith(it) }) {
                null
            } else {
                COLUMN_PATTERN.find(definition)?.let { match ->
                    val rest = match.groupValues[3]
                    Column(
                        name = match.groupValues[1],
                        type = match.groupValues[2].uppercase(),
                        notNull = rest.contains("NOT NULL"),
                        primaryKey = rest.contains("PRIMARY KEY"),
                    )
                }
            }
        }
    }

    private fun indexNamesOf(createSql: String): Set<String> =
        INDICES_OF_TABLE
            .findAll(createSql)
            .map { match -> match.groupValues[1] }
            .toSet()

    private fun String.forTable(table: String): String = replace("\${TABLE_NAME}", table)

    private data class Column(
        val name: String,
        val type: String,
        val notNull: Boolean,
        val primaryKey: Boolean,
    )

    private data class ExpectedEntity(
        val tableName: String,
        val createSql: String,
        val indices: List<String>,
    )

    private companion object {
        const val SCHEMA_DIRECTORY = "schemas/com.quraeshi.sarathi.core.data.db.SarathiDatabase"
        const val MEMORY_TABLE = "memory_items"
        const val SESSIONS_TABLE = "sessions"
        val COLUMN_PATTERN = Regex("^`(\\w+)` (\\w+)(.*)$")
        val INDICES_OF_TABLE = Regex("CREATE INDEX IF NOT EXISTS `(\\w+)`")
        val CONSTRAINT_KEYWORDS =
            listOf("FOREIGN KEY", "PRIMARY KEY", "UNIQUE", "CHECK", "CONSTRAINT")
    }
}
