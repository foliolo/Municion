package al.ahgitdevelopment.municion.platform

import android.Manifest
import android.content.ContentResolver
import android.content.ContentUris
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
 * calendar, each with an alert at its start (like the iOS EKAlarm), and deletes the events of a
 * [ReminderMatch] within its day, using only WRITE_CALENDAR (a selection delete; querying would need
 * READ_CALENDAR). The provider drops an event's reminders with the event.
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
            val start = event.start.toEpochMillis(TimeZone.currentSystemDefault())
            val values =
                ContentValues().apply {
                    put(CalendarContract.Events.DTSTART, start)
                    put(CalendarContract.Events.DTEND, start + ONE_HOUR_MILLIS)
                    put(CalendarContract.Events.TITLE, event.title)
                    put(CalendarContract.Events.DESCRIPTION, event.notes)
                    put(CalendarContract.Events.CALENDAR_ID, PRIMARY_CALENDAR_ID)
                    put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.currentSystemDefault().id)
                    put(CalendarContract.Events.HAS_ALARM, 1)
                }
            val eventUri = context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values) ?: return@withContext
            // Without a reminder row the event sits silently unless the calendar has default alerts (#70).
            val reminder =
                ContentValues().apply {
                    reminderColumns(ContentUris.parseId(eventUri)).forEach { (column, value) -> put(column, value) }
                }
            context.contentResolver.insert(CalendarContract.Reminders.CONTENT_URI, reminder)
        }
    }

    override suspend fun deleteEvents(match: ReminderMatch) {
        withContext(Dispatchers.IO) {
            val delete = reminderDeleteSelection(match, TimeZone.currentSystemDefault())
            // One delete with a selection, never query + delete-by-id: the app only holds WRITE_CALENDAR
            // (what the permission card requests), and querying the provider needs READ_CALENDAR. The
            // query threw SecurityException, so editing a licence left the old events and created none.
            context.contentResolver.delete(CalendarContract.Events.CONTENT_URI, delete.selection, delete.args.toTypedArray())
        }
    }

    private companion object {
        const val ONE_HOUR_MILLIS = 60L * 60L * 1000L
        const val PRIMARY_CALENDAR_ID = 1L
    }
}

/** Columns of the reminder attached to each event: an alert at the event's start (offset 0). */
internal fun reminderColumns(eventId: Long): Map<String, Long> =
    mapOf(
        CalendarContract.Reminders.EVENT_ID to eventId,
        CalendarContract.Reminders.MINUTES to 0L,
        CalendarContract.Reminders.METHOD to CalendarContract.Reminders.METHOD_ALERT.toLong(),
    )

/** Selection and arguments of a provider delete, kept apart from the [ContentResolver] so they can be tested. */
internal data class ReminderDeleteSelection(
    val selection: String,
    val args: List<String>,
)

/**
 * The events that start on the day of [match] in [zone] (00:00 to 23:59:59) and that [match] identifies:
 * the SQL form of [ReminderMatch.matches]. SQLite's LIKE ignores ASCII case, which only widens the match to
 * the same licence's marker.
 */
internal fun reminderDeleteSelection(
    match: ReminderMatch,
    zone: TimeZone,
): ReminderDeleteSelection {
    val start = match.day.atTime(LocalTime(0, 0)).toEpochMillis(zone)
    val end = match.day.atTime(LocalTime(23, 59, 59)).toEpochMillis(zone)
    val window = "${CalendarContract.Events.DTSTART} >= ? AND ${CalendarContract.Events.DTSTART} <= ?"
    val description = CalendarContract.Events.DESCRIPTION
    return if (match.marker == null) {
        ReminderDeleteSelection(
            selection = "$window AND $description = ?",
            args = listOf(start.toString(), end.toString(), match.legacyNotes),
        )
    } else {
        ReminderDeleteSelection(
            selection = "$window AND ($description LIKE ? ESCAPE '\\' OR $description = ?)",
            args = listOf(start.toString(), end.toString(), "%${match.marker.escapeLike()}%", match.legacyNotes),
        )
    }
}

/** Makes LIKE's wildcards (`%`, `_`) and the escape character (a backslash) literal under `ESCAPE '\'`. */
private fun String.escapeLike(): String = replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")

@OptIn(ExperimentalTime::class)
private fun LocalDateTime.toEpochMillis(zone: TimeZone): Long = toInstant(zone).toEpochMilliseconds()
