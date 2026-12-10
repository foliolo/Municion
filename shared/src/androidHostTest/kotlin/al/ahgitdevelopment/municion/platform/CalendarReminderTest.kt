package al.ahgitdevelopment.municion.platform

import android.provider.CalendarContract.Events
import android.provider.CalendarContract.Reminders
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Issue #70: Android expiry events must carry an alert, like iOS (EKAlarm with offset 0).
class CalendarReminderTest {
    @Test
    fun `#70 AC1 the reminder is an alert at the event start`() {
        val columns = reminderColumns(eventId = 42L)

        assertEquals(
            mapOf(
                Reminders.EVENT_ID to 42L,
                Reminders.MINUTES to 0L,
                Reminders.METHOD to Reminders.METHOD_ALERT.toLong(),
            ),
            columns,
        )
    }

    @Test
    fun `#89 R1 the delete selection covers the reminder day from 00 00 to 23 59 59 in the given zone`() {
        val delete = reminderDeleteSelection(matchOn(LocalDate(2027, 6, 15)), MADRID)

        assertTrue(delete.selection.startsWith("${Events.DTSTART} >= ? AND ${Events.DTSTART} <= ? AND "))
        // 2027-06-15 00:00:00 and 23:59:59 in Madrid (UTC+2 in summer).
        assertEquals(listOf("1813010400000", "1813096799000"), delete.args.take(2))
    }

    @Test
    fun `#89 AC4 with a marker the delete selection matches the marker anywhere or the exact old notes`() {
        val delete = reminderDeleteSelection(matchOn(LocalDate(2027, 6, 15)), MADRID)

        assertEquals(
            ReminderDeleteSelection(
                selection =
                    "${Events.DTSTART} >= ? AND ${Events.DTSTART} <= ? AND " +
                        "(${Events.DESCRIPTION} LIKE ? ESCAPE '\\' OR ${Events.DESCRIPTION} = ?)",
                args = listOf("1813010400000", "1813096799000", "%[tuarmeria:s-1]%", "Licencia D: D-1"),
            ),
            delete,
        )
    }

    @Test
    fun `#89 AC4 without a marker the delete selection matches only the exact old notes`() {
        val match = ReminderMatch(LocalDate(2027, 6, 15), marker = null, legacyNotes = "Licencia D: D-1")

        val delete = reminderDeleteSelection(match, MADRID)

        assertEquals(
            ReminderDeleteSelection(
                selection = "${Events.DTSTART} >= ? AND ${Events.DTSTART} <= ? AND ${Events.DESCRIPTION} = ?",
                args = listOf("1813010400000", "1813096799000", "Licencia D: D-1"),
            ),
            delete,
        )
    }

    @Test
    fun `#89 AC4 the LIKE argument escapes percent, underscore and backslash with a backslash`() {
        val match = ReminderMatch(LocalDate(2027, 6, 15), marker = """[t%a_b\c]""", legacyNotes = "Licencia D: D-1")

        val delete = reminderDeleteSelection(match, MADRID)

        assertEquals("""%[t\%a\_b\\c]%""", delete.args[2])
    }

    private companion object {
        val MADRID = TimeZone.of("Europe/Madrid")

        fun matchOn(day: LocalDate) = ReminderMatch(day, marker = "[tuarmeria:s-1]", legacyNotes = "Licencia D: D-1")
    }
}
