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

/**
 * Verifies the version 2 to 3 migration against a real SQLite database.
 *
 * The version 2 schema is rebuilt from the exported schema file, the migration SQL runs on top of
 * it, and the result is compared with the exported version 3 schema, so the migration cannot drift
 * from the entities without a red test.
 */
class SoulMigrationTest {
    private lateinit var connection: Connection

    @BeforeEach
    fun openDatabase() {
        connection = DriverManager.getConnection("jdbc:sqlite::memory:")
        connection.createStatement().use { statement -> statement.execute("PRAGMA foreign_keys = ON") }
        createSchemaOf(version = 2)
    }

    @AfterEach
    fun closeDatabase() {
        connection.close()
    }

    @Test
    fun `version 3 schema contains the soul table and its index`() {
        applyMigration()

        val expected = entityOf(version = 3, table = SOUL_TABLE)
        assertEquals(
            columnsOf(expected.createSql),
            actualColumns(SOUL_TABLE),
            "soul_notes columns must match the exported schema",
        )
        assertEquals(
            expected.indices.map { index -> indexNameOf(index) }.toSet(),
            actualIndexNames(SOUL_TABLE),
            "soul_notes indices must match the exported schema",
        )
    }

    @Test
    fun `migration keeps conversations and memories untouched`() {
        connection
            .createStatement()
            .use { statement ->
                statement.executeUpdate(
                    """
                    INSERT INTO sessions (id, threadType, title, startedAt, outcome)
                    VALUES (7, 'MAIN', 'open settings', 1000, 'OPEN')
                    """.trimIndent(),
                )
                statement.executeUpdate(
                    """
                    INSERT INTO memory_items (category, content, pinned, sourceSessionId, createdAt)
                    VALUES ('PREFERENCE', 'Prefers dark mode', 1, 7, 1000)
                    """.trimIndent(),
                )
            }

        applyMigration()

        assertEquals(listOf("Prefers dark mode"), queryStrings("SELECT content FROM memory_items"))
        assertEquals(listOf("open settings"), queryStrings("SELECT title FROM sessions"))
        assertTrue(foreignKeyViolations().isEmpty(), "no foreign key violations")
    }

    @Test
    fun `soul notes can be inserted after migration`() {
        applyMigration()

        connection
            .createStatement()
            .use { statement ->
                statement.executeUpdate(
                    "INSERT INTO soul_notes (content, createdAt) VALUES ('Always reply in Hindi', 1000)",
                )
            }

        assertEquals(listOf("Always reply in Hindi"), queryStrings("SELECT content FROM soul_notes"))
    }

    @Test
    fun `migration does not change the exported schema version marker`() {
        assertEquals(2, schemaVersion(2))
        assertEquals(3, schemaVersion(3))
    }

    private fun applyMigration() {
        connection.createStatement().use { statement ->
            MIGRATION_2_3_STATEMENTS.forEach(statement::execute)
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
        return splitDefinitions(body).map { definition ->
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
        const val SOUL_TABLE = "soul_notes"
        const val TABLE_PLACEHOLDER = "\${TABLE_NAME}"
        val COLUMN_NAME = Regex("`(\\w+)`")
        val COLUMN_TYPE = Regex("`\\w+` (\\w+)")
        val INDEX_NAME = Regex("CREATE INDEX IF NOT EXISTS `(\\w+)`")
    }
}
