package al.ahgitdevelopment.municion.ui.main

import al.ahgitdevelopment.municion.auth.AuthGate
import al.ahgitdevelopment.municion.auth.AuthViewModel.AuthState
import al.ahgitdevelopment.municion.ui.navigation.Licencias
import al.ahgitdevelopment.municion.ui.navigation.Login
import al.ahgitdevelopment.municion.ui.navigation.Migration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StartDestinationTest {
    @Test
    fun `AC1 while the session is unknown no screen is mounted`() {
        assertNull(startDestinationFor(AuthGate.UNKNOWN))
    }

    @Test
    fun `AC1 the loading auth state is an unknown session`() {
        assertEquals(AuthGate.UNKNOWN, AuthState.Loading.gate)
    }

    @Test
    fun `AC2 without a session the first screen is login`() {
        assertEquals(Login, startDestinationFor(AuthGate.SIGNED_OUT))
    }

    @Test
    fun `AC2 signed out and auth errors both lead to login`() {
        assertEquals(AuthGate.SIGNED_OUT, AuthState.NotAuthenticated.gate)
        assertEquals(AuthGate.SIGNED_OUT, AuthState.Error("network").gate)
    }

    @Test
    fun `AC3 with a session the first screen is licencias`() {
        assertEquals(Licencias, startDestinationFor(AuthGate.SIGNED_IN))
    }

    @Test
    fun `AC3 a legacy anonymous account starts on migration`() {
        assertEquals(Migration, startDestinationFor(AuthGate.NEEDS_MIGRATION))
    }

    @Test
    fun `AC9 the gate that chose the start destination does not navigate again`() {
        AuthGate.entries.forEach { gate -> assertNull(rootNavigationFor(previous = gate, current = gate), "$gate") }
    }

    @Test
    fun `AC13 signing in navigates once to licencias`() {
        assertEquals(Licencias, rootNavigationFor(previous = AuthGate.SIGNED_OUT, current = AuthGate.SIGNED_IN))
        assertEquals(Licencias, rootNavigationFor(previous = AuthGate.NEEDS_MIGRATION, current = AuthGate.SIGNED_IN))
    }

    @Test
    fun `AC13 signing out navigates once to login`() {
        assertEquals(Login, rootNavigationFor(previous = AuthGate.SIGNED_IN, current = AuthGate.SIGNED_OUT))
    }

    @Test
    fun `barra-sync-y-navegacion AC4 AC5 tabs pop up to the signed-in root, at launch or after signing in`() {
        val popUpTo = tabNavOptions().popUpToRouteObject
        assertEquals(startDestinationFor(AuthGate.SIGNED_IN), popUpTo)
        assertEquals(rootNavigationFor(previous = AuthGate.SIGNED_OUT, current = AuthGate.SIGNED_IN), popUpTo)
        assertEquals(rootNavigationFor(previous = AuthGate.NEEDS_MIGRATION, current = AuthGate.SIGNED_IN), popUpTo)
    }

    @Test
    fun `barra-sync-y-navegacion AC5 tabs keep the signed-in root on the stack`() {
        assertFalse(tabNavOptions().isPopUpToInclusive())
    }

    @Test
    fun `barra-sync-y-navegacion AC10 tabs save and restore their state and are never stacked twice`() {
        val options = tabNavOptions()
        assertTrue(options.shouldPopUpToSaveState(), "saveState")
        assertTrue(options.shouldRestoreState(), "restoreState")
        assertTrue(options.shouldLaunchSingleTop(), "launchSingleTop")
    }
}
