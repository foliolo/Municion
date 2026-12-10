package al.ahgitdevelopment.municion.ui.forms.compra

import al.ahgitdevelopment.municion.data.local.room.entities.Compra
import al.ahgitdevelopment.municion.data.local.room.entities.Guia
import al.ahgitdevelopment.municion.data.sync.SyncIdGenerator
import al.ahgitdevelopment.municion.domain.usecase.AnnualQuota
import al.ahgitdevelopment.municion.resources.Res
import al.ahgitdevelopment.municion.resources.purchase_guia_missing
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CompraFormStateTest {
    @Test
    fun `AC17 a shooting-range purchase never exceeds the quota`() {
        val state =
            CompraFormState
                .fromGuia(
                    guia,
                    fecha = "07/12/2026",
                    quotaPeriod = PERIOD_2026,
                ).copy(tienda = CAMPO_DE_TIRO, unidades = "500")

        assertTrue(state.isCompraCampoTiro)
        assertFalse(state.excedeCupo)
    }

    @Test
    fun `AC17 editing a shooting-range purchase does not give back its units to the quota`() {
        val rangePurchase = compra.copy(tienda = CAMPO_DE_TIRO, unidades = 50)

        val state = CompraFormState.fromCompra(rangePurchase, guia, PERIOD_2026)

        assertEquals(guia.disponible(), state.cupoDisponible)
    }

    @Test
    fun `AC17 a store purchase above the available quota exceeds it`() {
        val state = CompraFormState.fromGuia(guia, fecha = "07/12/2026", quotaPeriod = PERIOD_2026).copy(tienda = TIENDA, unidades = "500")

        assertTrue(state.excedeCupo)
    }

    @Test
    fun `AC8 a new purchase defaults its place to the first option`() {
        val state = CompraFormState.fromGuia(guia, fecha = "07/12/2026", quotaPeriod = PERIOD_2026).withDefaultTienda(LUGARES)

        assertEquals(TIENDA, state.tienda)
        assertEquals(TIENDA, state.toCompra().tienda)
    }

    @Test
    fun `AC9 an old purchase without place is shown and saved as the first option`() {
        val state = CompraFormState.fromCompra(compra.copy(tienda = null), guia, PERIOD_2026).withDefaultTienda(LUGARES)

        assertEquals(TIENDA, state.tienda)
        assertEquals(TIENDA, state.toCompra().tienda)
    }

    @Test
    fun `AC9 a purchase keeps the place it already has`() {
        val state = CompraFormState.fromCompra(compra.copy(tienda = CAMPO_DE_TIRO), guia, PERIOD_2026).withDefaultTienda(LUGARES)

        assertEquals(CAMPO_DE_TIRO, state.tienda)
    }

    // compra-guia-link tests carry the slug: the AC8/AC9/AC17 tests above belong to appstore-resubmission.

    @Test
    fun `compra-guia-link AC1 editing a purchase with its guia fills the fields and the quota`() {
        val state = CompraFormState.fromCompra(compra, guia, PERIOD_2026)

        assertFalse(state.guiaMissing)
        assertEquals("Fiocchi", state.marca)
        assertEquals("100", state.unidades)
        assertEquals(guia.disponible() + compra.unidades, state.cupoDisponible)
        assertEquals(guia.cupo, state.cupoTotal)
        assertNull(state.saveBlocker)
    }

    @Test
    fun `compra-guia-link AC6 a purchase whose guia is missing still shows its data and flags the guia`() {
        val state = CompraFormState.fromCompra(compra, guia = null, quotaPeriod = PERIOD_2026)

        assertTrue(state.guiaMissing)
        assertTrue(state.isEditing)
        assertEquals(compra.id, state.compraId)
        assertEquals("12", state.calibre1)
        assertEquals("Fiocchi", state.marca)
        assertEquals("Plomo", state.tipo)
        assertEquals("32", state.peso)
        assertEquals("100", state.unidades)
        assertEquals("01/12/2026", state.fecha)
        assertEquals(TIENDA, state.tienda)
    }

    @Test
    fun `compra-guia-link AC7 a purchase whose guia is missing cannot be saved`() {
        val state = CompraFormState.fromCompra(compra, guia = null, quotaPeriod = PERIOD_2026)

        assertEquals(Res.string.purchase_guia_missing, state.saveBlocker)
    }

    @Test
    fun `compra-guia-link AC8 an edited legacy purchase is saved with a stable link to its guia`() {
        val legacyGuia = guia.copy(id = 1, syncId = SyncIdGenerator.deterministicSyncId("Guia", 6))
        val legacyCompra =
            compra.copy(idPosGuia = 6, guiaSyncId = null, syncId = SyncIdGenerator.deterministicSyncId("Compra", 3))

        val saved = CompraFormState.fromCompra(legacyCompra, legacyGuia, PERIOD_2026).copy(unidades = "120").toCompra()

        assertEquals(legacyGuia.syncId, saved.guiaSyncId)
        assertEquals(120, saved.unidades)
    }

    @Test
    fun `cupo-anual-y-orden AC8 a store purchase dated in another year never exceeds this year's quota`() {
        val state =
            CompraFormState
                .fromGuia(guia, fecha = "07/12/2026", quotaPeriod = PERIOD_2026)
                .copy(tienda = TIENDA, unidades = "500", fecha = "20/11/2025")

        assertFalse(state.excedeCupo)
    }

    @Test
    fun `cupo-anual-y-orden AC8 editing a store purchase of another year does not give back its units`() {
        val state = CompraFormState.fromCompra(compra.copy(fecha = "20/11/2025"), guia, PERIOD_2026)

        assertEquals(guia.disponible(), state.cupoDisponible)
    }

    private companion object {
        val PERIOD_2026 = AnnualQuota.quotaPeriodOf(LocalDate(2026, 12, 10))
        const val TIENDA = "Tienda"
        const val CAMPO_DE_TIRO = "Campo de tiro"
        val LUGARES = listOf(TIENDA, CAMPO_DE_TIRO)

        val guia =
            Guia(
                id = 7,
                tipoLicencia = 1,
                marca = "Beretta",
                modelo = "686",
                apodo = "Escopeta",
                tipoArma = 0,
                calibre1 = "12",
                numGuia = "G-1",
                numArma = "A-1",
                cupo = 1000,
                gastado = 600,
            )

        val compra =
            Compra(
                id = 3,
                idPosGuia = guia.id,
                calibre1 = "12",
                unidades = 100,
                precio = 30.0,
                fecha = "01/12/2026",
                tipo = "Plomo",
                peso = 32,
                marca = "Fiocchi",
                tienda = TIENDA,
            )
    }
}
