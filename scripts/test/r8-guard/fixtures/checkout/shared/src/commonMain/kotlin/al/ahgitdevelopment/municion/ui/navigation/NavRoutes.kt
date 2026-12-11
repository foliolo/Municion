// Synthetic sources for scripts/test/r8-guard-test.sh, not the app's: one route per declaration
// style the guard reads, and declarations it must not ask the mapping for.
package al.ahgitdevelopment.municion.ui.navigation

import kotlinx.serialization.Serializable
import kotlin.reflect.KClass

sealed interface Route

typealias RouteClass = KClass<out Route>

@Serializable
data object Home : Route

@Serializable
data class ItemForm(
    val itemId: Int? = null,
) : Route

// Not a route.
data class ChromeSpec(
    val title: String,
)

// A route declared on one line with its annotation.
@Serializable data object Profile : Route

val screenRoutes: List<RouteClass> = listOf(Home::class, ItemForm::class)
