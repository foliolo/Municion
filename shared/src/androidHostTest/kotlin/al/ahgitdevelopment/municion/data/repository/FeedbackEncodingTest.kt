package al.ahgitdevelopment.municion.data.repository

import dev.gitlive.firebase.database.ServerValue
import dev.gitlive.firebase.internal.android
import dev.gitlive.firebase.internal.encodeAsObject
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * `DatabaseReference.updateChildren` encodes its map with `encodeAsObject` before handing it to the Android SDK. A
 * [ServerValue] inside that map must reach RTDB as the `.sv` sentinel, or the rules' `=== now` checks reject the write.
 */
class FeedbackEncodingTest {
    @Test
    fun `sugerencias-y-valoracion AC4 updateChildren sends ServerValue TIMESTAMP as the sv sentinel`() {
        val update: Map<String, Any?> =
            mapOf(
                "feedback/k1/message" to "La app va muy bien",
                "feedback/k1/createdAt" to ServerValue.TIMESTAMP,
            )

        val encoded = encodeAsObject(update).android

        assertEquals("La app va muy bien", encoded["feedback/k1/message"])
        assertEquals(mapOf(".sv" to "timestamp"), encoded["feedback/k1/createdAt"])
    }
}
