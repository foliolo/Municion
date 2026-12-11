package al.ahgitdevelopment.municion.domain.usecase

import al.ahgitdevelopment.municion.data.local.room.entities.Compra
import al.ahgitdevelopment.municion.data.local.room.entities.Guia
import al.ahgitdevelopment.municion.data.sync.SyncIdGenerator
import al.ahgitdevelopment.municion.domain.usecase.AnnualQuota.quotaPeriodOf
import al.ahgitdevelopment.municion.domain.usecase.AnnualQuota.refreshedRow
import al.ahgitdevelopment.municion.domain.usecase.AnnualQuota.resolve
import al.ahgitdevelopment.municion.domain.usecase.AnnualQuota.resolveAll
import al.ahgitdevelopment.municion.domain.usecase.AnnualQuota.unitsCounted
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AnnualQuotaTest {
    // T4: the period and the change of year.

    @Test
    fun `cupo-anual-y-orden AC1 the quota period is the calendar year of today`() {
        val period = quotaPeriodOf(LocalDate(2026, 6, 15))

        assertTrue(LocalDate(2026, 1, 1) in period)
        assertTrue(LocalDate(2026, 12, 31) in period)
        assertFalse(LocalDate(2025, 12, 31) in period)
        assertFalse(LocalDate(2027, 1, 1) in period)
    }

    @Test
    fun `cupo-anual-y-orden AC1 store purchases of past years do not count`() {
        val guia = guia(ajusteAnio = 2026)
        val compras = listOf(compra(1, 300, "15/03/2025"), compra(2, 100, "01/12/2026"))

        val resolved = resolve(guia, compras, TODAY)

        assertEquals(100, resolved.gastado)
        assertEquals(900, resolved.disponible())
    }

    @Test
    fun `cupo-anual-y-orden AC2 on any day of a new year only that year counts`() {
        val compras = listOf(compra(1, 100, "01/12/2026"))

        assertEquals(0, resolve(guia(gastado = 150, ajusteGastado = 50, ajusteAnio = 2026), compras, JAN_2027).gastado)
        assertEquals(0, resolve(guia(gastado = 600), compras, JAN_2027).gastado)
        assertEquals(0, resolve(guia(gastado = 600), compras, LocalDate(2027, 1, 1)).gastado)
    }

    // T5: which purchases count.

    @Test
    fun `cupo-anual-y-orden AC1 AC8 AC15 only live store purchases dated in the period count`() {
        val period = quotaPeriodOf(TODAY)

        assertEquals(100, unitsCounted(compra(1, 100, "01/12/2026"), period))
        assertEquals(0, unitsCounted(compra(1, 100, "31/12/2025"), period), "another year")
        assertEquals(0, unitsCounted(compra(1, 100, "2026-12-01"), period), "invalid date")
        assertEquals(0, unitsCounted(compra(1, 100, ""), period), "no date")
        assertEquals(0, unitsCounted(compra(1, 100, "01/12/2026").copy(tienda = "Campo de tiro"), period), "range")
        assertEquals(0, unitsCounted(compra(1, 100, "01/12/2026").copy(deleted = true), period), "deleted")
    }

    // T6: same data, same number on every device.

    @Test
    fun `cupo-anual-y-orden AC3 the mirror does not change the effective spent ammunition`() {
        val compras = listOf(compra(1, 100, "01/12/2026"))

        val one = resolve(guia(gastado = 999, ajusteGastado = 50, ajusteAnio = 2026), compras, TODAY)
        val other = resolve(guia(gastado = 10, ajusteGastado = 50, ajusteAnio = 2026), compras, TODAY)

        assertEquals(150, one.gastado)
        assertEquals(one, other)
    }

    @Test
    fun `cupo-anual-y-orden AC3 resolveAll counts each purchase for the guia it links to`() {
        val migratedGuia = guia(ajusteAnio = 2026).copy(id = 7, syncId = SyncIdGenerator.deterministicSyncId("Guia", 7))
        val linked = compra(1, 100, "01/12/2026")
        // Legacy purchase: deterministic syncId and no guiaSyncId, linked through its legacy guía id.
        val legacy =
            compra(2, 40, "02/12/2026").copy(
                idPosGuia = 7,
                guiaSyncId = null,
                syncId = SyncIdGenerator.deterministicSyncId("Compra", 2),
            )
        val unlinked = compra(3, 500, "03/12/2026").copy(guiaSyncId = null)

        val resolved = resolveAll(listOf(guia(ajusteAnio = 2026), migratedGuia), listOf(linked, legacy, unlinked), TODAY)

        assertEquals(listOf(100, 40), resolved.map { it.gastado })
    }

    // T7: a guía saved by a client ≤ 4.1 keeps what it showed.

    @Test
    fun `cupo-anual-y-orden AC4 a legacy guia shows its counter in 2026 and only new purchases from 2027`() {
        val compras = listOf(compra(1, 300, "10/05/2025"), compra(2, 400, "10/05/2026"))

        val in2026 = resolve(guia(gastado = 600), compras, TODAY)
        val in2027 = resolve(guia(gastado = 600), compras + compra(3, 50, "02/01/2027"), JAN_2027)

        assertEquals(600, in2026.gastado)
        assertEquals(200, in2026.ajusteGastado)
        assertEquals(2026, in2026.ajusteAnio)
        assertEquals(50, in2027.gastado)
        assertEquals(0, in2027.ajusteGastado)
        assertEquals(2027, in2027.ajusteAnio)
    }

    @Test
    fun `cupo-anual-y-orden AC4 a legacy guia shows its 2026 purchases when they add up to more`() {
        val resolved = resolve(guia(gastado = 300), listOf(compra(1, 400, "10/05/2026")), TODAY)

        assertEquals(400, resolved.gastado)
        assertEquals(0, resolved.ajusteGastado)
    }

    // T8: the adjustment belongs to its year.

    @Test
    fun `cupo-anual-y-orden AC5 an adjustment counts in its year and not in the next`() {
        val guia = guia(gastado = 300, ajusteGastado = 200, ajusteAnio = 2026)
        val compras = listOf(compra(1, 100, "01/12/2026"), compra(2, 30, "05/01/2027"))

        assertEquals(300, resolve(guia, compras, TODAY).gastado)
        assertEquals(30, resolve(guia, compras, JAN_2027).gastado)
    }

    // T9: the row written after a purchase changes.

    @Test
    fun `cupo-anual-y-orden AC9 the refreshed row mirrors the effective spent and keeps the resolved adjustment`() {
        val stored = guia(gastado = 600)
        val before = listOf(compra(1, 100, "01/12/2026"))
        val resolvedBefore = resolve(stored, before, TODAY)

        val row = assertNotNull(refreshedRow(stored, resolvedBefore, before + compra(2, 50, "09/12/2026"), TODAY))

        assertEquals(650, row.gastado)
        assertEquals(500, row.ajusteGastado)
        assertEquals(2026, row.ajusteAnio)
        assertEquals(stored.syncId, row.syncId)
    }

    @Test
    fun `cupo-anual-y-orden AC15 nothing is written when the spent ammunition does not change`() {
        val stored = guia(gastado = 600, ajusteGastado = 500, ajusteAnio = 2026)
        val before = listOf(compra(1, 100, "01/12/2026"))
        val withRange = before + compra(2, 300, "09/12/2026").copy(tienda = "Campo de tiro")

        assertNull(refreshedRow(stored, resolve(stored, before, TODAY), withRange, TODAY))
    }

    private companion object {
        val TODAY = LocalDate(2026, 12, 10)
        val JAN_2027 = LocalDate(2027, 1, 15)
        const val GUIA_SYNC_ID = "3b9d0c55-2a1e-4f7b-9c3d-5e6f7a8b9c0d"
        const val FIXED_UPDATED_AT = 1_700_000_000_000L

        fun guia(
            gastado: Int = 0,
            ajusteGastado: Int = 0,
            ajusteAnio: Int? = null,
        ) = Guia(
            id = 6,
            tipoLicencia = 1,
            marca = "Beretta",
            modelo = "686",
            apodo = "Escopeta",
            tipoArma = 0,
            calibre1 = "12",
            numGuia = "G-6",
            numArma = "A-6",
            cupo = 1000,
            gastado = gastado,
            ajusteGastado = ajusteGastado,
            ajusteAnio = ajusteAnio,
            syncId = GUIA_SYNC_ID,
            // Fixed: the entity defaults to the wall clock, and equality checks would flake across a millisecond.
            updatedAt = FIXED_UPDATED_AT,
        )

        fun compra(
            id: Int,
            unidades: Int,
            fecha: String,
        ) = Compra(
            id = id,
            idPosGuia = 6,
            guiaSyncId = GUIA_SYNC_ID,
            calibre1 = "12",
            unidades = unidades,
            precio = 30.0,
            fecha = fecha,
            tipo = "Plomo",
            peso = 32,
            marca = "Fiocchi",
            tienda = "Tienda",
            syncId = "compra-$id",
        )
    }
}
