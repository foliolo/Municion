package al.ahgitdevelopment.municion.ui.main

import al.ahgitdevelopment.municion.auth.AuthGate
import al.ahgitdevelopment.municion.ui.navigation.Licencias
import al.ahgitdevelopment.municion.ui.navigation.Login
import al.ahgitdevelopment.municion.ui.navigation.Migration
import al.ahgitdevelopment.municion.ui.navigation.Route

/**
 * First screen of the app for a resolved [gate]; `null` while the session is still unknown, so the
 * caller shows the startup screen instead of mounting any destination. Exhaustive on purpose: a new
 * gate must be routed explicitly and can never fall through to a content screen.
 */
fun startDestinationFor(gate: AuthGate): Route? =
    when (gate) {
        AuthGate.UNKNOWN -> null
        AuthGate.SIGNED_OUT -> Login
        AuthGate.NEEDS_MIGRATION -> Migration
        AuthGate.SIGNED_IN -> Licencias
    }

/**
 * Root screen to navigate to when the session gate goes from [previous] to [current], or `null` to
 * stay put. The gate that chose the start destination must not navigate again.
 */
fun rootNavigationFor(
    previous: AuthGate,
    current: AuthGate,
): Route? = if (previous == current) null else startDestinationFor(current)
