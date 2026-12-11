package al.ahgitdevelopment.municion.data.local.room

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.io.path.Path
import kotlin.io.path.readText

/**
 * A Room schema exported by KSP to `shared/schemas`. Stands in for room-testing's `MigrationTestHelper`,
 * whose Android artifact reads schemas from instrumentation assets and cannot run on the host JVM.
 */
class ExportedSchema(
    version: Int,
) {
    private val database: JsonObject =
        Json
            .parseToJsonElement(Path(SCHEMA_DIR, "$version.json").readText())
            .jsonObject
            .getValue("database")
            .jsonObject

    private val entities = database.getValue("entities").jsonArray.map { it.jsonObject }

    /** Creates every table, index and Room's master table of this version, like `createDatabase(version)`. */
    fun create(connection: SQLiteConnection) {
        entities.forEach { entity ->
            val table = entity.string("tableName")
            connection.execSQL(entity.string("createSql").replace("\${TABLE_NAME}", table))
            entity.indices().forEach { connection.execSQL(it.string("createSql").replace("\${TABLE_NAME}", table)) }
        }
        database.getValue("setupQueries").jsonArray.forEach { connection.execSQL(it.jsonPrimitive.content) }
    }

    /** Columns of [table] as this schema declares them. */
    fun columns(table: String): Set<Column> {
        val entity = entities.single { it.string("tableName") == table }
        val primaryKey =
            entity
                .getValue("primaryKey")
                .jsonObject
                .getValue("columnNames")
                .jsonArray
                .map { it.jsonPrimitive.content }
        return entity
            .getValue("fields")
            .jsonArray
            .map { it.jsonObject }
            .map { field ->
                val name = field.string("columnName")
                Column(
                    name = name,
                    affinity = field.string("affinity"),
                    notNull = field["notNull"]?.jsonPrimitive?.boolean ?: false,
                    defaultValue = field["defaultValue"]?.jsonPrimitive?.content,
                    primaryKeyPosition = primaryKey.indexOf(name) + 1,
                )
            }.toSet()
    }

    /** Index names of [table] as this schema declares them. */
    fun indexNames(table: String): Set<String> =
        entities
            .single { it.string("tableName") == table }
            .indices()
            .map { it.string("name") }
            .toSet()

    fun tableNames(): Set<String> = entities.map { it.string("tableName") }.toSet()

    data class Column(
        val name: String,
        val affinity: String,
        val notNull: Boolean,
        val defaultValue: String?,
        val primaryKeyPosition: Int,
    )

    private fun JsonObject.string(key: String) = getValue(key).jsonPrimitive.content

    private fun JsonObject.indices() = this["indices"]?.jsonArray?.map { it.jsonObject }.orEmpty()

    companion object {
        /** Relative to the test working directory, which Gradle sets to the `shared` module. */
        private const val SCHEMA_DIR = "schemas/al.ahgitdevelopment.municion.data.local.room.MunicionDatabase"

        /** Columns of [table] as they are in the database behind [connection] (`PRAGMA table_info`). */
        fun columnsIn(
            connection: SQLiteConnection,
            table: String,
        ): Set<Column> =
            connection.prepare("PRAGMA table_info(`$table`)").use { stmt ->
                buildSet {
                    while (stmt.step()) {
                        add(
                            Column(
                                name = stmt.getText(1),
                                affinity = stmt.getText(2),
                                notNull = stmt.getLong(3) != 0L,
                                defaultValue = if (stmt.isNull(4)) null else stmt.getText(4),
                                primaryKeyPosition = stmt.getLong(5).toInt(),
                            ),
                        )
                    }
                }
            }

        /** Index names of [table] in the database behind [connection], SQLite's own ones excluded. */
        fun indexNamesIn(
            connection: SQLiteConnection,
            table: String,
        ): Set<String> =
            connection.prepare("PRAGMA index_list(`$table`)").use { stmt ->
                buildSet {
                    while (stmt.step()) stmt.getText(1).takeUnless { it.startsWith("sqlite_autoindex") }?.let(::add)
                }
            }
    }
}
