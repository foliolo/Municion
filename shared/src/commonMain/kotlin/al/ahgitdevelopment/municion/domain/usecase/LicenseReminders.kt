package al.ahgitdevelopment.municion.domain.usecase

import al.ahgitdevelopment.municion.data.local.room.entities.Licencia
import al.ahgitdevelopment.municion.firebase.CrashReporter
import al.ahgitdevelopment.municion.platform.CalendarManager
import al.ahgitdevelopment.municion.platform.ReminderEvent
import al.ahgitdevelopment.municion.platform.ReminderMatch
import kotlinx.coroutines.CancellationException
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.datetime.plus

/** Localised titles of the two expiry reminders. */
data class ReminderTitles(
    val expiryDay: String,
    val oneMonthBefore: String,
)

/**
 * Licence-expiry reminders in the device calendar: one event on the expiry day and one 30 days
 * before, both at 09:00. Licences that never expire get none. Best-effort: a missing permission or
 * a calendar failure never reaches the caller, so it can't block saving or deleting the licence.
 */
class LicenseReminders(
    private val calendar: CalendarManager,
    private val crashReporter: CrashReporter,
    private val titles: suspend () -> ReminderTitles,
) {
    /** Creates the reminders of [licencia], replacing those of [previous] (the licence before an edit). */
    suspend fun schedule(
        licencia: Licencia,
        previous: Licencia? = null,
    ) = bestEffort {
        val stale = previous?.let { remindersFor(it) }.orEmpty()
        val fresh = if (licencia.fechaCaducidad == Licencia.NO_EXPIRY_DATE) emptyList() else remindersFor(licencia)
        update(delete = stale, insert = fresh)
    }

    /** Removes the reminders of a deleted licence, including the year-3000 ones older versions created. */
    suspend fun cancel(licencia: Licencia) = bestEffort { update(delete = remindersFor(licencia), insert = emptyList()) }

    private suspend fun update(
        delete: List<ReminderEvent>,
        insert: List<ReminderEvent>,
    ) {
        if (delete.isEmpty() && insert.isEmpty()) return
        // Only creating reminders justifies a permission prompt. Deleting relies on access that is
        // already granted, so deleting a licence or turning it into type A never shows the dialog.
        val access = if (insert.isNotEmpty()) calendar.ensureAccess() else calendar.hasAccess()
        if (!access) return
        delete.forEach { calendar.deleteEvents(ReminderMatch(it.start.date, it.title, it.notes)) }
        insert.forEach { calendar.insertEvent(it) }
    }

    private suspend fun remindersFor(licencia: Licencia): List<ReminderEvent> {
        val expiry = licencia.fechaCaducidadDate() ?: return emptyList()
        val titles = titles()
        val notes = licencia.getDescripcionCalendario()
        return listOf(
            ReminderEvent(expiry.atTime(REMINDER_TIME), titles.expiryDay, notes),
            ReminderEvent(expiry.plus(-DAYS_BEFORE, DateTimeUnit.DAY).atTime(REMINDER_TIME), titles.oneMonthBefore, notes),
        )
    }

    private suspend fun bestEffort(block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            crashReporter.recordException(e)
        }
    }

    private companion object {
        val REMINDER_TIME = LocalTime(9, 0)
        const val DAYS_BEFORE = 30
    }
}
