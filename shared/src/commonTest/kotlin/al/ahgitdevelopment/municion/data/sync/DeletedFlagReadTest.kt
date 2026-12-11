package al.ahgitdevelopment.municion.data.sync

import al.ahgitdevelopment.municion.data.sync.dto.CompraDto
import al.ahgitdevelopment.municion.data.sync.dto.GuiaDto
import al.ahgitdevelopment.municion.data.sync.dto.LicenciaDto
import al.ahgitdevelopment.municion.data.sync.dto.TiradaDto
import dev.gitlive.firebase.internal.decode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/**
 * Pins how a downloaded `deleted` flag is read: GitLive's typed decode of the DTO (the same call
 * MunicionRtdbDatasource makes) followed by TolerantParsers. Raw maps use the types the Android
 * SDK hands back (Long for integers, Double for decimals).
 */
class DeletedFlagReadTest {
    @Test
    fun `deleted-booleano AC1 a guia downloaded with deleted 1 is kept and read as deleted`() {
        val dto = decode(GuiaDto.serializer(), rawGuia + ("deleted" to 1L))

        val guia = assertNotNull(TolerantParsers.parseGuia(SYNC_ID, dto))
        assertEquals(true, guia.deleted)
        assertEquals("ok", guia.dataQuality)
    }

    @Test
    fun `deleted-booleano AC1 a guia downloaded with deleted 0 is kept and read as active`() {
        val dto = decode(GuiaDto.serializer(), rawGuia + ("deleted" to 0L))

        val guia = assertNotNull(TolerantParsers.parseGuia(SYNC_ID, dto))
        assertEquals(false, guia.deleted)
        assertEquals("ok", guia.dataQuality)
    }

    @Test
    fun `deleted-booleano AC3 the four types read true and 1 as deleted, false 0 and absent as active`() {
        val cases: List<Pair<Any?, Boolean>> =
            listOf(
                true to true,
                false to false,
                1L to true,
                0L to false,
                1 to true,
                0 to false,
                1.0 to true,
                1.toByte() to true,
                ABSENT to false,
            )
        for ((raw, expected) in cases) {
            assertEquals(expected, readLicencia(raw), "Licencia, deleted = $raw")
            assertEquals(expected, readGuia(raw), "Guia, deleted = $raw")
            assertEquals(expected, readCompra(raw), "Compra, deleted = $raw")
            assertEquals(expected, readTirada(raw), "Tirada, deleted = $raw")
        }
    }

    private fun withDeleted(
        base: Map<String, Any?>,
        raw: Any?,
    ): Map<String, Any?> = if (raw === ABSENT) base else base + ("deleted" to raw)

    private fun readLicencia(raw: Any?): Boolean {
        val dto = decode(LicenciaDto.serializer(), withDeleted(rawLicencia, raw))
        return assertNotNull(TolerantParsers.parseLicencia(SYNC_ID, dto)).deleted
    }

    private fun readGuia(raw: Any?): Boolean {
        val dto = decode(GuiaDto.serializer(), withDeleted(rawGuia, raw))
        return assertNotNull(TolerantParsers.parseGuia(SYNC_ID, dto)).deleted
    }

    private fun readCompra(raw: Any?): Boolean {
        val dto = decode(CompraDto.serializer(), withDeleted(rawCompra, raw))
        return assertNotNull(TolerantParsers.parseCompra(SYNC_ID, dto)).deleted
    }

    private fun readTirada(raw: Any?): Boolean {
        val dto = decode(TiradaDto.serializer(), withDeleted(rawTirada, raw))
        return assertNotNull(TolerantParsers.parseTirada(SYNC_ID, dto)).deleted
    }

    private companion object {
        const val SYNC_ID = "0d02e861-2e34-351b-b27f-311b6d60c54a"
        val ABSENT = Any()

        val rawLicencia: Map<String, Any?> =
            mapOf(
                "syncId" to SYNC_ID,
                "tipo" to 1L,
                "edad" to 40L,
                "fechaExpedicion" to "01/01/2020",
                "fechaCaducidad" to "01/01/2030",
                "numLicencia" to "B-123",
                "updatedAt" to 1_765_000_000_000L,
                "dataQuality" to "ok",
            )

        val rawGuia: Map<String, Any?> =
            mapOf(
                "syncId" to SYNC_ID,
                "tipoLicencia" to 1L,
                "marca" to "Beretta",
                "modelo" to "686",
                "apodo" to "Escopeta",
                "tipoArma" to 1L,
                "calibre1" to "12",
                "numGuia" to "G-1",
                "numArma" to "A-1",
                "cupo" to 1000L,
                "gastado" to 150L,
                "updatedAt" to 1_765_000_000_000L,
                "dataQuality" to "ok",
            )

        val rawCompra: Map<String, Any?> =
            mapOf(
                "syncId" to SYNC_ID,
                "guiaSyncId" to "1b02e861-2e34-351b-b27f-311b6d60c54a",
                "idPosGuia" to 1L,
                "calibre1" to "12",
                "unidades" to 250L,
                "precio" to 62.5,
                "fecha" to "15/03/2026",
                "tipo" to "Cartucho",
                "peso" to 32L,
                "marca" to "Fiocchi",
                "valoracion" to 0.0,
                "updatedAt" to 1_765_000_000_000L,
                "dataQuality" to "ok",
            )

        val rawTirada: Map<String, Any?> =
            mapOf(
                "syncId" to SYNC_ID,
                "descripcion" to "Tirada social",
                "rango" to "Galería Municipal",
                "modalidad" to "Precisión",
                "fecha" to "20/04/2026",
                "puntuacion" to 540L,
                "updatedAt" to 1_765_000_000_000L,
                "dataQuality" to "ok",
            )
    }
}
