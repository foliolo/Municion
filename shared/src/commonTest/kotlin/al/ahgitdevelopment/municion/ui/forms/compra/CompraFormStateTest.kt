package al.ahgitdevelopment.municion.ui.forms.compra

import al.ahgitdevelopment.municion.data.local.room.entities.Compra
import al.ahgitdevelopment.municion.data.local.room.entities.Guia
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CompraFormStateTest {
    @Test
    fun `AC17 a shooting-range purchase never exceeds the quota`() {
        val state = CompraFormState.fromGuia(guia, fecha = "07/12/2026").copy(tienda = CAMPO_DE_TIRO, unidades = "500")

        assertTrue(state.isCompraCampoTiro)
        assertFalse(state.excedeCupo)
    }

    @Test
    fun `AC17 editing a shooting-range purchase does not give back its units to the quota`() {
        val rangePurchase = compra.copy(tienda = CAMPO_DE_TIRO, unidades = 50)

        val state = CompraFormState.fromCompra(rangePurchase, guia)

        assertEquals(guia.disponible(), state.cupoDisponible)
    }

    @Test
    fun `AC17 a store purchase above the available quota exceeds it`() {
        val state = CompraFormState.fromGuia(guia, fecha = "07/12/2026").copy(tienda = TIENDA, unidades = "500")

        assertTrue(state.excedeCupo)
    }

    private companion object {
        const val TIENDA = "Tienda"
        const val CAMPO_DE_TIRO = "Campo de tiro"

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
