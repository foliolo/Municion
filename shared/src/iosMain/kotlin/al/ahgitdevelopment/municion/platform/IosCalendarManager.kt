@file:OptIn(ExperimentalForeignApi::class, ExperimentalTime::class)

package al.ahgitdevelopment.municion.platform

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import platform.EventKit.EKEntityType
import platform.EventKit.EKEvent
import platform.EventKit.EKEventStore
import platform.EventKit.EKSpan
import platform.Foundation.NSDate
import platform.Foundation.NSError
import platform.Foundation.dateWithTimeIntervalSince1970
import kotlin.coroutines.resume
import kotlin.time.ExperimentalTime

/**
 * iOS [CalendarManager] backed by EventKit (Kotlin/Native Foundation bindings — no Swift bridge).
 * Requests access on demand; requires the calendar usage description in Info.plist.
 */
class IosCalendarManager : CalendarManager {
    private val store = EKEventStore()

    override suspend fun ensureAccess(): Boolean =
        suspendCancellableCoroutine { cont ->
            store.requestAccessToEntityType(EKEntityType.EKEntityTypeEvent) { granted, _ ->
                cont.resume(granted)
            }
        }

    override suspend fun insertEvent(event: ReminderEvent) {
        val startSec = event.start.secondsSince1970()
        val ekEvent = EKEvent.eventWithEventStore(store)
        ekEvent.title = event.title
        ekEvent.notes = event.notes
        ekEvent.startDate = NSDate.dateWithTimeIntervalSince1970(startSec)
        ekEvent.endDate = NSDate.dateWithTimeIntervalSince1970(startSec + ONE_HOUR_SECONDS)
        ekEvent.calendar = store.defaultCalendarForNewEvents
        memScoped {
            val error = alloc<ObjCObjectVar<NSError?>>()
            store.saveEvent(ekEvent, EKSpan.EKSpanThisEvent, error.ptr)
        }
    }

    override suspend fun deleteEvents(event: ReminderEvent) {
        val day = event.start.date
        val predicate =
            store.predicateForEventsWithStartDate(
                NSDate.dateWithTimeIntervalSince1970(day.atTime(LocalTime(0, 0)).secondsSince1970()),
                NSDate.dateWithTimeIntervalSince1970(day.atTime(LocalTime(23, 59, 59)).secondsSince1970()),
                calendars = null,
            )
        store
            .eventsMatchingPredicate(predicate)
            .filterIsInstance<EKEvent>()
            .filter { it.title == event.title }
            .forEach { match ->
                memScoped {
                    val error = alloc<ObjCObjectVar<NSError?>>()
                    store.removeEvent(match, EKSpan.EKSpanThisEvent, error.ptr)
                }
            }
    }

    private fun LocalDateTime.secondsSince1970(): Double = toInstant(TimeZone.currentSystemDefault()).epochSeconds.toDouble()

    private companion object {
        const val ONE_HOUR_SECONDS = 3600.0
    }
}
