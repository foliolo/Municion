package al.ahgitdevelopment.municion.ui.licencias

import al.ahgitdevelopment.municion.data.local.room.entities.Licencia
import al.ahgitdevelopment.municion.util.today
import al.ahgitdevelopment.municion.util.utcMillisToDdMmYyyy
import kotlin.test.Test
import kotlin.test.assertEquals

class LicenciaStatusTest {
    private fun licenciaExpiringIn(days: Int) = licencia(utcMillisToDdMmYyyy((today().toEpochDays() + days) * MILLIS_PER_DAY))

    private fun licencia(fechaCaducidad: String) =
        Licencia(tipo = 1, edad = 40, fechaExpedicion = "01/01/2020", fechaCaducidad = fechaCaducidad, numLicencia = "L-1")

    @Test
    fun `R3 AC5 a licence past its expiry date is expired`() {
        assertEquals(LicenciaStatus.Expired, licenciaExpiringIn(-1).status())
    }

    @Test
    fun `R3 a licence with an unreadable expiry date is expired, as today`() {
        assertEquals(LicenciaStatus.Expired, licencia("sin fecha").status())
    }

    @Test
    fun `R3 AC5 a licence expiring within 30 days says how many days are left`() {
        assertEquals(LicenciaStatus.ExpiresIn(0), licenciaExpiringIn(0).status())
        assertEquals(LicenciaStatus.ExpiresIn(1), licenciaExpiringIn(1).status())
        assertEquals(LicenciaStatus.ExpiresIn(30), licenciaExpiringIn(30).status())
    }

    @Test
    fun `R3 a licence expiring in more than 30 days is active`() {
        assertEquals(LicenciaStatus.Active, licenciaExpiringIn(31).status())
    }

    private companion object {
        const val MILLIS_PER_DAY = 86_400_000L
    }
}
