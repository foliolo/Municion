package al.ahgitdevelopment.municion.domain.usecase

import al.ahgitdevelopment.municion.data.local.room.entities.Licencia
import al.ahgitdevelopment.municion.firebase.CrashReporter
import al.ahgitdevelopment.municion.platform.CalendarManager
import al.ahgitdevelopment.municion.platform.ReminderEvent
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
 * before, both at 09:00. Best-effort: a missing permission or a calendar failure never reaches
 * the caller, so it can't block saving or deleting the licence.
 */
class LicenseReminders(
    private val calendar: CalendarManager,
    private val crashReporter: CrashReporter,
    private val titles: suspend () -> ReminderTitles,
) {
    suspend fun schedule(
        licencia: Licencia,
        previous: Licencia? = null,
    ) = bestEffort {
        remindersFor(licencia).forEach { calendar.insertEvent(it) }
    }

    suspend fun cancel(licencia: Licencia) =
        bestEffort {
            remindersFor(licencia).forEach { calendar.deleteEvents(it) }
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
            if (calendar.ensureAccess()) block()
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
