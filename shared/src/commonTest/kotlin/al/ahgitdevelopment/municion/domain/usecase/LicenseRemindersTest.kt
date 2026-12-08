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

    @Test
    fun `AC5 a type A licence never creates reminders`() =
        runTest {
            reminders.schedule(licenciaA)

            assertTrue(calendar.events.isEmpty())
        }

    @Test
    fun `AC5 saving a type A licence does not ask for calendar access`() =
        runTest {
            reminders.schedule(licenciaA)

            assertEquals(0, calendar.accessRequests)
        }

    @Test
    fun `AC5 deleting a licence does not ask for calendar access`() =
        runTest {
            reminders.cancel(licenciaD)

            assertEquals(0, calendar.accessRequests)
        }

    @Test
    fun `AC5 editing a licence into type A does not ask for calendar access`() =
        runTest {
            reminders.schedule(licenciaA, previous = licenciaD)

            assertEquals(0, calendar.accessRequests)
        }

    @Test
    fun `AC4 deleting a licence with access already granted still removes its reminders`() =
        runTest {
            reminders.schedule(licenciaD)
            val requestsAfterSave = calendar.accessRequests

            reminders.cancel(licenciaD)

            assertTrue(calendar.events.isEmpty())
            assertEquals(requestsAfterSave, calendar.accessRequests)
        }

    @Test
    fun `AC5 a licence without expiry date creates no reminders`() =
        runTest {
            reminders.schedule(licenciaD.copy(fechaCaducidad = ""))

            assertTrue(calendar.events.isEmpty())
        }

    @Test
    fun `AC4 editing a licence leaves only the reminders of the new expiry`() =
        runTest {
            reminders.schedule(licenciaD)
            val renewed = licenciaD.copy(fechaExpedicion = "15/06/2027", fechaCaducidad = "15/06/2032")

            reminders.schedule(renewed, previous = licenciaD)

            assertEquals(
                listOf(
                    ReminderEvent(LocalDateTime(2032, 6, 15, 9, 0), TODAY, "Licencia D: D-1"),
                    ReminderEvent(LocalDateTime(2032, 5, 16, 9, 0), ONE_MONTH, "Licencia D: D-1"),
                ),
                calendar.events,
            )
        }

    @Test
    fun `AC4 editing a type A licence removes the year 3000 reminders older versions created`() =
        runTest {
            calendar.events += legacyTypeAReminders
            val retyped = licenciaA.copy(tipo = 1, fechaCaducidad = "15/06/2031")

            reminders.schedule(retyped, previous = licenciaA)

            assertEquals(listOf(2031), calendar.events.map { it.start.year }.distinct())
        }

    @Test
    fun `AC7 deleting a type A licence removes the year 3000 reminders older versions created`() =
        runTest {
            calendar.events += legacyTypeAReminders

            reminders.cancel(licenciaA)

            assertTrue(calendar.events.isEmpty())
        }

    @Test
    fun `AC7 deleting a licence keeps the reminders of another licence with the same expiry`() =
        runTest {
            val other = licenciaD.copy(id = 2, nombre = "Licencia E", numLicencia = "E-2")
            reminders.schedule(licenciaD)
            reminders.schedule(other)

            reminders.cancel(licenciaD)

            assertEquals(listOf("Licencia E: E-2", "Licencia E: E-2"), calendar.events.map { it.notes })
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

        val licenciaA =
            Licencia(
                tipo = 0,
                nombre = "Licencia A",
                edad = 40,
                fechaExpedicion = "01/02/2020",
                fechaCaducidad = "31/12/3000",
                numLicencia = "A-9",
            )

        /** Reminders that versions before this fix created for type A licences. */
        val legacyTypeAReminders =
            listOf(
                ReminderEvent(LocalDateTime(3000, 12, 31, 9, 0), TODAY, "Licencia A: A-9"),
                ReminderEvent(LocalDateTime(3000, 12, 1, 9, 0), ONE_MONTH, "Licencia A: A-9"),
            )
    }
}
