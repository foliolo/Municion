package al.ahgitdevelopment.municion.ui.guias

import al.ahgitdevelopment.municion.ads.NativeAdHandle
import al.ahgitdevelopment.municion.ads.NativeAdManager
import al.ahgitdevelopment.municion.ads.itemsWithNativeAds
import al.ahgitdevelopment.municion.data.local.room.entities.Guia
import al.ahgitdevelopment.municion.resources.Res
import al.ahgitdevelopment.municion.resources.data_quality_guias
import al.ahgitdevelopment.municion.resources.dialog_delete_guide_message
import al.ahgitdevelopment.municion.resources.dialog_delete_guide_title
import al.ahgitdevelopment.municion.resources.empty_no_guides
import al.ahgitdevelopment.municion.ui.components.DataQualityBanner
import al.ahgitdevelopment.municion.ui.components.DeleteConfirmationDialog
import al.ahgitdevelopment.municion.ui.components.FabClearance
import al.ahgitdevelopment.municion.ui.components.ListPhaseContent
import al.ahgitdevelopment.municion.ui.navigation.GuiaForm
import al.ahgitdevelopment.municion.ui.theme.MunicionTheme
import al.ahgitdevelopment.municion.ui.viewmodel.EntityUiState
import al.ahgitdevelopment.municion.ui.viewmodel.GuiaViewModel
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

/** Stateful Guías content (no Scaffold — TopBar/BottomBar/FAB live in MainScreen). */
@Composable
fun GuiasContent(
    navController: NavHostController,
    snackbarHostState: SnackbarHostState,
    isSyncing: Boolean,
    viewModel: GuiaViewModel = koinViewModel(),
) {
    val guias by viewModel.guias.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val needsAttentionCount by viewModel.needsAttentionCount.collectAsStateWithLifecycle()
    val nativeAdManager = koinInject<NativeAdManager>()
    val nativeAds by nativeAdManager.nativeAds.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { nativeAdManager.loadAds() }

    var guiaToDelete by remember { mutableStateOf<Guia?>(null) }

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

    guiaToDelete?.let { guia ->
        DeleteConfirmationDialog(
            title = stringResource(Res.string.dialog_delete_guide_title),
            message = stringResource(Res.string.dialog_delete_guide_message, guia.numGuia),
            onConfirm = {
                viewModel.deleteGuia(guia)
                guiaToDelete = null
            },
            onDismiss = { guiaToDelete = null },
        )
    }

    GuiasListContent(
        guias = guias,
        isSyncing = isSyncing,
        nativeAds = nativeAds,
        needsAttentionCount = needsAttentionCount,
        onItemClick = { navController.navigate(GuiaForm(guiaId = it.id)) },
        onDeleteClick = { guiaToDelete = it },
    )
}

@Composable
fun GuiasListContent(
    guias: List<Guia>?,
    onItemClick: (Guia) -> Unit,
    onDeleteClick: (Guia) -> Unit,
    isSyncing: Boolean,
    onImageClick: ((String) -> Unit)? = null,
    nativeAds: List<NativeAdHandle> = emptyList(),
    needsAttentionCount: Int = 0,
    modifier: Modifier = Modifier,
) {
    ListPhaseContent(
        items = guias,
        emptyMessage = stringResource(Res.string.empty_no_guides),
        modifier = modifier,
        isSyncing = isSyncing,
    ) { loaded ->
        LazyColumn(
            modifier = modifier.fillMaxSize().padding(horizontal = 8.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = FabClearance),
        ) {
            if (needsAttentionCount > 0) {
                item(key = "data_quality_banner") {
                    DataQualityBanner(count = needsAttentionCount, message = Res.plurals.data_quality_guias)
                }
            }
            itemsWithNativeAds(items = loaded, nativeAds = nativeAds, key = { it.id }) { guia ->
                GuiaItem(
                    guia = guia,
                    onClick = { onItemClick(guia) },
                    onDelete = { onDeleteClick(guia) },
                    onImageClick = onImageClick,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            }
        }
    }
}

@Preview
@Composable
private fun PreviewGuiasListContent() {
    MunicionTheme {
        Surface {
            GuiasListContent(
                guias =
                    listOf(
                        Guia(
                            id = 1,
                            tipoLicencia = 4,
                            marca = "Beretta",
                            modelo = "686 Silver Pigeon",
                            apodo = "Escopeta de caza",
                            tipoArma = 1,
                            calibre1 = "12/70",
                            numGuia = "G-123456",
                            numArma = "SP-98765",
                            cupo = 5000,
                            gastado = 1250,
                        ),
                        Guia(
                            id = 2,
                            tipoLicencia = 4,
                            marca = "Glock",
                            modelo = "17 Gen5",
                            apodo = "Pistola de tiro",
                            tipoArma = 0,
                            calibre1 = "9 mm Parabellum",
                            numGuia = "G-654321",
                            numArma = "GL-12345",
                            cupo = 1000,
                            gastado = 400,
                        ),
                    ),
                onItemClick = {},
                onDeleteClick = {},
                isSyncing = false,
                needsAttentionCount = 3,
            )
        }
    }
}
