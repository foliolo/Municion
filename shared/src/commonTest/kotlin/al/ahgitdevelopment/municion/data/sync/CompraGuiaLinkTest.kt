package al.ahgitdevelopment.municion.data.sync

import al.ahgitdevelopment.municion.data.local.room.entities.Compra
import al.ahgitdevelopment.municion.data.sync.dto.CompraDto
import al.ahgitdevelopment.municion.data.sync.dto.GuiaDto
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class CompraGuiaLinkTest {
    @Test
    fun `compra-guia-link AC2 a legacy purchase links to the sync id of its legacy guia`() {
        val guia = assertNotNull(TolerantParsers.parseGuia("6", legacyGuiaDto))
        val compra = assertNotNull(TolerantParsers.parseCompra("3", legacyCompraDto))

        assertEquals(guia.syncId, CompraGuiaLink.guiaSyncIdOf(compra))
    }

    @Test
    fun `compra-guia-link AC2 a legacy purchase with a blank link still derives it`() {
        val compra = assertNotNull(TolerantParsers.parseCompra("3", legacyCompraDto)).copy(guiaSyncId = " ")

        assertEquals(SyncIdGenerator.deterministicSyncId("Guia", 6), CompraGuiaLink.guiaSyncIdOf(compra))
    }

    @Test
    fun `compra-guia-link AC3 a recent purchase without link has no guia`() {
        val compra = recentCompra.copy(guiaSyncId = null, idPosGuia = 6)

        assertNull(CompraGuiaLink.guiaSyncIdOf(compra))
    }

    @Test
    fun `compra-guia-link AC3 a legacy purchase without a guia reference has no guia`() {
        val compra = assertNotNull(TolerantParsers.parseCompra("3", legacyCompraDto.copy(idPosGuia = 0)))

        assertNull(CompraGuiaLink.guiaSyncIdOf(compra))
    }

    @Test
    fun `compra-guia-link AC1 a stable link wins over the local guia reference`() {
        val legacy = assertNotNull(TolerantParsers.parseCompra("3", legacyCompraDto)).copy(guiaSyncId = LINKED_GUIA)

        assertEquals(LINKED_GUIA, CompraGuiaLink.guiaSyncIdOf(legacy))
        assertEquals(LINKED_GUIA, CompraGuiaLink.guiaSyncIdOf(recentCompra))
    }

    private companion object {
        const val LINKED_GUIA = "8e2f6c1a-4b3d-4e5f-9a8b-7c6d5e4f3a2b"

        /** A guía written by 2.x/3.x: integer key, no syncId. */
        val legacyGuiaDto =
            GuiaDto(
                id = 6,
                tipoLicencia = 1,
                marca = "Beretta",
                modelo = "686",
                apodo = "Escopeta",
                calibre1 = "12",
                numGuia = "G-6",
                numArma = "A-6",
                cupo = 1000,
                gastado = 600,
            )

        /** A purchase written by 2.x/3.x: integer key, no syncId, guía referenced by its legacy id. */
        val legacyCompraDto =
            CompraDto(
                id = 3,
                idPosGuia = 6,
                calibre1 = "12",
                unidades = 100,
                precio = 30.0,
                fecha = "01/12/2026",
                tipo = "Plomo",
                peso = 32,
                marca = "Fiocchi",
                tienda = "Tienda",
            )

        /** A purchase created by 4.x: random syncId and a stable link. */
        val recentCompra =
            Compra(
                id = 1,
                idPosGuia = 2,
                guiaSyncId = LINKED_GUIA,
                calibre1 = "12",
                unidades = 100,
                precio = 30.0,
                fecha = "01/12/2026",
                tipo = "Plomo",
                peso = 32,
                marca = "Fiocchi",
                tienda = "Tienda",
                syncId = "6f1c2e0a-8f4b-4c1d-9a7e-2b3c4d5e6f70",
            )
    }
}
