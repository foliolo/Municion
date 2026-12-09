package al.ahgitdevelopment.municion.fakes

import al.ahgitdevelopment.municion.platform.CalendarManager
import al.ahgitdevelopment.municion.platform.ReminderEvent

/** In-memory calendar that honours the [CalendarManager] matching contract (day, title and notes). */
class FakeCalendarManager(
    var hasAccess: Boolean = true,
    var failure: Exception? = null,
) : CalendarManager {
    val events = mutableListOf<ReminderEvent>()
    var accessRequests = 0
        private set

    override suspend fun ensureAccess(): Boolean {
        accessRequests++
        return hasAccess
    }

    override suspend fun hasAccess(): Boolean = hasAccess

    override suspend fun insertEvent(event: ReminderEvent) {
        failure?.let { throw it }
        events += event
    }

    override suspend fun deleteEvents(event: ReminderEvent) {
        failure?.let { throw it }
        events.removeAll {
            it.start.date == event.start.date && it.title == event.title && it.notes == event.notes
        }
    }
}
