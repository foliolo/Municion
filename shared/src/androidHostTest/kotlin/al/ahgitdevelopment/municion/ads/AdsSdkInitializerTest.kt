package al.ahgitdevelopment.municion.ads

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Issue #61: MobileAds.initialize must not run on the caller's (main) thread.
@OptIn(ExperimentalCoroutinesApi::class)
class AdsSdkInitializerTest {
    @Test
    fun `#61 AC1 initialization is dispatched to the background scope, not run inline`() =
        runTest {
            val initializer = AdsSdkInitializer(CoroutineScope(StandardTestDispatcher(testScheduler)))
            var calls = 0

            val launched = initializer.initializeIfAllowed(canRequestAds = true) { calls++ }

            assertTrue(launched)
            assertEquals(0, calls, "must not run synchronously on the calling thread")
            advanceUntilIdle()
            assertEquals(1, calls)
        }

    @Test
    fun `#61 AC1 the SDK is initialized only once`() =
        runTest {
            val initializer = AdsSdkInitializer(CoroutineScope(StandardTestDispatcher(testScheduler)))
            var calls = 0

            initializer.initializeIfAllowed(canRequestAds = true) { calls++ }
            val second = initializer.initializeIfAllowed(canRequestAds = true) { calls++ }
            advanceUntilIdle()

            assertFalse(second)
            assertEquals(1, calls)
        }

    @Test
    fun `#61 AC2 nothing is initialized while ads cannot be requested`() =
        runTest {
            val initializer = AdsSdkInitializer(CoroutineScope(StandardTestDispatcher(testScheduler)))
            var calls = 0

            val launched = initializer.initializeIfAllowed(canRequestAds = false) { calls++ }
            advanceUntilIdle()

            assertFalse(launched)
            assertEquals(0, calls)
            // Consent granted later (e.g. after the form): it can still initialize.
            assertTrue(initializer.initializeIfAllowed(canRequestAds = true) { calls++ })
            advanceUntilIdle()
            assertEquals(1, calls)
        }
}
