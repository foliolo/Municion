package al.ahgitdevelopment.municion.util

import kotlinx.datetime.LocalDate

// Dates are stored as dd/MM/yyyy text, so neither SQL nor a string sort orders them by date: lists are
// sorted in Kotlin on the parsed date. An entry without a valid date always goes last.

/** Most recent [date] first; on the same date, the higher [id] (created later) first. */
fun <T> List<T>.newestFirst(
    date: (T) -> LocalDate?,
    id: (T) -> Int,
): List<T> = sortedWith(compareByDescending(nullsFirst(), date).thenByDescending(id))

/** Earliest [date] first; on the same date, the lower [id] (created earlier) first. */
fun <T> List<T>.earliestFirst(
    date: (T) -> LocalDate?,
    id: (T) -> Int,
): List<T> = sortedWith(compareBy(nullsLast(), date).thenBy(id))
