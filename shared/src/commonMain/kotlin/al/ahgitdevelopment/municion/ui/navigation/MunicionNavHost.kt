package al.ahgitdevelopment.municion.ui.navigation

import al.ahgitdevelopment.municion.ui.auth.LoginScreen
import al.ahgitdevelopment.municion.ui.auth.MigrationScreen
import al.ahgitdevelopment.municion.ui.compras.ComprasContent
import al.ahgitdevelopment.municion.ui.forms.compra.CompraFormScreen
import al.ahgitdevelopment.municion.ui.forms.feedback.FeedbackFormScreen
import al.ahgitdevelopment.municion.ui.forms.guia.GuiaFormScreen
import al.ahgitdevelopment.municion.ui.forms.licencia.LicenciaFormScreen
import al.ahgitdevelopment.municion.ui.forms.tirada.TiradaFormScreen
import al.ahgitdevelopment.municion.ui.guias.GuiasContent
import al.ahgitdevelopment.municion.ui.licencias.LicenciasContent
import al.ahgitdevelopment.municion.ui.settings.AccountSettingsContent
import al.ahgitdevelopment.municion.ui.tiradas.TiradasContent
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute

/**
 * Single NavHost. Child screens are content-only (the Scaffold lives in MainScreen).
 * Routes carry entity ids. [isSyncing] is read inside each list destination: a captured Boolean
 * would change the graph builder and rebuild the graph on every sync start and end.
 */
@Composable
fun MunicionNavHost(
    navController: NavHostController,
    innerPadding: PaddingValues,
    snackbarHostState: SnackbarHostState,
    onRegisterSaveCallback: ((() -> Unit)?) -> Unit,
    onFormSaved: (message: String) -> Unit,
    isSyncing: () -> Boolean,
    startDestination: Route = Licencias,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        // The Scaffold's bottom slot always holds the banner/bottom-bar Column (even when empty), so its
        // inner padding never carries the IME inset. Consuming that padding and adding imePadding()
        // here shrinks every destination above the keyboard, so the scrolling forms (login, migration,
        // entity forms, feedback, settings) can bring the focused field into view. Consuming also stops
        // the nested Scaffolds of login/migration from applying the system-bar insets a second time.
        modifier =
            modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding(),
    ) {
        composable<Login> {
            LoginScreen(onLoginSuccess = {})
        }
        composable<Migration> {
            MigrationScreen(onMigrationSuccess = {})
        }
        composable<Licencias> {
            LicenciasContent(navController, snackbarHostState, isSyncing = isSyncing())
        }
        composable<Guias> {
            GuiasContent(navController, snackbarHostState, isSyncing = isSyncing())
        }
        composable<Compras> {
            ComprasContent(navController, snackbarHostState, isSyncing = isSyncing())
        }
        composable<Tiradas> {
            TiradasContent(navController, snackbarHostState, isSyncing = isSyncing())
        }
        composable<Settings> {
            AccountSettingsContent(navController, snackbarHostState)
        }
        // Forms — real screens land in the forms sub-milestone (phase 6).
        composable<LicenciaForm> { entry ->
            LicenciaFormScreen(
                licenciaId = entry.toRoute<LicenciaForm>().licenciaId,
                onSaved = onFormSaved,
                snackbarHostState = snackbarHostState,
                onRegisterSaveCallback = onRegisterSaveCallback,
            )
        }
        composable<GuiaForm> { entry ->
            val route = entry.toRoute<GuiaForm>()
            GuiaFormScreen(
                guiaId = route.guiaId,
                tipoLicencia = route.tipoLicencia,
                onSaved = onFormSaved,
                snackbarHostState = snackbarHostState,
                onRegisterSaveCallback = onRegisterSaveCallback,
            )
        }
        composable<CompraForm> { entry ->
            val route = entry.toRoute<CompraForm>()
            CompraFormScreen(
                compraId = route.compraId,
                guiaId = route.guiaId,
                onSaved = onFormSaved,
                snackbarHostState = snackbarHostState,
                onRegisterSaveCallback = onRegisterSaveCallback,
            )
        }
        composable<TiradaForm> { entry ->
            TiradaFormScreen(
                tiradaId = entry.toRoute<TiradaForm>().tiradaId,
                onSaved = onFormSaved,
                snackbarHostState = snackbarHostState,
                onRegisterSaveCallback = onRegisterSaveCallback,
            )
        }
        composable<FeedbackForm> {
            FeedbackFormScreen(
                onSaved = onFormSaved,
                snackbarHostState = snackbarHostState,
                onRegisterSaveCallback = onRegisterSaveCallback,
            )
        }
    }
}
