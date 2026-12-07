package al.ahgitdevelopment.municion.domain.usecase

import al.ahgitdevelopment.municion.data.local.room.entities.Licencia
import al.ahgitdevelopment.municion.fakes.FakeCalendarManager
import al.ahgitdevelopment.municion.fakes.FakeCrashReporter
import al.ahgitdevelopment.municion.platform.ReminderEvent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LicenseRemindersTest {
    private val calendar = FakeCalendarManager()
    private val crashReporter = FakeCrashReporter()
    private val reminders = LicenseReminders(calendar, crashReporter) { TITLES }

    @Test
    fun `AC2 saving a licence creates two 9am events on the expiry day and 30 days before`() =
        runTest {
            reminders.schedule(licenciaD)

            assertEquals(
                listOf(
                    ReminderEvent(LocalDateTime(2027, 6, 15, 9, 0), TODAY, "Licencia D: D-1"),
                    ReminderEvent(LocalDateTime(2027, 5, 16, 9, 0), ONE_MONTH, "Licencia D: D-1"),
                ),
                calendar.events,
            )
        }

    @Test
    fun `AC2 an unnamed licence uses its type and number as event notes`() =
        runTest {
            reminders.schedule(licenciaD.copy(nombre = null, tipo = 3))

            assertEquals(setOf("Licencia Tipo 3: D-1"), calendar.events.map { it.notes }.toSet())
        }

    @Test
    fun `R1 deleting a licence removes both of its reminders`() =
        runTest {
            reminders.schedule(licenciaD)

            reminders.cancel(licenciaD)

            assertTrue(calendar.events.isEmpty())
        }

    @Test
    fun `AC19 without calendar access saving and deleting do not throw and write nothing`() =
        runTest {
            calendar.hasAccess = false

            reminders.schedule(licenciaD)
            reminders.cancel(licenciaD)

            assertTrue(calendar.events.isEmpty())
            assertTrue(crashReporter.recorded.isEmpty())
        }

    @Test
    fun `AC19 a failing calendar does not throw and the failure is recorded`() =
        runTest {
            calendar.failure = IllegalStateException("calendar store unavailable")

            reminders.schedule(licenciaD)
            reminders.cancel(licenciaD)

            assertEquals(2, crashReporter.recorded.size)
        }

    private companion object {
        const val TODAY = "Caduca hoy"
        const val ONE_MONTH = "Caduca en un mes"
        val TITLES = ReminderTitles(expiryDay = TODAY, oneMonthBefore = ONE_MONTH)

        val licenciaD =
            Licencia(
                tipo = 1,
                nombre = "Licencia D",
                edad = 40,
                fechaExpedicion = "15/06/2022",
                fechaCaducidad = "15/06/2027",
                numLicencia = "D-1",
            )
    }
}
