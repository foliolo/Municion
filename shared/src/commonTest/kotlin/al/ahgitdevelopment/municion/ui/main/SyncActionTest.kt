package al.ahgitdevelopment.municion.ui.main

import al.ahgitdevelopment.municion.ui.viewmodel.MainViewModel.SyncState
import kotlin.test.Test
import kotlin.test.assertEquals

class SyncActionTest {
    @Test
    fun `barra-sync-y-navegacion AC1 AC3 while a sync runs the bar shows its progress`() {
        assertEquals(SyncAction.PROGRESS, syncActionFor(SyncState.Syncing))
    }

    @Test
    fun `barra-sync-y-navegacion AC1 AC3 outside a sync the bar shows the button however the last one ended`() {
        listOf(
            SyncState.Idle,
            SyncState.Success(count = 4),
            SyncState.SuccessWithParseErrors(count = 4, parseErrorCount = 1),
            SyncState.PartialSuccess(count = 2),
            SyncState.Error(message = "network"),
        ).forEach { state -> assertEquals(SyncAction.BUTTON, syncActionFor(state), "$state") }
    }

    @Test
    fun `barra-sync-y-navegacion AC2 after a failed sync the button is there to sync again`() {
        assertEquals(SyncAction.BUTTON, syncActionFor(SyncState.Error(message = "Error de sincronización")))
    }
}
