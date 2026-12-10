package al.ahgitdevelopment.municion.ui.licencias

import al.ahgitdevelopment.municion.ads.NativeAdHandle
import al.ahgitdevelopment.municion.ads.NativeAdManager
import al.ahgitdevelopment.municion.ads.itemsWithNativeAds
import al.ahgitdevelopment.municion.data.local.room.entities.Licencia
import al.ahgitdevelopment.municion.resources.Res
import al.ahgitdevelopment.municion.resources.data_quality_licencias
import al.ahgitdevelopment.municion.resources.dialog_delete_license_message
import al.ahgitdevelopment.municion.resources.dialog_delete_license_title
import al.ahgitdevelopment.municion.resources.empty_no_licenses
import al.ahgitdevelopment.municion.ui.components.DataQualityBanner
import al.ahgitdevelopment.municion.ui.components.DeleteConfirmationDialog
import al.ahgitdevelopment.municion.ui.components.FabClearance
import al.ahgitdevelopment.municion.ui.components.ListPhaseContent
import al.ahgitdevelopment.municion.ui.navigation.LicenciaForm
import al.ahgitdevelopment.municion.ui.theme.MunicionTheme
import al.ahgitdevelopment.municion.ui.viewmodel.EntityUiState
import al.ahgitdevelopment.municion.ui.viewmodel.LicenciaViewModel
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/** Stateful Licencias content (no Scaffold — TopBar/BottomBar/FAB live in MainScreen). */
@Composable
fun LicenciasContent(
    navController: NavHostController,
    snackbarHostState: SnackbarHostState,
    isSyncing: Boolean,
    viewModel: LicenciaViewModel = koinViewModel(),
) {
    val licencias by viewModel.licencias.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val needsAttentionCount by viewModel.needsAttentionCount.collectAsStateWithLifecycle()
    val nativeAdManager = koinInject<NativeAdManager>()
    val nativeAds by nativeAdManager.nativeAds.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { nativeAdManager.loadAds() }

    var licenciaToDelete by remember { mutableStateOf<Licencia?>(null) }

    LaunchedEffect(uiState) {
        when (val s = uiState) {
            is EntityUiState.Success -> {
                snackbarHostState.showSnackbar(s.message.load())
                viewModel.resetUiState()
            }
            is EntityUiState.Error -> {
                snackbarHostState.showSnackbar(s.message.load())
                viewModel.resetUiState()
            }
            else -> Unit
        }
    }

    licenciaToDelete?.let { licencia ->
        DeleteConfirmationDialog(
            title = stringResource(Res.string.dialog_delete_license_title),
            message = stringResource(Res.string.dialog_delete_license_message, licencia.numLicencia),
            onConfirm = {
                viewModel.deleteLicencia(licencia)
                licenciaToDelete = null
            },
            onDismiss = { licenciaToDelete = null },
        )
    }

    LicenciasListContent(
        licencias = licencias,
        isSyncing = isSyncing,
        nativeAds = nativeAds,
        needsAttentionCount = needsAttentionCount,
        onItemClick = { navController.navigate(LicenciaForm(licenciaId = it.id)) },
        onDeleteClick = { licenciaToDelete = it },
    )
}

@Composable
fun LicenciasListContent(
    licencias: List<Licencia>?,
    onItemClick: (Licencia) -> Unit,
    onDeleteClick: (Licencia) -> Unit,
    isSyncing: Boolean,
    nativeAds: List<NativeAdHandle> = emptyList(),
    needsAttentionCount: Int = 0,
    modifier: Modifier = Modifier,
) {
    ListPhaseContent(
        items = licencias,
        emptyMessage = stringResource(Res.string.empty_no_licenses),
        modifier = modifier,
        isSyncing = isSyncing,
    ) { loaded ->
        LazyColumn(
            modifier = modifier.fillMaxSize().padding(horizontal = 8.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = FabClearance),
        ) {
            if (needsAttentionCount > 0) {
                item(key = "data_quality_banner") {
                    DataQualityBanner(count = needsAttentionCount, message = Res.plurals.data_quality_licencias)
                }
            }
            itemsWithNativeAds(items = loaded, nativeAds = nativeAds, key = { it.id }) { licencia ->
                LicenciaItem(
                    licencia = licencia,
                    onClick = { onItemClick(licencia) },
                    onDelete = { onDeleteClick(licencia) },
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            }
        }
    }
}

@Preview
@Composable
private fun PreviewLicenciasListContent() {
    MunicionTheme {
        Surface {
            LicenciasListContent(
                licencias =
                    listOf(
                        Licencia(
                            id = 1,
                            tipo = 4,
                            edad = 42,
                            fechaExpedicion = "15/03/2021",
                            fechaCaducidad = "15/03/2031",
                            numLicencia = "12345678-D",
                        ),
                        Licencia(
                            id = 2,
                            tipo = 9,
                            edad = 42,
                            fechaExpedicion = "02/01/2026",
                            fechaCaducidad = "02/01/2027",
                            numLicencia = "FED-2026-0412",
                        ),
                    ),
                onItemClick = {},
                onDeleteClick = {},
                isSyncing = false,
                needsAttentionCount = 1,
            )
        }
    }
}
