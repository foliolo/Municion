package al.ahgitdevelopment.municion.data.local.room.entities

import kotlin.test.Test
import kotlin.test.assertEquals

class CompraOrderTest {
    private fun compra(
        id: Int,
        fecha: String,
    ) = Compra(
        id = id,
        idPosGuia = 6,
        calibre1 = "12",
        unidades = 100,
        precio = 30.0,
        fecha = fecha,
        tipo = "Plomo",
        peso = 32,
        marca = "Fiocchi",
    )

    @Test
    fun `cupo-anual-y-orden AC10 purchases go from the most recent date to the oldest`() {
        // Text order of these dd/MM/yyyy dates is 20/11, 04/12, 03/11: the order users saw.
        val compras = listOf(compra(1, "20/11/2025"), compra(2, "04/12/2025"), compra(3, "03/11/2025"), compra(4, "31/12/2024"))

        assertEquals(listOf(2, 1, 3, 4), compras.newestFirst().map { it.id })
    }

    @Test
    fun `cupo-anual-y-orden AC12 a purchase with an invalid date goes last`() {
        val compras = listOf(compra(1, "2025-11-20"), compra(2, "15/03/2024"), compra(3, ""), compra(4, "01/01/2026"))

        assertEquals(listOf(4, 2), compras.newestFirst().take(2).map { it.id })
    }

    @Test
    fun `cupo-anual-y-orden AC13 on the same date the purchase created later goes first`() {
        val compras = listOf(compra(4, "10/10/2025"), compra(9, "10/10/2025"), compra(6, "10/10/2025"))

        assertEquals(listOf(9, 6, 4), compras.newestFirst().map { it.id })
    }
}
