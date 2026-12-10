package al.ahgitdevelopment.municion.ui.forms.licencia

import al.ahgitdevelopment.municion.data.local.room.entities.Licencia
import kotlin.test.Test
import kotlin.test.assertEquals

class LicenciaFormStateTest {
    @Test
    fun `#89 R2 editing a licence keeps its syncId through the form`() {
        val state = LicenciaFormState.fromLicencia(licencia)

        assertEquals(SYNC_ID, state.syncId)
        assertEquals(SYNC_ID, state.toLicencia().syncId)
    }

    @Test
    fun `#89 R2 a new licence gets a syncId before it is saved`() {
        val state = LicenciaFormState().withSyncId { SYNC_ID }

        assertEquals(SYNC_ID, state.syncId)
        assertEquals(SYNC_ID, state.toLicencia().syncId)
    }

    @Test
    fun `#89 R2 a licence that already has a syncId keeps it`() {
        val state = LicenciaFormState.fromLicencia(licencia).withSyncId { "never-used" }

        assertEquals(SYNC_ID, state.syncId)
    }

    private companion object {
        const val SYNC_ID = "0b7f3c2e-5a61-4d0e-9a3f-2c8e1b6d4f70"

        val licencia =
            Licencia(
                id = 7,
                tipo = 1,
                nombre = null,
                edad = 40,
                fechaExpedicion = "15/06/2022",
                fechaCaducidad = "15/06/2027",
                numLicencia = "D-1",
                syncId = SYNC_ID,
            )
    }
}
