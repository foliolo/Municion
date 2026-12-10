package al.ahgitdevelopment.municion.ui.forms.compra

import al.ahgitdevelopment.municion.resources.Res
import al.ahgitdevelopment.municion.resources.calibre
import al.ahgitdevelopment.municion.resources.fecha
import al.ahgitdevelopment.municion.resources.info_available_quota
import al.ahgitdevelopment.municion.resources.label_ammunition_type
import al.ahgitdevelopment.municion.resources.label_price_eur
import al.ahgitdevelopment.municion.resources.label_purchase_photo
import al.ahgitdevelopment.municion.resources.label_purchase_place
import al.ahgitdevelopment.municion.resources.label_second_caliber
import al.ahgitdevelopment.municion.resources.lugar_compra
import al.ahgitdevelopment.municion.resources.marca
import al.ahgitdevelopment.municion.resources.peso_municion
import al.ahgitdevelopment.municion.resources.purchase_guia_missing
import al.ahgitdevelopment.municion.resources.unidades
import al.ahgitdevelopment.municion.ui.components.DatePickerField
import al.ahgitdevelopment.municion.ui.components.DropdownField
import al.ahgitdevelopment.municion.ui.components.FabClearance
import al.ahgitdevelopment.municion.ui.components.ImagePickerField
import al.ahgitdevelopment.municion.ui.forms.FormUiState
import al.ahgitdevelopment.municion.ui.theme.MunicionTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun CompraFormScreen(
    compraId: Int?,
    guiaId: Int?,
    onSaved: (message: String) -> Unit,
    snackbarHostState: SnackbarHostState,
    onRegisterSaveCallback: ((() -> Unit)?) -> Unit,
    viewModel: CompraFormViewModel = koinViewModel(),
) {
    val lugarCompra = stringArrayResource(Res.array.lugar_compra)
    LaunchedEffect(compraId, guiaId) { viewModel.initialize(compraId, guiaId, lugarCompra) }
    DisposableEffect(Unit) {
        onRegisterSaveCallback { viewModel.save() }
        onDispose { onRegisterSaveCallback(null) }
    }

    val state by viewModel.state.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pickedImage by viewModel.pickedImage.collectAsStateWithLifecycle()

    LaunchedEffect(uiState) {
        when (val s = uiState) {
            is FormUiState.Saved -> {
                val message = s.message.load()
                // Back to the list at once: MainScreen shows the message over it.
                viewModel.resetUiState()
                onSaved(message)
            }
            is FormUiState.Error -> {
                snackbarHostState.showSnackbar(s.message.load())
                viewModel.resetUiState()
            }
            else -> Unit
        }
    }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = FabClearance),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ImagePickerField(
            currentImageUrl = state.fotoUrl ?: state.imagePath,
            pickedBytes = pickedImage,
            isBusy = uiState is FormUiState.Saving,
            onPick = viewModel::onImagePicked,
            onRemove = viewModel::onImageRemoved,
            label = stringResource(Res.string.label_purchase_photo),
        )

        CompraQuotaInfo(state)

        // Calibre 1 (inherited from the guía, read-only)
        OutlinedTextField(
            value = state.calibre1,
            onValueChange = {},
            label = { Text(stringResource(Res.string.calibre)) },
            isError = state.calibre1Error != null,
            supportingText = state.calibre1Error?.let { { Text(it.resolve()) } },
            enabled = false,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Checkbox(checked = state.showCalibre2, onCheckedChange = null, enabled = false)
            Text(stringResource(Res.string.label_second_caliber))
        }

        if (state.showCalibre2) {
            OutlinedTextField(
                value = state.calibre2,
                onValueChange = {},
                label = { Text(stringResource(Res.string.label_second_caliber)) },
                enabled = false,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        OutlinedTextField(
            value = state.marca,
            onValueChange = viewModel::onMarca,
            label = { Text(stringResource(Res.string.marca)) },
            isError = state.marcaError != null,
            supportingText = state.marcaError?.let { { Text(it.resolve()) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = state.tipo,
            onValueChange = viewModel::onTipo,
            label = { Text(stringResource(Res.string.label_ammunition_type)) },
            isError = state.tipoError != null,
            supportingText = state.tipoError?.let { { Text(it.resolve()) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = state.peso,
            onValueChange = viewModel::onPeso,
            label = { Text(stringResource(Res.string.peso_municion)) },
            isError = state.pesoError != null,
            supportingText = state.pesoError?.let { { Text(it.resolve()) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = state.unidades,
            onValueChange = viewModel::onUnidades,
            label = { Text(stringResource(Res.string.unidades)) },
            isError = state.unidadesError != null,
            supportingText = state.unidadesError?.let { { Text(it.resolve()) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = state.precio,
            onValueChange = viewModel::onPrecio,
            label = { Text(stringResource(Res.string.label_price_eur)) },
            isError = state.precioError != null,
            supportingText = state.precioError?.let { { Text(it.resolve()) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        DatePickerField(
            label = stringResource(Res.string.fecha),
            value = state.fecha,
            error = state.fechaError?.resolve(),
            onValueChange = viewModel::onFecha,
            modifier = Modifier.fillMaxWidth(),
        )

        DropdownField(
            label = stringResource(Res.string.label_purchase_place),
            options = lugarCompra.toList(),
            selectedOption = state.tienda,
            onOptionSelected = viewModel::onTienda,
            error = state.tiendaError?.resolve(),
        )
    }
}

/** Available quota for the purchase, or why there is none: its guía is not on this device. */
@Composable
private fun CompraQuotaInfo(
    state: CompraFormState,
    modifier: Modifier = Modifier,
) {
    if (state.guiaMissing) {
        Text(
            text = stringResource(Res.string.purchase_guia_missing),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            modifier = modifier,
        )
    } else {
        Text(
            text = stringResource(Res.string.info_available_quota, state.cupoDisponible, state.cupoTotal),
            style = MaterialTheme.typography.bodyMedium,
            color = if (state.excedeCupo) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            modifier = modifier,
        )
    }
}

@Preview
@Composable
private fun PreviewCompraQuotaInfo() {
    MunicionTheme {
        Surface {
            CompraQuotaInfo(
                CompraFormState(marca = "Fiocchi", unidades = "100", tienda = "Tienda", cupoDisponible = 500, cupoTotal = 1000),
            )
        }
    }
}

@Preview
@Composable
private fun PreviewCompraQuotaInfoGuiaMissing() {
    MunicionTheme {
        Surface {
            CompraQuotaInfo(
                CompraFormState(marca = "Fiocchi", unidades = "100", tienda = "Tienda", isEditing = true, guiaMissing = true),
            )
        }
    }
}
