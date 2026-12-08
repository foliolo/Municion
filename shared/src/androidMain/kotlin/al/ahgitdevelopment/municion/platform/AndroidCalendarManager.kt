package al.ahgitdevelopment.municion.platform

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import kotlin.time.ExperimentalTime

/**
 * Android [CalendarManager] backed by [CalendarContract]: inserts one-hour events in the primary
 * calendar and deletes them by matching title and description within the event's day, using only
 * WRITE_CALENDAR (a selection delete; querying would need READ_CALENDAR).
 */
class AndroidCalendarManager(
    private val context: Context,
) : CalendarManager {
    override suspend fun ensureAccess(): Boolean = hasAccess()

    // Android never prompts from here: the runtime grant is requested by the permission card.
    override suspend fun hasAccess(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

    override suspend fun insertEvent(event: ReminderEvent) {
        withContext(Dispatchers.IO) {
            val start = event.start.toEpochMillis()
            val values =
                ContentValues().apply {
                    put(CalendarContract.Events.DTSTART, start)
                    put(CalendarContract.Events.DTEND, start + ONE_HOUR_MILLIS)
                    put(CalendarContract.Events.TITLE, event.title)
                    put(CalendarContract.Events.DESCRIPTION, event.notes)
                    put(CalendarContract.Events.CALENDAR_ID, PRIMARY_CALENDAR_ID)
                    put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.currentSystemDefault().id)
                }
            context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
        }
    }

    override suspend fun deleteEvents(event: ReminderEvent) {
        withContext(Dispatchers.IO) {
            val day = event.start.date
            val start = day.atTime(LocalTime(0, 0)).toEpochMillis()
            val end = day.atTime(LocalTime(23, 59, 59)).toEpochMillis()
            val selection =
                "${CalendarContract.Events.DTSTART} >= ? AND ${CalendarContract.Events.DTSTART} <= ? AND " +
                    "${CalendarContract.Events.TITLE} = ? AND ${CalendarContract.Events.DESCRIPTION} = ?"
            val args = arrayOf(start.toString(), end.toString(), event.title, event.notes)
            // One delete with a selection, never query + delete-by-id: the app only holds WRITE_CALENDAR
            // (what the permission card requests), and querying the provider needs READ_CALENDAR. The
            // query threw SecurityException, so editing a licence left the old events and created none.
            context.contentResolver.delete(CalendarContract.Events.CONTENT_URI, selection, args)
        }
    }

    @OptIn(ExperimentalTime::class)
    private fun LocalDateTime.toEpochMillis(): Long = toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds()

    private companion object {
        const val ONE_HOUR_MILLIS = 60L * 60L * 1000L
        const val PRIMARY_CALENDAR_ID = 1L
    }
}
