package al.ahgitdevelopment.municion.data.local.room

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Room migrations on the host JVM, checked against the schemas KSP exports to `shared/schemas`. */
class MunicionMigrationTest {
    private val connection: SQLiteConnection =
        BundledSQLiteDriver().open(createTempDirectory("municion-migration").resolve("municion.db").toString())

    @AfterTest
    fun close() = connection.close()

    @Test
    fun `cupo-anual-y-orden the version 33 schema can be created on the host`() {
        val v33 = ExportedSchema(33)

        v33.create(connection)

        assertMatches(v33)
    }

    @Test
    fun `cupo-anual-y-orden AC4 the 33 to 34 migration keeps every row and gastado and leaves the guias as legacy`() {
        ExportedSchema(33).create(connection)
        connection.execSQL(
            """
            INSERT INTO guias (id, id_compra, tipo_licencia, marca, modelo, apodo, tipo_arma, calibre1, num_guia, num_arma,
                cupo, gastado, updated_at, sync_id, deleted, data_quality)
            VALUES (6, 0, 1, 'Beretta', '686', 'Escopeta', 0, '12', 'G-6', 'A-6', 1000, 600, 1, 'guia-6', 0, 'ok'),
                   (7, 0, 1, 'Glock', '17', 'Pistola', 1, '9mm', 'G-7', 'A-7', 100, 40, 1, 'guia-7', 0, 'ok')
            """.trimIndent(),
        )
        connection.execSQL(
            """
            INSERT INTO compras (id, id_pos_guia, calibre1, unidades, precio, fecha, tipo, peso, marca, tienda, valoracion,
                updated_at, sync_id, guia_sync_id, deleted, data_quality)
            VALUES (3, 6, '12', 100, 30.0, '01/12/2026', 'Plomo', 32, 'Fiocchi', 'Tienda', 0, 1, 'compra-3', 'guia-6', 0, 'ok')
            """.trimIndent(),
        )

        MIGRATION_33_34.migrate(connection)

        assertMatches(ExportedSchema(34))
        val guias =
            connection.prepare("SELECT id, gastado, ajuste_gastado, ajuste_anio FROM guias ORDER BY id").use { stmt ->
                buildList {
                    while (stmt.step()) {
                        add(listOf(stmt.getLong(0), stmt.getLong(1), stmt.getLong(2), if (stmt.isNull(3)) null else stmt.getLong(3)))
                    }
                }
            }
        assertEquals(listOf(listOf(6L, 600L, 0L, null), listOf(7L, 40L, 0L, null)), guias)
        val compras =
            connection.prepare("SELECT id, unidades, guia_sync_id FROM compras").use { stmt ->
                buildList { while (stmt.step()) add(Triple(stmt.getLong(0), stmt.getLong(1), stmt.getText(2))) }
            }
        assertEquals(listOf(Triple(3L, 100L, "guia-6")), compras)
    }

    /** Every table and index of the database is the one [schema] declares, as Room checks when it opens it. */
    private fun assertMatches(schema: ExportedSchema) {
        schema.tableNames().forEach { table ->
            assertEquals(schema.columns(table), ExportedSchema.columnsIn(connection, table), table)
            assertEquals(schema.indexNames(table), ExportedSchema.indexNamesIn(connection, table), table)
        }
    }
}
