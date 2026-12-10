package al.ahgitdevelopment.municion.ui.viewmodel

import app.cash.turbine.test
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ShowAdsTest {
    @Test
    fun `barra-sync-y-navegacion AC8 with the purchase cached ads are hidden from the first value`() =
        runTest {
            val showAds = showAdsOf(hasRemovedAds = MutableStateFlow(true), scope = backgroundScope)

            // Read before the test scheduler runs anything: this is what the first frame sees.
            assertFalse(showAds.value)
        }

    @Test
    fun `barra-sync-y-navegacion AC13 without the purchase ads are shown`() =
        runTest {
            val showAds = showAdsOf(hasRemovedAds = MutableStateFlow(false), scope = backgroundScope)

            assertTrue(showAds.value)
        }

    @Test
    fun `barra-sync-y-navegacion AC8 AC13 ads follow the purchase when it changes`() =
        runTest {
            val hasRemovedAds = MutableStateFlow(false)

            showAdsOf(hasRemovedAds, backgroundScope).test {
                assertTrue(awaitItem())
                hasRemovedAds.value = true
                assertFalse(awaitItem())
                hasRemovedAds.value = false
                assertTrue(awaitItem())
            }
        }
}
