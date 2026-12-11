package al.ahgitdevelopment.municion.ui.main

import al.ahgitdevelopment.municion.ui.navigation.CompraForm
import al.ahgitdevelopment.municion.ui.navigation.Compras
import al.ahgitdevelopment.municion.ui.navigation.FeedbackForm
import al.ahgitdevelopment.municion.ui.navigation.GuiaForm
import al.ahgitdevelopment.municion.ui.navigation.Guias
import al.ahgitdevelopment.municion.ui.navigation.LicenciaForm
import al.ahgitdevelopment.municion.ui.navigation.Licencias
import al.ahgitdevelopment.municion.ui.navigation.Login
import al.ahgitdevelopment.municion.ui.navigation.Migration
import al.ahgitdevelopment.municion.ui.navigation.Route
import al.ahgitdevelopment.municion.ui.navigation.RouteClass
import al.ahgitdevelopment.municion.ui.navigation.TiradaForm
import al.ahgitdevelopment.municion.ui.navigation.Tiradas
import al.ahgitdevelopment.municion.ui.navigation.screenRoutes
import al.ahgitdevelopment.municion.ui.viewmodel.MainViewModel.SyncState
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute

/** Shared Scaffold elements (owned by MainScreen) that a destination shows. */
data class ScreenChrome(
    val topBar: Boolean = false,
    val bottomBar: Boolean = false,
    val fab: Boolean = false,
    val banner: Boolean = false,
)

val authScreens: Set<RouteClass> = setOf(Login::class, Migration::class)
val listScreens: Set<RouteClass> = setOf(Licencias::class, Guias::class, Compras::class, Tiradas::class)
val formScreens: Set<RouteClass> =
    setOf(LicenciaForm::class, GuiaForm::class, CompraForm::class, TiradaForm::class, FeedbackForm::class)

/** First of [screenRoutes] that [matches], or `null` if none does. */
fun screenOf(matches: (RouteClass) -> Boolean): RouteClass? = screenRoutes.firstOrNull(matches)

/**
 * Screen on display, by route type: the route text carries the arguments and differs between
 * platforms (it hid the save button on iOS). Until the NavController reports its first entry
 * ([destination] is `null`), it is [startDestination], so the chrome matches it from the first frame.
 */
fun currentScreen(
    destination: NavDestination?,
    startDestination: Route,
): RouteClass? = if (destination == null) startDestination::class else screenOf { destination.hasRoute(it) }

/**
 * Chrome for [screen]. A screen that is not known yet shows nothing: guessing drew the ad banner over
 * the login and made the bars pop in one after another at launch. The auth flow never shows chrome.
 */
fun chromeFor(
    screen: RouteClass?,
    hasSaveCallback: Boolean,
    showAds: Boolean,
): ScreenChrome =
    when (screen) {
        null, in authScreens -> ScreenChrome()
        in listScreens -> ScreenChrome(topBar = true, bottomBar = true, fab = true, banner = showAds)
        else -> ScreenChrome(topBar = true, fab = hasSaveCallback, banner = showAds)
    }

/** What the list top bar shows for sync. */
enum class SyncAction { PROGRESS, BUTTON }

/**
 * Progress (the sync icon spinning, button disabled) while a sync runs, the sync button otherwise.
 * The outcome of the last sync does not hide the button: after an error it is the way to retry.
 */
fun syncActionFor(state: SyncState): SyncAction = if (state is SyncState.Syncing) SyncAction.PROGRESS else SyncAction.BUTTON
