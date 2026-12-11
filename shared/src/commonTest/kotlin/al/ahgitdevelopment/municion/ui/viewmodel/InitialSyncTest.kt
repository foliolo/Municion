package al.ahgitdevelopment.municion.ui.viewmodel

import al.ahgitdevelopment.municion.auth.AuthGate
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class InitialSyncTest {
    @Test
    fun `barra-sync-y-navegacion AC17 AC18 the same signed-in session seen again, as after rotating, does not sync again`() {
        assertFalse(shouldInitSync(previous = AuthGate.SIGNED_IN, current = AuthGate.SIGNED_IN))
    }

    @Test
    fun `barra-sync-y-navegacion AC18 AC19 a signed-in session at launch syncs`() {
        assertTrue(shouldInitSync(previous = null, current = AuthGate.SIGNED_IN))
    }

    @Test
    fun `barra-sync-y-navegacion AC18 AC19 signing in syncs, also the same user after signing out`() {
        assertTrue(shouldInitSync(previous = AuthGate.SIGNED_OUT, current = AuthGate.SIGNED_IN))
        assertTrue(shouldInitSync(previous = AuthGate.NEEDS_MIGRATION, current = AuthGate.SIGNED_IN))
    }

    @Test
    fun `barra-sync-y-navegacion AC18 a gate other than signed in never syncs`() {
        (listOf<AuthGate?>(null) + AuthGate.entries).forEach { previous ->
            AuthGate.entries.filter { it != AuthGate.SIGNED_IN }.forEach { current ->
                assertFalse(shouldInitSync(previous, current), "$previous -> $current")
            }
        }
    }
}
