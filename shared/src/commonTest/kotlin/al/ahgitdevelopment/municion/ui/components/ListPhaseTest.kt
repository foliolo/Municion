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

    @Test
    fun `barra-sync-y-navegacion AC6 an empty list while a sync runs is loading, not empty`() {
        assertEquals(ListPhase.LOADING, listPhaseOf(emptyList<String>(), isSyncing = true))
    }

    @Test
    fun `barra-sync-y-navegacion AC7 AC11 an empty list once the sync is over is empty`() {
        assertEquals(ListPhase.EMPTY, listPhaseOf(emptyList<String>(), isSyncing = false))
    }

    @Test
    fun `barra-sync-y-navegacion AC12 a list with items keeps showing them while a sync runs`() {
        assertEquals(ListPhase.CONTENT, listPhaseOf(listOf("licencia"), isSyncing = true))
    }
}
