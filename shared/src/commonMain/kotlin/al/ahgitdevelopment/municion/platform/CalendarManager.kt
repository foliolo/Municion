package al.ahgitdevelopment.municion.platform

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

/** A one-hour reminder in the device calendar, starting at [start] in the device time zone. */
data class ReminderEvent(
    val start: LocalDateTime,
    val title: String,
    val notes: String,
)

/**
 * Identifies the reminders of one licence on [day]: events whose notes contain [marker] anywhere (a calendar service
 * may add text around it) or are exactly [legacyNotes], those of reminders created before the marker existed. The
 * title is never compared: it follows the device language. A null [marker] leaves only the [legacyNotes] rule.
 */
data class ReminderMatch(
    val day: LocalDate,
    val marker: String?,
    val legacyNotes: String,
) {
    fun matches(notes: String?): Boolean = notes != null && ((marker != null && marker in notes) || notes == legacyNotes)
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

    /** Deletes every event that starts on [ReminderMatch.day] and whose notes [match] identifies ([ReminderMatch.matches]). */
    suspend fun deleteEvents(match: ReminderMatch)
}
