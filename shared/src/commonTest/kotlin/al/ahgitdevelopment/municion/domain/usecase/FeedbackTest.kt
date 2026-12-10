package al.ahgitdevelopment.municion.domain.usecase

import al.ahgitdevelopment.municion.platform.AppPlatform
import al.ahgitdevelopment.municion.platform.DeviceInfo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FeedbackTest {
    private val device = DeviceInfo(AppPlatform.ANDROID, "4.2.0", "48", "15", "Google Pixel 8")

    @Test
    fun `sugerencias-y-valoracion AC2 a message without a type is not valid`() {
        val errors = validateFeedback(type = null, message = "La app va muy bien")

        assertTrue(errors.missingType)
        assertNull(errors.message)
        assertFalse(errors.isValid)
    }

    @Test
    fun `sugerencias-y-valoracion AC2 nine characters after trimming are too short and ten are enough`() {
        assertEquals(FeedbackMessageError.TOO_SHORT, validateFeedback(FeedbackType.BUG, "  123456789 \n").message)
        assertTrue(validateFeedback(FeedbackType.BUG, "  1234567890 \n").isValid)
    }

    @Test
    fun `sugerencias-y-valoracion AC2 a blank message is too short`() {
        assertEquals(FeedbackMessageError.TOO_SHORT, validateFeedback(FeedbackType.OTHER, "   ").message)
    }

    @Test
    fun `sugerencias-y-valoracion AC2 two thousand characters are accepted and one more is too long`() {
        assertTrue(validateFeedback(FeedbackType.SUGGESTION, " " + "a".repeat(2000) + " ").isValid)
        assertEquals(FeedbackMessageError.TOO_LONG, validateFeedback(FeedbackType.SUGGESTION, "a".repeat(2001)).message)
    }

    @Test
    fun `sugerencias-y-valoracion AC2 both errors show at once`() {
        val errors = validateFeedback(type = null, message = "corto")

        assertTrue(errors.missingType)
        assertEquals(FeedbackMessageError.TOO_SHORT, errors.message)
    }

    @Test
    fun `sugerencias-y-valoracion AC3 with technical data included the five device values are sent`() {
        assertEquals(
            TechnicalInfo(AppPlatform.ANDROID, "4.2.0", "48", "15", "Google Pixel 8"),
            technicalInfoOf(device, include = true),
        )
    }

    @Test
    fun `sugerencias-y-valoracion AC3 without technical data none is sent`() {
        assertNull(technicalInfoOf(device, include = false))
    }

    @Test
    fun `sugerencias-y-valoracion AC3 values are trimmed and cut to the 64 characters the rules accept`() {
        val long = device.copy(deviceModel = " " + "m".repeat(70) + " ", osVersion = " 15 ")

        val technical = technicalInfoOf(long, include = true)

        assertEquals("m".repeat(64), technical?.deviceModel)
        assertEquals("15", technical?.osVersion)
    }

    @Test
    fun `sugerencias-y-valoracion AC3 a blank value is sent as unknown, which the rules accept`() {
        assertEquals("unknown", technicalInfoOf(device.copy(appVersion = " "), include = true)?.appVersion)
    }

    @Test
    fun `sugerencias-y-valoracion AC3 the locale is fitted to the rules like the technical values`() {
        assertEquals("es-ES", feedbackField(" es-ES "))
        assertEquals("unknown", feedbackField(""))
        assertEquals(64, feedbackField("x".repeat(80)).length)
    }
}
