package al.ahgitdevelopment.municion.ui.components

import al.ahgitdevelopment.municion.resources.Res
import al.ahgitdevelopment.municion.resources.outline_social_leaderboard_24
import al.ahgitdevelopment.municion.resources.section_competiciones_title
import al.ahgitdevelopment.municion.resources.section_compras_title
import al.ahgitdevelopment.municion.resources.section_guias_title
import al.ahgitdevelopment.municion.resources.section_licencias_title
import al.ahgitdevelopment.municion.ui.navigation.Compras
import al.ahgitdevelopment.municion.ui.navigation.Guias
import al.ahgitdevelopment.municion.ui.navigation.Licencias
import al.ahgitdevelopment.municion.ui.navigation.Route
import al.ahgitdevelopment.municion.ui.navigation.RouteClass
import al.ahgitdevelopment.municion.ui.navigation.Tiradas
import al.ahgitdevelopment.municion.ui.theme.MunicionTheme
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

sealed interface IconSource {
    data class Vector(
        val imageVector: ImageVector,
    ) : IconSource

    data class Drawable(
        val resource: DrawableResource,
    ) : IconSource
}

data class BottomNavItem(
    val route: Route,
    val icon: IconSource,
    val label: StringResource,
)

/**
 * Bottom navigation with the four main tabs. Stateless: MainScreen decides when it is shown
 * (`chromeFor`) and which route is current, so the bar is complete on the very first frame instead
 * of waiting for the NavController to report its first entry.
 */
@Composable
fun MunicionBottomBar(
    currentScreen: RouteClass?,
    onTabClick: (Route) -> Unit,
    modifier: Modifier = Modifier,
) {
    val items =
        listOf(
            BottomNavItem(Licencias, IconSource.Vector(Icons.Default.Badge), Res.string.section_licencias_title),
            BottomNavItem(Guias, IconSource.Vector(Icons.Default.Security), Res.string.section_guias_title),
            BottomNavItem(Compras, IconSource.Vector(Icons.Default.ShoppingCart), Res.string.section_compras_title),
            BottomNavItem(Tiradas, IconSource.Drawable(Res.drawable.outline_social_leaderboard_24), Res.string.section_competiciones_title),
        )

    NavigationBar(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        windowInsets = NavigationBarDefaults.windowInsets,
    ) {
        items.forEach { item ->
            NavigationBarItem(
                icon = {
                    when (val source = item.icon) {
                        is IconSource.Vector -> Icon(source.imageVector, contentDescription = stringResource(item.label))
                        is IconSource.Drawable -> Icon(painterResource(source.resource), contentDescription = stringResource(item.label))
                    }
                },
                label = {
                    Text(stringResource(item.label), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                },
                selected = currentScreen == item.route::class,
                onClick = { onTabClick(item.route) },
                colors =
                    NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedTextColor = MaterialTheme.colorScheme.onPrimary,
                        unselectedIconColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f),
                        unselectedTextColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f),
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    ),
            )
        }
    }
}

@Preview
@Composable
private fun PreviewMunicionBottomBar() {
    MunicionTheme {
        MunicionBottomBar(currentScreen = Guias::class, onTabClick = {})
    }
}
