package al.ahgitdevelopment.municion.ui.components

import al.ahgitdevelopment.municion.resources.Res
import al.ahgitdevelopment.municion.resources.cd_add_competition
import al.ahgitdevelopment.municion.resources.cd_add_guide
import al.ahgitdevelopment.municion.resources.cd_add_license
import al.ahgitdevelopment.municion.resources.cd_add_purchase
import al.ahgitdevelopment.municion.resources.cd_save
import al.ahgitdevelopment.municion.resources.cd_send_feedback
import al.ahgitdevelopment.municion.ui.navigation.Compras
import al.ahgitdevelopment.municion.ui.navigation.FeedbackForm
import al.ahgitdevelopment.municion.ui.navigation.Guias
import al.ahgitdevelopment.municion.ui.navigation.Licencias
import al.ahgitdevelopment.municion.ui.navigation.RouteClass
import al.ahgitdevelopment.municion.ui.navigation.Tiradas
import al.ahgitdevelopment.municion.ui.theme.MunicionTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource

/**
 * Bottom space a scrolling screen leaves under its last item so that it can scroll above the FAB:
 * the Scaffold puts the 56 dp FAB 16 dp above the content bottom, plus 16 dp of air.
 */
val FabClearance = 88.dp

/**
 * Unified dynamic FAB: Add on the list tabs (entity-specific callback), Save on form screens
 * (only when a save callback is registered), hidden elsewhere.
 */
@Composable
fun MunicionFAB(
    currentScreen: RouteClass?,
    onAddLicencia: () -> Unit,
    onAddGuia: () -> Unit,
    onAddCompra: () -> Unit,
    onAddTirada: () -> Unit,
    onSave: () -> Unit,
    hasSaveCallback: Boolean,
) {
    when (currentScreen) {
        Licencias::class -> AddFAB(onAddLicencia, stringResource(Res.string.cd_add_license))
        Guias::class -> AddFAB(onAddGuia, stringResource(Res.string.cd_add_guide))
        Compras::class -> AddFAB(onAddCompra, stringResource(Res.string.cd_add_purchase))
        Tiradas::class -> AddFAB(onAddTirada, stringResource(Res.string.cd_add_competition))
        // Save FAB is driven purely by a registered save callback (set only on form screens, cleared
        // elsewhere by the NavHost), so it shows only once the form can actually save.
        // The feedback form sends rather than saves.
        FeedbackForm::class ->
            if (hasSaveCallback) SaveFAB(onSave, Icons.AutoMirrored.Filled.Send, stringResource(Res.string.cd_send_feedback))
        else -> if (hasSaveCallback) SaveFAB(onSave, Icons.Default.Save, stringResource(Res.string.cd_save))
    }
}

@Composable
private fun AddFAB(
    onClick: () -> Unit,
    contentDescription: String,
) {
    FloatingActionButton(onClick = onClick, containerColor = MaterialTheme.colorScheme.primary) {
        Icon(Icons.Default.Add, contentDescription = contentDescription)
    }
}

@Composable
private fun SaveFAB(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
) {
    FloatingActionButton(onClick = onClick, containerColor = MaterialTheme.colorScheme.primary) {
        Icon(icon, contentDescription = contentDescription)
    }
}

@Preview
@Composable
private fun PreviewMunicionFAB() {
    MunicionTheme {
        MunicionFAB(
            currentScreen = Licencias::class,
            onAddLicencia = {},
            onAddGuia = {},
            onAddCompra = {},
            onAddTirada = {},
            onSave = {},
            hasSaveCallback = false,
        )
    }
}
