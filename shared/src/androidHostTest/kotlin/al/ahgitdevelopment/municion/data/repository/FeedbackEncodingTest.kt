package al.ahgitdevelopment.municion.data.repository

import al.ahgitdevelopment.municion.domain.usecase.Feedback
import al.ahgitdevelopment.municion.domain.usecase.FeedbackType
import dev.gitlive.firebase.database.ServerValue
import dev.gitlive.firebase.internal.android
import dev.gitlive.firebase.internal.encodeAsObject
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * `DatabaseReference.updateChildren` encodes its map with `encodeAsObject` before handing it to the Android SDK. The
 * [ServerValue] in [feedbackUpdate] must reach RTDB as the `.sv` sentinel, or the rules' `=== now` checks reject it.
 */
class FeedbackEncodingTest {
    @Test
    fun `sugerencias-y-valoracion AC4 updateChildren sends ServerValue TIMESTAMP as the sv sentinel`() {
        val feedback = Feedback(FeedbackType.SUGGESTION, "La app va muy bien", technical = null, locale = "es-ES")

        val encoded = encodeAsObject(feedbackUpdate("k1", feedback, ServerValue.TIMESTAMP)).android

        assertEquals("La app va muy bien", encoded["feedback/k1/message"])
        assertEquals(mapOf(".sv" to "timestamp"), encoded["feedback/k1/createdAt"])
        assertEquals(mapOf(".sv" to "timestamp"), encoded["feedbackMeta/lastAt"])
    }
}
