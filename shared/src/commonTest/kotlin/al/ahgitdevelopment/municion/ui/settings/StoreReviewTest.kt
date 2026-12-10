package al.ahgitdevelopment.municion.ui.settings

import al.ahgitdevelopment.municion.platform.AppPlatform
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StoreReviewTest {
    @Test
    fun `sugerencias-y-valoracion AC9 Android tries the Play Store app first and then its web page`() {
        assertEquals(
            listOf(
                "market://details?id=al.ahgitdevelopment.municion",
                "https://play.google.com/store/apps/details?id=al.ahgitdevelopment.municion",
            ),
            storeReviewUris(AppPlatform.ANDROID),
        )
    }

    @Test
    fun `sugerencias-y-valoracion AC9 iOS opens the write-review page of the App Store`() {
        assertEquals(
            listOf("https://apps.apple.com/app/id6778791673?action=write-review"),
            storeReviewUris(AppPlatform.IOS),
        )
    }

    @Test
    fun `sugerencias-y-valoracion AC9 without the store app the web page opens`() {
        val opened = mutableListOf<String>()

        val result =
            openFirstUri(storeReviewUris(AppPlatform.ANDROID)) { uri ->
                if (uri.startsWith("market://")) throw IllegalArgumentException("no app for $uri")
                opened += uri
            }

        assertTrue(result)
        assertEquals(listOf("https://play.google.com/store/apps/details?id=al.ahgitdevelopment.municion"), opened)
    }

    @Test
    fun `sugerencias-y-valoracion AC9 the first link that opens is the only one`() {
        val opened = mutableListOf<String>()

        openFirstUri(storeReviewUris(AppPlatform.ANDROID)) { opened += it }

        assertEquals(listOf("market://details?id=al.ahgitdevelopment.municion"), opened)
    }

    @Test
    fun `sugerencias-y-valoracion AC9 when no app opens any link nothing happens`() {
        assertFalse(openFirstUri(listOf("market://x", "https://y")) { throw IllegalArgumentException(it) })
    }
}
