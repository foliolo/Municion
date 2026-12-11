package al.ahgitdevelopment.municion.platform

import android.provider.CalendarContract.Reminders
import kotlin.test.Test
import kotlin.test.assertEquals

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
}
