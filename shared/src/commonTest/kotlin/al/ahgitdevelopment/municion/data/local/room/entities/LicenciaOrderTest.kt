package al.ahgitdevelopment.municion.data.local.room.entities

import kotlin.test.Test
import kotlin.test.assertEquals

class LicenciaOrderTest {
    private fun licencia(
        id: Int,
        fechaCaducidad: String,
    ) = Licencia(
        id = id,
        tipo = 1,
        edad = 40,
        fechaExpedicion = "01/01/2020",
        fechaCaducidad = fechaCaducidad,
        numLicencia = "L-$id",
    )

    @Test
    fun `cupo-anual-y-orden AC11 licences go from the nearest expiry to the furthest and the ones that never expire last`() {
        // Text order of these dd/MM/yyyy dates is 03/11, 04/12, 20/11, 31/12/3000: not the expiry order.
        val licencias =
            listOf(
                licencia(1, Licencia.NO_EXPIRY_DATE),
                licencia(2, "20/11/2027"),
                licencia(3, "04/12/2026"),
                licencia(4, "03/11/2028"),
            )

        assertEquals(listOf(3, 2, 4, 1), licencias.soonestExpiryFirst().map { it.id })
    }

    @Test
    fun `cupo-anual-y-orden AC12 a licence with an invalid date goes last, behind the ones that never expire`() {
        val licencias = listOf(licencia(1, "sin fecha"), licencia(2, Licencia.NO_EXPIRY_DATE), licencia(3, "01/06/2027"))

        assertEquals(listOf(3, 2, 1), licencias.soonestExpiryFirst().map { it.id })
    }

    @Test
    fun `cupo-anual-y-orden AC13 on the same expiry the licence created earlier goes first`() {
        val licencias = listOf(licencia(9, "10/10/2027"), licencia(4, "10/10/2027"), licencia(6, "10/10/2027"))

        assertEquals(listOf(4, 6, 9), licencias.soonestExpiryFirst().map { it.id })
    }
}
