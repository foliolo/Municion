package al.ahgitdevelopment.municion.data.local.room

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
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

        v33.tableNames().forEach { table ->
            assertEquals(v33.columns(table), ExportedSchema.columnsIn(connection, table), table)
            assertEquals(v33.indexNames(table), ExportedSchema.indexNamesIn(connection, table), table)
        }
    }
}
