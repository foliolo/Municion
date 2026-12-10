package al.ahgitdevelopment.municion.ui.main

import al.ahgitdevelopment.municion.ads.AdaptiveBanner
import al.ahgitdevelopment.municion.auth.AuthGate
import al.ahgitdevelopment.municion.resources.Res
import al.ahgitdevelopment.municion.resources.snackbar_create_guide_first
import al.ahgitdevelopment.municion.resources.snackbar_create_license_first
import al.ahgitdevelopment.municion.resources.sync_error
import al.ahgitdevelopment.municion.resources.sync_items_to_review
import al.ahgitdevelopment.municion.ui.components.MunicionBottomBar
import al.ahgitdevelopment.municion.ui.components.MunicionFAB
import al.ahgitdevelopment.municion.ui.components.MunicionTopBar
import al.ahgitdevelopment.municion.ui.compras.GuiaSelectionDialog
import al.ahgitdevelopment.municion.ui.guias.LicenciaSelectionDialog
import al.ahgitdevelopment.municion.ui.navigation.CompraForm
import al.ahgitdevelopment.municion.ui.navigation.GuiaForm
import al.ahgitdevelopment.municion.ui.navigation.LicenciaForm
import al.ahgitdevelopment.municion.ui.navigation.Login
import al.ahgitdevelopment.municion.ui.navigation.MunicionNavHost
import al.ahgitdevelopment.municion.ui.navigation.Route
import al.ahgitdevelopment.municion.ui.navigation.Settings
import al.ahgitdevelopment.municion.ui.navigation.TiradaForm
import al.ahgitdevelopment.municion.ui.viewmodel.GuiaViewModel
import al.ahgitdevelopment.municion.ui.viewmodel.MainViewModel
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.koin.compose.viewmodel.koinViewModel

/**
 * Single-Scaffold host: one TopBar/BottomBar/FAB driven by the current route; child screens are
 * content-only. The auth state decides the start destination and drives login/logout navigation.
 */
@Composable
fun MainScreen(
    gate: AuthGate,
    navController: NavHostController = rememberNavController(),
    viewModel: MainViewModel = koinViewModel(),
    guiaViewModel: GuiaViewModel = koinViewModel(),
) {
    // Computed once from the resolved session: App only composes MainScreen after it is known, and
    // later login/logout transitions go through the LaunchedEffect below. Login is a safe fallback.
    val startDestination: Route = remember { startDestinationFor(gate) ?: Login }

    val scope = rememberCoroutineScope()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val showAds by viewModel.showAds.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val screen = remember(navBackStackEntry) { currentScreen(navBackStackEntry?.destination, startDestination) }

    var formSaveCallback by remember { mutableStateOf<(() -> Unit)?>(null) }
    var showLicenciaDialog by remember { mutableStateOf(false) }
    var showGuiaDialog by remember { mutableStateOf(false) }

    val licencias by guiaViewModel.licencias.collectAsStateWithLifecycle()
    val loadedGuias by guiaViewModel.guias.collectAsStateWithLifecycle()
    val guias = loadedGuias.orEmpty()

    // Auth-driven navigation (login / logout / migration), only when the gate CHANGES. The gate that
    // chose the start destination is already on screen: navigating to it again rebuilt the login
    // behind a blank frame.
    var routedGate by remember { mutableStateOf(gate) }
    LaunchedEffect(gate) {
        val root = rootNavigationFor(previous = routedGate, current = gate)
        routedGate = gate
        if (root != null) navController.navigate(root) { popUpTo(0) { inclusive = true } }
    }
    // Initial sync when a signed-in session starts: at launch, or right after signing in. This effect
    // runs again when Android recreates the activity; the ViewModel remembers the gate and skips it.
    LaunchedEffect(gate) { viewModel.onSessionGate(gate) }

    val chrome = chromeFor(screen, hasSaveCallback = formSaveCallback != null, showAds = showAds)

    if (showLicenciaDialog) {
        LicenciaSelectionDialog(
            licencias = licencias,
            onSelect = { licencia ->
                showLicenciaDialog = false
                navController.navigate(GuiaForm(tipoLicencia = licencia.tipo))
            },
            onDismiss = { showLicenciaDialog = false },
        )
    }
    if (showGuiaDialog) {
        GuiaSelectionDialog(
            guias = guias,
            onSelect = { guia ->
                showGuiaDialog = false
                navController.navigate(CompraForm(guiaId = guia.id))
            },
            onDismiss = { showGuiaDialog = false },
        )
    }

    LaunchedEffect(syncState) {
        when (val s = syncState) {
            MainViewModel.SyncState.Error -> snackbarHostState.showSnackbar(getString(Res.string.sync_error))
            is MainViewModel.SyncState.SuccessWithParseErrors ->
                snackbarHostState.showSnackbar(getPluralString(Res.plurals.sync_items_to_review, s.parseErrorCount, s.parseErrorCount))
            else -> Unit
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            if (chrome.topBar) {
                MunicionTopBar(
                    currentScreen = screen,
                    syncState = syncState,
                    onSyncClick = { viewModel.syncFromFirebase() },
                    onSettingsClick = { navController.navigate(Settings) },
                    onBackClick = { navController.popBackStack() },
                )
            }
        },
        bottomBar = {
            Column {
                // Single persistent banner above the bottom nav, shown everywhere except the auth flow
                // (Login/Migration) and gated by the remove-ads entitlement.
                if (chrome.banner) {
                    // The bottom nav consumes the navigation-bar inset; when it is hidden (settings/forms)
                    // the banner is the bottom-most element and must apply the inset itself, otherwise the
                    // system 3-button nav bar draws on top of it.
                    AdaptiveBanner(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .then(if (chrome.bottomBar) Modifier else Modifier.navigationBarsPadding()),
                    )
                }
                AnimatedVisibility(
                    visible = chrome.bottomBar,
                    enter = slideInVertically(initialOffsetY = { it }),
                    exit = slideOutVertically(targetOffsetY = { it }),
                ) {
                    MunicionBottomBar(
                        currentScreen = screen,
                        onTabClick = { tab -> navController.navigate(tab, tabNavOptions()) },
                    )
                }
            }
        },
        floatingActionButton = {
            if (chrome.fab) {
                MunicionFAB(
                    currentScreen = screen,
                    onAddLicencia = { navController.navigate(LicenciaForm()) },
                    onAddGuia = {
                        if (licencias.isEmpty()) {
                            scope.launch { snackbarHostState.showSnackbar(getString(Res.string.snackbar_create_license_first)) }
                        } else {
                            showLicenciaDialog = true
                        }
                    },
                    onAddCompra = {
                        if (guias.isEmpty()) {
                            scope.launch { snackbarHostState.showSnackbar(getString(Res.string.snackbar_create_guide_first)) }
                        } else {
                            showGuiaDialog = true
                        }
                    },
                    onAddTirada = { navController.navigate(TiradaForm()) },
                    onSave = { formSaveCallback?.invoke() },
                    hasSaveCallback = formSaveCallback != null,
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        MunicionNavHost(
            navController = navController,
            innerPadding = innerPadding,
            snackbarHostState = snackbarHostState,
            onRegisterSaveCallback = { formSaveCallback = it },
            onFormSaved = { message ->
                navController.popBackStack()
                // This scope outlives the form, so the message stays on screen over the list.
                scope.launch { snackbarHostState.showSnackbar(message) }
            },
            isSyncing = { syncState is MainViewModel.SyncState.Syncing },
            startDestination = startDestination,
        )
    }
}
