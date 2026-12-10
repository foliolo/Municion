package al.ahgitdevelopment.municion.ui.tiradas

import al.ahgitdevelopment.municion.ads.NativeAdHandle
import al.ahgitdevelopment.municion.ads.NativeAdManager
import al.ahgitdevelopment.municion.ads.itemsWithNativeAds
import al.ahgitdevelopment.municion.data.local.room.entities.Tirada
import al.ahgitdevelopment.municion.resources.Res
import al.ahgitdevelopment.municion.resources.data_quality_tiradas
import al.ahgitdevelopment.municion.resources.dialog_delete_competition_message
import al.ahgitdevelopment.municion.resources.dialog_delete_competition_title
import al.ahgitdevelopment.municion.resources.empty_no_competitions
import al.ahgitdevelopment.municion.ui.components.DataQualityBanner
import al.ahgitdevelopment.municion.ui.components.DeleteConfirmationDialog
import al.ahgitdevelopment.municion.ui.components.FabClearance
import al.ahgitdevelopment.municion.ui.components.ListPhaseContent
import al.ahgitdevelopment.municion.ui.navigation.TiradaForm
import al.ahgitdevelopment.municion.ui.theme.MunicionTheme
import al.ahgitdevelopment.municion.ui.viewmodel.EntityUiState
import al.ahgitdevelopment.municion.ui.viewmodel.TiradaViewModel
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

/** Stateful Tiradas content (no Scaffold — TopBar/BottomBar/FAB live in MainScreen). */
@Composable
fun TiradasContent(
    navController: NavHostController,
    snackbarHostState: SnackbarHostState,
    isSyncing: Boolean,
    viewModel: TiradaViewModel = koinViewModel(),
) {
    val tiradas by viewModel.tiradas.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val needsAttentionCount by viewModel.needsAttentionCount.collectAsStateWithLifecycle()
    val nativeAdManager = koinInject<NativeAdManager>()
    val nativeAds by nativeAdManager.nativeAds.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { nativeAdManager.loadAds() }

    var tiradaToDelete by remember { mutableStateOf<Tirada?>(null) }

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

    tiradaToDelete?.let { tirada ->
        DeleteConfirmationDialog(
            title = stringResource(Res.string.dialog_delete_competition_title),
            message = stringResource(Res.string.dialog_delete_competition_message, tirada.descripcion),
            onConfirm = {
                viewModel.deleteTirada(tirada)
                tiradaToDelete = null
            },
            onDismiss = { tiradaToDelete = null },
        )
    }

    TiradasListContent(
        tiradas = tiradas,
        isSyncing = isSyncing,
        nativeAds = nativeAds,
        needsAttentionCount = needsAttentionCount,
        onItemClick = { navController.navigate(TiradaForm(tiradaId = it.id)) },
        onDeleteClick = { tiradaToDelete = it },
    )
}

@Composable
fun TiradasListContent(
    tiradas: List<Tirada>?,
    onItemClick: (Tirada) -> Unit,
    onDeleteClick: (Tirada) -> Unit,
    isSyncing: Boolean,
    nativeAds: List<NativeAdHandle> = emptyList(),
    needsAttentionCount: Int = 0,
    modifier: Modifier = Modifier,
) {
    ListPhaseContent(
        items = tiradas,
        emptyMessage = stringResource(Res.string.empty_no_competitions),
        modifier = modifier,
        isSyncing = isSyncing,
    ) { loaded ->
        LazyColumn(
            modifier = modifier.fillMaxSize().padding(horizontal = 8.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = FabClearance),
        ) {
            if (needsAttentionCount > 0) {
                item(key = "data_quality_banner") {
                    DataQualityBanner(count = needsAttentionCount, message = Res.plurals.data_quality_tiradas)
                }
            }
            itemsWithNativeAds(items = loaded, nativeAds = nativeAds, key = { it.id }) { tirada ->
                TiradaItem(
                    tirada = tirada,
                    onClick = { onItemClick(tirada) },
                    onDelete = { onDeleteClick(tirada) },
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            }
        }
    }
}

@Preview
@Composable
private fun PreviewTiradasListContent() {
    MunicionTheme {
        Surface {
            TiradasListContent(
                tiradas =
                    listOf(
                        Tirada(
                            id = 1,
                            descripcion = "Liga autonómica, 3ª tirada",
                            localizacion = "Club de Tiro Somosaguas",
                            modalidad = Tirada.MODALIDAD_PRECISION,
                            fecha = "23/11/2026",
                            puntuacion = 532,
                        ),
                        Tirada(
                            id = 2,
                            descripcion = "Open IPSC Madrid",
                            modalidad = Tirada.MODALIDAD_IPSC,
                            fecha = "05/10/2026",
                            puntuacion = 87,
                        ),
                    ),
                onItemClick = {},
                onDeleteClick = {},
                isSyncing = false,
                needsAttentionCount = 2,
            )
        }
    }
}
