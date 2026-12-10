package al.ahgitdevelopment.municion.platform

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

/** A one-hour reminder in the device calendar, starting at [start] in the device time zone. */
data class ReminderEvent(
    val start: LocalDateTime,
    val title: String,
    val notes: String,
)

/** Identifies the reminders to delete: events on [day] whose title and notes are exactly [title] and [notes]. */
data class ReminderMatch(
    val day: LocalDate,
    val title: String,
    val notes: String,
) {
    fun matches(
        title: String?,
        notes: String?,
    ): Boolean = title == this.title && notes == this.notes
}

/**
 * Thin port over the device calendar. The reminder rule (which events, when, with which text)
 * lives in `LicenseReminders`; implementations only talk to the platform store and may throw.
 *
 * Android: CalendarContract (needs the WRITE_CALENDAR runtime grant). iOS: EventKit.
 */
interface CalendarManager {
    /** iOS requests EventKit access; Android reports whether WRITE_CALENDAR is currently granted. */
    suspend fun ensureAccess(): Boolean

    /** Whether access is already granted, without ever showing a permission prompt. */
    suspend fun hasAccess(): Boolean

    suspend fun insertEvent(event: ReminderEvent)

    /** Deletes every event that starts on [ReminderMatch.day] and that [match] identifies. */
    suspend fun deleteEvents(match: ReminderMatch)
}
