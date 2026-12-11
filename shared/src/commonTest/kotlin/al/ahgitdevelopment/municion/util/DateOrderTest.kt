package al.ahgitdevelopment.municion.util

import al.ahgitdevelopment.municion.data.local.room.entities.Tirada
import al.ahgitdevelopment.municion.data.local.room.entities.newestFirst
import kotlin.test.Test
import kotlin.test.assertEquals

class DateOrderTest {
    @Test
    fun `cupo-anual-y-orden AC17 shooting records keep their order`() {
        val tiradas =
            listOf(
                Tirada(id = 1, descripcion = "a", fecha = "20/11/2025"),
                Tirada(id = 2, descripcion = "b", fecha = "fecha rota"),
                Tirada(id = 3, descripcion = "c", fecha = "04/12/2025"),
                Tirada(id = 4, descripcion = "d", fecha = "20/11/2025"),
            )

        assertEquals(listOf(3, 4, 1, 2), tiradas.newestFirst().map { it.id })
    }
}
