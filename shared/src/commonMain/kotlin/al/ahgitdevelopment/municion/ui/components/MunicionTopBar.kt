package al.ahgitdevelopment.municion.ui.components

import al.ahgitdevelopment.municion.resources.Res
import al.ahgitdevelopment.municion.resources.action_back
import al.ahgitdevelopment.municion.resources.action_settings
import al.ahgitdevelopment.municion.resources.action_sync
import al.ahgitdevelopment.municion.resources.action_syncing
import al.ahgitdevelopment.municion.resources.app_name
import al.ahgitdevelopment.municion.resources.feedback_title
import al.ahgitdevelopment.municion.resources.section_competiciones_title
import al.ahgitdevelopment.municion.resources.section_compras_title
import al.ahgitdevelopment.municion.resources.section_guias_title
import al.ahgitdevelopment.municion.resources.section_licencias_title
import al.ahgitdevelopment.municion.resources.title_competition
import al.ahgitdevelopment.municion.resources.title_guide
import al.ahgitdevelopment.municion.resources.title_license
import al.ahgitdevelopment.municion.resources.title_purchase
import al.ahgitdevelopment.municion.resources.title_settings
import al.ahgitdevelopment.municion.ui.main.SyncAction
import al.ahgitdevelopment.municion.ui.main.formScreens
import al.ahgitdevelopment.municion.ui.main.listScreens
import al.ahgitdevelopment.municion.ui.main.syncActionFor
import al.ahgitdevelopment.municion.ui.navigation.CompraForm
import al.ahgitdevelopment.municion.ui.navigation.Compras
import al.ahgitdevelopment.municion.ui.navigation.FeedbackForm
import al.ahgitdevelopment.municion.ui.navigation.GuiaForm
import al.ahgitdevelopment.municion.ui.navigation.Guias
import al.ahgitdevelopment.municion.ui.navigation.LicenciaForm
import al.ahgitdevelopment.municion.ui.navigation.Licencias
import al.ahgitdevelopment.municion.ui.navigation.RouteClass
import al.ahgitdevelopment.municion.ui.navigation.TiradaForm
import al.ahgitdevelopment.municion.ui.navigation.Tiradas
import al.ahgitdevelopment.municion.ui.theme.MunicionTheme
import al.ahgitdevelopment.municion.ui.viewmodel.MainViewModel.SyncState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.stringResource
import al.ahgitdevelopment.municion.ui.navigation.Settings as SettingsRoute

/**
 * Unified dynamic top bar. List tabs show the app/section title + sync + settings; form/settings
 * screens show a back arrow + title. (The Android launcher-logo navigation icon was dropped in
 * the KMP migration — that drawable is app-only.)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MunicionTopBar(
    currentScreen: RouteClass?,
    modifier: Modifier = Modifier,
    syncState: SyncState = SyncState.Idle,
    onSyncClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onBackClick: () -> Unit = {},
    formTitle: String? = null,
) {
    val isListScreen = currentScreen in listScreens
    val isFormScreen = currentScreen in formScreens
    val isSettings = currentScreen == SettingsRoute::class

    when {
        isListScreen -> ListTopBar(currentScreen, syncState, onSyncClick, onSettingsClick, modifier)
        isFormScreen || isSettings -> FormTopBar(formTitle ?: getFormTitle(currentScreen), onBackClick, modifier)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ListTopBar(
    currentScreen: RouteClass?,
    syncState: SyncState,
    onSyncClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TopAppBar(
        title = {
            Column {
                Text(stringResource(Res.string.app_name))
                Text(text = getSectionTitle(currentScreen), fontSize = 13.sp, fontWeight = FontWeight.Normal)
            }
        },
        modifier = modifier,
        actions = {
            SyncButton(syncing = syncActionFor(syncState) == SyncAction.PROGRESS, onClick = onSyncClick)
            IconButton(onClick = onSettingsClick) {
                Icon(Icons.Default.Settings, contentDescription = stringResource(Res.string.action_settings))
            }
        },
        colors = topAppBarColors(),
        windowInsets = TopAppBarDefaults.windowInsets,
    )
}

/**
 * The sync action keeps its place while a sync runs: the icon spins (the arrows of [Icons.Default.Sync]
 * point counter-clockwise) and the button is disabled so a second sync cannot start, without dimming it.
 *
 * The icon turns in whole turns, and a tap always gives at least one: a sync served from the Firebase
 * cache can end before the next frame (11–50 ms measured on iOS), so [syncing] alone may never be drawn
 * as true. A turn that has started always finishes, so the icon never jumps back when the sync ends.
 */
