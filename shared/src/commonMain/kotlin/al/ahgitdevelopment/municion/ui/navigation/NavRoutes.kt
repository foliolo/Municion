package al.ahgitdevelopment.municion.ui.navigation

import kotlinx.serialization.Serializable
import kotlin.reflect.KClass

/**
 * Type-safe navigation routes.
 *
 * KMP migration note: routes carry the entity **id** (a primitive that Navigation Compose
 * serializes natively), not the full Parcelable entity. Form screens load the entity from the
 * repository by id. This removes the Android-only Parcelable/Base64 custom NavType machinery
 * (no custom NavType / typeMap / navigateSafely needed).
 */
sealed interface Route

/** Type of a [Route]: identifies a screen whatever its arguments, unlike the route text. */
typealias RouteClass = KClass<out Route>

// ----- Auth -----
@Serializable
data object Login : Route

@Serializable
data object Migration : Route

// ----- Main tabs -----
@Serializable
data object Licencias : Route

@Serializable
data object Guias : Route

@Serializable
data object Compras : Route

@Serializable
data object Tiradas : Route

@Serializable
data object Settings : Route

// ----- Forms (id == null → create) -----
@Serializable
data class LicenciaForm(
    val licenciaId: Int? = null,
) : Route

/** Create needs [tipoLicencia] (selected via dialog); edit loads by [guiaId]. */
@Serializable
data class GuiaForm(
    val guiaId: Int? = null,
    val tipoLicencia: Int = -1,
) : Route

/**
 * Edit passes only [compraId]: the form finds the purchase's guía by its link. Create passes only
 * [guiaId], the local id of the guía just picked on this device.
 */
@Serializable
data class CompraForm(
    val compraId: Int? = null,
    val guiaId: Int? = null,
) : Route

@Serializable
data class TiradaForm(
    val tiradaId: Int? = null,
) : Route

/** Sends a suggestion, a bug report or a comment from Settings. */
@Serializable
data object FeedbackForm : Route

/**
 * Every screen of the app. A new [Route] must be added here, or the app will not recognise it and
 * will show it without bars or buttons; `ScreenRoutesTest` (androidHostTest) fails if one is missing.
 */
val screenRoutes: List<RouteClass> =
    listOf(
        Login::class,
        Migration::class,
        Licencias::class,
        Guias::class,
        Compras::class,
        Tiradas::class,
        Settings::class,
        LicenciaForm::class,
        GuiaForm::class,
        CompraForm::class,
        TiradaForm::class,
        FeedbackForm::class,
    )
