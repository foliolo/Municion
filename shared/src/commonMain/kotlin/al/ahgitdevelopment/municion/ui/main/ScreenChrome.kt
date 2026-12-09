package al.ahgitdevelopment.municion.ui.main

import al.ahgitdevelopment.municion.ui.navigation.Compras
import al.ahgitdevelopment.municion.ui.navigation.Guias
import al.ahgitdevelopment.municion.ui.navigation.Licencias
import al.ahgitdevelopment.municion.ui.navigation.Login
import al.ahgitdevelopment.municion.ui.navigation.Migration
import al.ahgitdevelopment.municion.ui.navigation.Route
import al.ahgitdevelopment.municion.ui.navigation.Tiradas

/** Shared Scaffold elements (owned by MainScreen) that a destination shows. */
data class ScreenChrome(
    val topBar: Boolean = false,
    val bottomBar: Boolean = false,
    val fab: Boolean = false,
    val banner: Boolean = false,
)

/** Route string of a parameterless destination, as the NavController reports it. */
val Route.routeName: String? get() = this::class.qualifiedName

private val authScreenRoutes = setOf(Login.routeName, Migration.routeName)
private val listScreenRoutes = setOf(Licencias.routeName, Guias.routeName, Compras.routeName, Tiradas.routeName)

/**
 * Chrome for [route]. A route that is not known yet shows nothing: guessing drew the ad banner over
 * the login and made the bars pop in one after another at launch. The auth flow never shows chrome.
 */
fun chromeFor(
    route: String?,
    hasSaveCallback: Boolean,
    showAds: Boolean,
): ScreenChrome =
    when (route) {
        null, in authScreenRoutes -> ScreenChrome()
        in listScreenRoutes -> ScreenChrome(topBar = true, bottomBar = true, fab = true, banner = showAds)
        else -> ScreenChrome(topBar = true, fab = hasSaveCallback, banner = showAds)
    }