@Composable
private fun SyncButton(
    syncing: Boolean,
    onClick: () -> Unit,
) {
    val rotation = remember { Animatable(0f) }
    val isSyncing by rememberUpdatedState(syncing)
    var tapped by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        // Not keyed on [syncing]: the end of the sync must not cancel the turn in progress.
        snapshotFlow { isSyncing || tapped }.collect { spin ->
            if (spin) {
                do {
                    rotation.snapTo(0f)
                    rotation.animateTo(-360f, tween(durationMillis = 1_000, easing = LinearEasing))
                } while (isSyncing)
                rotation.snapTo(0f)
                tapped = false
            }
        }
    }
    IconButton(
        onClick = {
            tapped = true
            onClick()
        },
        enabled = !syncing,
        colors = IconButtonDefaults.iconButtonColors(disabledContentColor = LocalContentColor.current),
    ) {
        Icon(
            imageVector = Icons.Default.Sync,
            contentDescription = stringResource(if (syncing) Res.string.action_syncing else Res.string.action_sync),
            // Read in the draw phase: the spin does not recompose the bar.
            modifier = Modifier.graphicsLayer { rotationZ = rotation.value },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FormTopBar(
    title: String,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TopAppBar(
        title = { Text(title) },
        modifier = modifier,
        navigationIcon = {
            IconButton(onClick = onBackClick) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Res.string.action_back))
            }
        },
        colors = topAppBarColors(),
        windowInsets = TopAppBarDefaults.windowInsets,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun topAppBarColors() =
    TopAppBarDefaults.topAppBarColors(
        containerColor = MaterialTheme.colorScheme.primary,
        titleContentColor = MaterialTheme.colorScheme.onPrimary,
        navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
        actionIconContentColor = MaterialTheme.colorScheme.onPrimary,
    )

@Composable
private fun getSectionTitle(screen: RouteClass?): String =
    when (screen) {
        Licencias::class -> stringResource(Res.string.section_licencias_title)
        Guias::class -> stringResource(Res.string.section_guias_title)
        Compras::class -> stringResource(Res.string.section_compras_title)
        Tiradas::class -> stringResource(Res.string.section_competiciones_title)
        else -> ""
    }

@Composable
private fun getFormTitle(screen: RouteClass?): String =
    when (screen) {
        SettingsRoute::class -> stringResource(Res.string.title_settings)
        LicenciaForm::class -> stringResource(Res.string.title_license)
        GuiaForm::class -> stringResource(Res.string.title_guide)
        CompraForm::class -> stringResource(Res.string.title_purchase)
        TiradaForm::class -> stringResource(Res.string.title_competition)
        FeedbackForm::class -> stringResource(Res.string.feedback_title)
        else -> ""
    }

@Preview
@Composable
private fun PreviewMunicionTopBarListAfterError() {
    MunicionTheme {
        MunicionTopBar(currentScreen = Licencias::class, syncState = SyncState.Error)
    }
}

@Preview
@Composable
private fun PreviewMunicionTopBarListSyncing() {
    MunicionTheme {
        MunicionTopBar(currentScreen = Licencias::class, syncState = SyncState.Syncing)
    }
}

@Preview
@Composable
private fun PreviewMunicionTopBarForm() {
    MunicionTheme {
        MunicionTopBar(currentScreen = LicenciaForm::class)
    }
}
