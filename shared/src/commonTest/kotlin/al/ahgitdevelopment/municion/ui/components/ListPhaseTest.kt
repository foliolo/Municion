package al.ahgitdevelopment.municion.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals

class ListPhaseTest {
    @Test
    fun `AC11 a list without data from the database yet is loading, not empty`() {
        assertEquals(ListPhase.LOADING, listPhaseOf(null))
    }

    @Test
    fun `AC11 a loaded list without items is empty`() {
        assertEquals(ListPhase.EMPTY, listPhaseOf(emptyList<String>()))
    }

    @Test
    fun `AC11 a loaded list with items shows them`() {
        assertEquals(ListPhase.CONTENT, listPhaseOf(listOf("licencia")))
    }
}
