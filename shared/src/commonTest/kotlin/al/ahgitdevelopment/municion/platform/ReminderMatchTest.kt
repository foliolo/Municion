package al.ahgitdevelopment.municion.platform

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Issue #89: a reminder is identified by the licence's marker or by its exact pre-marker notes, never by its title.
class ReminderMatchTest {
    private val match = ReminderMatch(DAY, marker = MARKER, legacyNotes = LEGACY_NOTES)

    @Test
    fun `#89 AC4 the marker identifies a reminder wherever it is in the notes`() {
        assertTrue(match.matches("$LEGACY_NOTES\n$MARKER"))
        assertTrue(match.matches(MARKER))
        assertTrue(match.matches("$MARKER\n$LEGACY_NOTES"))
        assertTrue(match.matches("Licencia D: D-1 (renovar)\n$MARKER\n\nInvitation from Google Calendar"))
    }

    @Test
    fun `#89 AC4 the marker of another licence does not identify the reminder`() {
        assertFalse(match.matches("$LEGACY_NOTES\n[tuarmeria:s-2]"))
        assertFalse(match.matches("Licencia E: E-2\n[tuarmeria:s-10]"))
        assertFalse(match.matches("Licencia D: D-1 (renovar)\n[tuarmeria:s-2]"))
    }

    @Test
    fun `#89 AC4 the exact notes of a reminder created before the marker identify it`() {
        assertTrue(match.matches(LEGACY_NOTES))
    }

    @Test
    fun `#89 AC4 notes with extra text or no notes are not the old reminder notes`() {
        assertFalse(match.matches("$LEGACY_NOTES en la Guardia Civil"))
        assertFalse(match.matches(" $LEGACY_NOTES"))
        assertFalse(match.matches(""))
        assertFalse(match.matches(null))
    }

    @Test
    fun `#89 AC4 without a marker only the exact old notes identify the reminder`() {
        val legacyOnly = ReminderMatch(DAY, marker = null, legacyNotes = LEGACY_NOTES)

        assertTrue(legacyOnly.matches(LEGACY_NOTES))
        assertFalse(legacyOnly.matches("$LEGACY_NOTES\n$MARKER"))
        assertFalse(legacyOnly.matches(null))
    }

    private companion object {
        val DAY = LocalDate(2027, 6, 15)
        const val MARKER = "[tuarmeria:s-1]"
        const val LEGACY_NOTES = "Licencia D: D-1"
    }
}
