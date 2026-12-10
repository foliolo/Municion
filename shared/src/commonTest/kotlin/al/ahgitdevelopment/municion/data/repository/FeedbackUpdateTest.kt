package al.ahgitdevelopment.municion.data.repository

import al.ahgitdevelopment.municion.domain.usecase.Feedback
import al.ahgitdevelopment.municion.domain.usecase.FeedbackType
import al.ahgitdevelopment.municion.domain.usecase.TechnicalInfo
import al.ahgitdevelopment.municion.platform.AppPlatform
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

class FeedbackUpdateTest {
    private object ServerTime

    private val technical = TechnicalInfo(AppPlatform.IOS, "4.2.0", "12", "26.1", "iPhone16,1")

    private fun feedback(technical: TechnicalInfo? = this.technical) =
        Feedback(FeedbackType.BUG, "No se guarda la guía nueva", technical, locale = "es-ES")

    @Test
    fun `sugerencias-y-valoracion AC4 AC8 the message and the throttle stamp go under the user node in one update`() {
        val update = feedbackUpdate("k1", feedback(), ServerTime)

        assertEquals(
            setOf(
                "feedback/k1/type",
                "feedback/k1/message",
                "feedback/k1/createdAt",
                "feedback/k1/locale",
                "feedback/k1/platform",
                "feedback/k1/appVersion",
                "feedback/k1/appBuild",
                "feedback/k1/osVersion",
                "feedback/k1/deviceModel",
                "feedbackMeta/lastAt",
                "feedbackMeta/lastId",
            ),
            update.keys,
        )
    }

    @Test
    fun `sugerencias-y-valoracion AC7 the update names its message in lastId, so one write carries one message`() {
        assertEquals("k1", feedbackUpdate("k1", feedback(), ServerTime)["feedbackMeta/lastId"])
    }

    @Test
    fun `sugerencias-y-valoracion AC4 createdAt and lastAt carry the same server timestamp`() {
        val update = feedbackUpdate("k1", feedback(), ServerTime)

        assertSame(ServerTime, update["feedback/k1/createdAt"])
        assertSame(ServerTime, update["feedbackMeta/lastAt"])
    }

    @Test
    fun `sugerencias-y-valoracion AC3 every other value is a string with its wire name`() {
        val update = feedbackUpdate("k1", feedback(), ServerTime)

        assertEquals("bug", update["feedback/k1/type"])
        assertEquals("ios", update["feedback/k1/platform"])
        assertEquals("No se guarda la guía nueva", update["feedback/k1/message"])
        assertEquals("iPhone16,1", update["feedback/k1/deviceModel"])
        val stamps = setOf("feedback/k1/createdAt", "feedbackMeta/lastAt")
        assertTrue(update.filterKeys { it !in stamps }.values.all { it is String })
    }

    @Test
    fun `sugerencias-y-valoracion AC3 without technical data the update has none of its keys`() {
        val update = feedbackUpdate("k1", feedback(technical = null), ServerTime)

        assertEquals(
            setOf(
                "feedback/k1/type",
                "feedback/k1/message",
                "feedback/k1/createdAt",
                "feedback/k1/locale",
                "feedbackMeta/lastAt",
                "feedbackMeta/lastId",
            ),
            update.keys,
        )
    }

    @Test
    fun `sugerencias-y-valoracion AC3 each type has its wire value`() {
        assertEquals(
            listOf("suggestion", "bug", "other"),
            FeedbackType.entries.map { feedbackUpdate("k", Feedback(it, "mensaje largo", null, "es"), ServerTime)["feedback/k/type"] },
        )
    }
}
