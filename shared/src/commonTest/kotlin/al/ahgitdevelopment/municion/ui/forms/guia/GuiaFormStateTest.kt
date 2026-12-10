package al.ahgitdevelopment.municion.ui.forms.guia

import al.ahgitdevelopment.municion.data.local.room.entities.Compra
import al.ahgitdevelopment.municion.data.local.room.entities.Guia
import al.ahgitdevelopment.municion.domain.usecase.AnnualQuota
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GuiaFormStateTest {
    // A guía from 4.1 (counter 600) with a store purchase of 100 this year: 600 spent, 100 of them purchases.
    private val resolved = AnnualQuota.resolve(legacyGuia, listOf(compra), TODAY)

    @Test
    fun `cupo-anual-y-orden AC5 AC9 the spent ammunition entered is saved as this year's adjustment and mirrored`() {
        val state = GuiaFormState.fromGuia(resolved)

        assertEquals("600", state.gastado)
        assertEquals(100, state.comprasGastado)

        val saved = state.copy(gastado = "250").toGuia()

        assertEquals(150, saved.ajusteGastado)
        assertEquals(2026, saved.ajusteAnio)
        assertEquals(250, saved.gastado)
        assertEquals(250, AnnualQuota.resolve(saved, listOf(compra), TODAY).gastado)
    }

    @Test
    fun `cupo-anual-y-orden AC5 a new guia starts this year with no adjustment`() {
        val saved = GuiaFormState(tipoLicencia = 1, cupo = "1000", ajusteAnio = 2026).toGuia()

        assertEquals(0, saved.ajusteGastado)
        assertEquals(2026, saved.ajusteAnio)
        assertEquals(0, saved.gastado)
    }

    @Test
    fun `cupo-anual-y-orden AC7 a spent ammunition below this year's purchases is an error with their sum`() {
        val state = GuiaFormState.fromGuia(resolved).copy(gastado = "50").withGastadoChecked()

        assertEquals(100, state.gastadoError)
    }

    @Test
    fun `cupo-anual-y-orden AC7 this year's purchases alone are a valid spent ammunition`() {
        val state = GuiaFormState.fromGuia(resolved).copy(gastado = "100").withGastadoChecked()

        assertNull(state.gastadoError)
    }

    private companion object {
        val TODAY = LocalDate(2026, 12, 10)
        const val GUIA_SYNC_ID = "3b9d0c55-2a1e-4f7b-9c3d-5e6f7a8b9c0d"

        val legacyGuia =
            Guia(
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
                gastado = 600,
                syncId = GUIA_SYNC_ID,
            )

        val compra =
            Compra(
                id = 3,
                idPosGuia = 6,
                guiaSyncId = GUIA_SYNC_ID,
                calibre1 = "12",
                unidades = 100,
                precio = 30.0,
                fecha = "01/12/2026",
                tipo = "Plomo",
                peso = 32,
                marca = "Fiocchi",
                tienda = "Tienda",
                syncId = "compra-3",
            )
    }
}
