package al.ahgitdevelopment.municion.data.local.room.entities

import kotlin.test.Test
import kotlin.test.assertEquals

class TiradaOrderTest {
    private fun tirada(
        id: Int,
        fecha: String,
    ) = Tirada(id = id, descripcion = "Tirada $id", fecha = fecha)

    @Test
    fun `AC1 shooting records go from the most recent date to the oldest`() {
        // Text order of these dd/MM/yyyy dates is 20/11, 04/12, 03/11: the order users saw.
        val tiradas = listOf(tirada(1, "20/11/2025"), tirada(2, "04/12/2025"), tirada(3, "03/11/2025"))

        assertEquals(listOf(2, 1, 3), tiradas.newestFirst().map { it.id })
    }

    @Test
    fun `AC1 the year counts before the month and the day`() {
        val tiradas = listOf(tirada(1, "31/12/2024"), tirada(2, "01/01/2025"))

        assertEquals(listOf(2, 1), tiradas.newestFirst().map { it.id })
    }

    @Test
    fun `AC2 a record without a valid date goes last`() {
        val tiradas = listOf(tirada(1, ""), tirada(2, "15/03/2024"), tirada(3, "fecha rota"))

        assertEquals(2, tiradas.newestFirst().first().id)
    }

    @Test
    fun `AC3 on the same date the record created later goes first`() {
        val tiradas = listOf(tirada(4, "10/10/2025"), tirada(9, "10/10/2025"))

        assertEquals(listOf(9, 4), tiradas.newestFirst().map { it.id })
    }
}
