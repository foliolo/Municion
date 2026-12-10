package al.ahgitdevelopment.municion.domain.usecase

import al.ahgitdevelopment.municion.data.local.room.entities.Licencia
import al.ahgitdevelopment.municion.firebase.CrashReporter
import al.ahgitdevelopment.municion.platform.CalendarManager
import al.ahgitdevelopment.municion.platform.ReminderEvent
import al.ahgitdevelopment.municion.platform.ReminderMatch
import kotlinx.coroutines.CancellationException
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.datetime.minus

/** Localised titles of the two expiry reminders. */
data class ReminderTitles(
    val expiryDay: String,
    val oneMonthBefore: String,
)

/**
 * Licence-expiry reminders in the device calendar: one event on the expiry day and one 30 days
 * before, both at 09:00. Licences that never expire get none. Best-effort: a missing permission or
 * a calendar failure never reaches the caller, so it can't block saving or deleting the licence.
 *
 * Each reminder carries the licence's marker in its notes, so it is found again whatever the device
 * language: deleting never looks at the (translated) titles.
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
        val stale = previous?.let { matchesFor(it) }.orEmpty()
        val fresh = if (licencia.fechaCaducidad == Licencia.NO_EXPIRY_DATE) emptyList() else remindersFor(licencia)
        update(delete = stale, insert = fresh)
    }

    /** Removes the reminders of a deleted licence, including the year-3000 ones older versions created. */
    suspend fun cancel(licencia: Licencia) = bestEffort { update(delete = matchesFor(licencia), insert = emptyList()) }

    private suspend fun update(
        delete: List<ReminderMatch>,
        insert: List<ReminderEvent>,
    ) {
        if (delete.isEmpty() && insert.isEmpty()) return
        // Only creating reminders justifies a permission prompt. Deleting relies on access that is
        // already granted, so deleting a licence or turning it into type A never shows the dialog.
        val access = if (insert.isNotEmpty()) calendar.ensureAccess() else calendar.hasAccess()
        if (!access) return
        delete.forEach { calendar.deleteEvents(it) }
        insert.forEach { calendar.insertEvent(it) }
    }

    private suspend fun remindersFor(licencia: Licencia): List<ReminderEvent> {
        val (expiryDay, monthBefore) = reminderDays(licencia) ?: return emptyList()
        val titles = titles()
        val notes = listOfNotNull(licencia.getDescripcionCalendario(), reminderMarker(licencia.syncId)).joinToString("\n")
        return listOf(
            ReminderEvent(expiryDay.atTime(REMINDER_TIME), titles.expiryDay, notes),
            ReminderEvent(monthBefore.atTime(REMINDER_TIME), titles.oneMonthBefore, notes),
        )
    }

    /** Finds the reminders of [licencia] by its marker, or by the notes they had before the marker existed (4.1.0). */
    private fun matchesFor(licencia: Licencia): List<ReminderMatch> {
        val marker = reminderMarker(licencia.syncId)
        val legacyNotes = licencia.getDescripcionCalendario()
        return reminderDays(licencia)?.toList().orEmpty().map { ReminderMatch(it, marker, legacyNotes) }
    }

    /** The expiry day and the day 30 days before it: the only days where reminders are created and searched. */
    private fun reminderDays(licencia: Licencia): Pair<LocalDate, LocalDate>? {
        val expiry = licencia.fechaCaducidadDate() ?: return null
        return expiry to expiry.minus(DAYS_BEFORE, DateTimeUnit.DAY)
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

        /**
         * Opaque, language-independent reference to the licence, on its own line at the end of the notes.
         * Frozen format: changing it orphans every reminder already in a calendar. Null for a licence without
         * syncId, whose reminders keep the notes of 4.1.0.
         */
        fun reminderMarker(syncId: String): String? = syncId.takeIf { it.isNotBlank() }?.let { "[tuarmeria:$it]" }
    }
}
