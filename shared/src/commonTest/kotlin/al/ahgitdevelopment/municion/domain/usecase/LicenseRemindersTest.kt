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

    // Issue #89: the titles follow the device language, so they may change between two calls.
    private var deviceTitles = TITLES
    private val localisedReminders = LicenseReminders(calendar, crashReporter) { deviceTitles }

    @Test
    fun `#89 AC5 the reminder notes show the licence and the app marker on a line of their own`() =
        runTest {
            // Golden test (D7): changing this format orphans every reminder already in a calendar.
            reminders.schedule(licenciaS1)

            assertEquals(listOf("Licencia D: D-1\n[tuarmeria:s-1]"), calendar.events.map { it.notes }.distinct())
        }

    @Test
    fun `#89 AC1 editing a licence after a language change leaves only its new reminders`() =
        runTest {
            localisedReminders.schedule(licenciaS1)
            deviceTitles = ENGLISH_TITLES

            localisedReminders.schedule(renewedS1, previous = licenciaS1)

            assertEquals(
                listOf(
                    ReminderEvent(LocalDateTime(2032, 6, 15, 9, 0), EXPIRES_TODAY, "Licencia D: D-1\n[tuarmeria:s-1]"),
                    ReminderEvent(LocalDateTime(2032, 5, 16, 9, 0), EXPIRES_IN_A_MONTH, "Licencia D: D-1\n[tuarmeria:s-1]"),
                ),
                calendar.events,
            )
        }

    @Test
    fun `#89 AC1 deleting a licence after a language change removes its reminders`() =
        runTest {
            localisedReminders.schedule(licenciaS1)
            deviceTitles = ENGLISH_TITLES

            localisedReminders.cancel(licenciaS1)

            assertTrue(calendar.events.isEmpty())
        }

    @Test
    fun `#89 AC2 editing a licence removes the reminders an older version created in another language`() =
        runTest {
            calendar.events += legacyRemindersD
            deviceTitles = ENGLISH_TITLES

            localisedReminders.schedule(renewedS1, previous = licenciaS1)

            assertEquals(listOf(2032), calendar.events.map { it.start.year }.distinct())
        }

    @Test
    fun `#89 AC2 deleting a licence removes the reminders an older version created in another language`() =
        runTest {
            calendar.events += legacyRemindersD
            deviceTitles = ENGLISH_TITLES

            localisedReminders.cancel(licenciaS1)

            assertTrue(calendar.events.isEmpty())
        }

    @Test
    fun `#89 AC3 without calendar access editing and deleting leave the calendar as it was`() =
        runTest {
            val existing = remindersS1 + legacyRemindersD
            calendar.events += existing
            calendar.hasAccess = false
            deviceTitles = ENGLISH_TITLES

            localisedReminders.schedule(renewedS1, previous = licenciaS1)
            localisedReminders.cancel(renewedS1)

            assertEquals(existing, calendar.events)
        }

    @Test
    fun `#89 AC6 deleting a licence keeps the user's events and another licence's reminders on the same day`() =
        runTest {
            val other = licenciaD.copy(id = 2, nombre = "Licencia E", numLicencia = "E-2", syncId = "s-10")
            val userEvents =
                listOf(
                    ReminderEvent(LocalDateTime(2027, 6, 15, 9, 0), TODAY, "Revisar la escopeta"),
                    ReminderEvent(LocalDateTime(2027, 6, 15, 18, 0), "Renovar", "Licencia D: D-1 en la Guardia Civil"),
                )
            localisedReminders.schedule(other)
            calendar.events += userEvents
            val kept = calendar.events.toList()
            localisedReminders.schedule(licenciaS1)

            localisedReminders.cancel(licenciaS1)

            assertEquals(4, kept.size)
            assertEquals(kept, calendar.events)
        }

    @Test
    fun `#89 AC7 a licence with a syncId gets two 9am reminders titled in the device language`() =
        runTest {
            deviceTitles = ENGLISH_TITLES

            localisedReminders.schedule(licenciaS1)

            assertEquals(
                listOf(
                    LocalDateTime(2027, 6, 15, 9, 0) to EXPIRES_TODAY,
                    LocalDateTime(2027, 5, 16, 9, 0) to EXPIRES_IN_A_MONTH,
                ),
                calendar.events.map { it.start to it.title },
            )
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

        const val EXPIRES_TODAY = "Expires today"
        const val EXPIRES_IN_A_MONTH = "Expires in a month"
        val ENGLISH_TITLES = ReminderTitles(expiryDay = EXPIRES_TODAY, oneMonthBefore = EXPIRES_IN_A_MONTH)

        /** [licenciaD] with the syncId every saved licence has. */
        val licenciaS1 = licenciaD.copy(syncId = "s-1")
        val renewedS1 = licenciaS1.copy(fechaExpedicion = "15/06/2027", fechaCaducidad = "15/06/2032")

        /** Reminders of [licenciaS1] carrying its marker, titled in Spanish. */
        val remindersS1 =
            listOf(
                ReminderEvent(LocalDateTime(2027, 6, 15, 9, 0), TODAY, "Licencia D: D-1\n[tuarmeria:s-1]"),
                ReminderEvent(LocalDateTime(2027, 5, 16, 9, 0), ONE_MONTH, "Licencia D: D-1\n[tuarmeria:s-1]"),
            )

        /** Reminders that 4.1.0 created for [licenciaD], without marker and titled in Spanish. */
        val legacyRemindersD =
            listOf(
                ReminderEvent(LocalDateTime(2027, 6, 15, 9, 0), TODAY, "Licencia D: D-1"),
                ReminderEvent(LocalDateTime(2027, 5, 16, 9, 0), ONE_MONTH, "Licencia D: D-1"),
            )

        /** Reminders that versions before this fix created for type A licences. */
        val legacyTypeAReminders =
            listOf(
                ReminderEvent(LocalDateTime(3000, 12, 31, 9, 0), TODAY, "Licencia A: A-9"),
                ReminderEvent(LocalDateTime(3000, 12, 1, 9, 0), ONE_MONTH, "Licencia A: A-9"),
            )
    }
}
