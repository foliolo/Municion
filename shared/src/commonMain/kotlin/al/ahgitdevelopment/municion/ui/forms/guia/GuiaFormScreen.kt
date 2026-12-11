package al.ahgitdevelopment.municion.ui.forms.guia

import al.ahgitdevelopment.municion.resources.Res
import al.ahgitdevelopment.municion.resources.apodo
import al.ahgitdevelopment.municion.resources.calibre
import al.ahgitdevelopment.municion.resources.calibres
import al.ahgitdevelopment.municion.resources.error_gastado_below_purchases
import al.ahgitdevelopment.municion.resources.label_annual_quota
import al.ahgitdevelopment.municion.resources.label_custom_quota
import al.ahgitdevelopment.municion.resources.label_guide_number
import al.ahgitdevelopment.municion.resources.label_second_caliber
import al.ahgitdevelopment.municion.resources.label_spent_ammunition
import al.ahgitdevelopment.municion.resources.label_weapon_number
import al.ahgitdevelopment.municion.resources.label_weapon_photo
import al.ahgitdevelopment.municion.resources.label_weapon_type
import al.ahgitdevelopment.municion.resources.marca
import al.ahgitdevelopment.municion.resources.modelo
import al.ahgitdevelopment.municion.resources.tipo_armas
import al.ahgitdevelopment.municion.ui.components.DropdownField
import al.ahgitdevelopment.municion.ui.components.FabClearance
import al.ahgitdevelopment.municion.ui.components.ImagePickerField
import al.ahgitdevelopment.municion.ui.forms.FormUiState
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun GuiaFormScreen(
    guiaId: Int?,
    tipoLicencia: Int,
    onSaved: (message: String) -> Unit,
    snackbarHostState: SnackbarHostState,
    onRegisterSaveCallback: ((() -> Unit)?) -> Unit,
    viewModel: GuiaFormViewModel = koinViewModel(),
) {
    LaunchedEffect(guiaId) { viewModel.initialize(guiaId, tipoLicencia) }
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

    val tiposArma = stringArrayResource(Res.array.tipo_armas)
    val calibres = stringArrayResource(Res.array.calibres)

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
            label = stringResource(Res.string.label_weapon_photo),
        )

        DropdownField(
            label = stringResource(Res.string.label_weapon_type),
            options = tiposArma.toList(),
            selectedOption = tiposArma.getOrElse(state.tipoArma) { "" },
            onOptionSelected = { viewModel.onTipoArma(tiposArma.indexOf(it).coerceAtLeast(0)) },
        )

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
            value = state.modelo,
            onValueChange = viewModel::onModelo,
            label = { Text(stringResource(Res.string.modelo)) },
            isError = state.modeloError != null,
            supportingText = state.modeloError?.let { { Text(it.resolve()) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = state.apodo,
            onValueChange = viewModel::onApodo,
            label = { Text(stringResource(Res.string.apodo)) },
            isError = state.apodoError != null,
            supportingText = state.apodoError?.let { { Text(it.resolve()) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        DropdownField(
            label = stringResource(Res.string.calibre),
            options = calibres.toList(),
            selectedOption = state.calibre1,
            error = state.calibre1Error?.resolve(),
            onOptionSelected = viewModel::onCalibre1,
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Checkbox(checked = state.showCalibre2, onCheckedChange = viewModel::onShowCalibre2)
            Text(stringResource(Res.string.label_second_caliber))
        }

        if (state.showCalibre2) {
            DropdownField(
                label = stringResource(Res.string.label_second_caliber),
                options = calibres.toList(),
                selectedOption = state.calibre2,
                onOptionSelected = viewModel::onCalibre2,
            )
        }

        OutlinedTextField(
            value = state.numGuia,
            onValueChange = viewModel::onNumGuia,
            label = { Text(stringResource(Res.string.label_guide_number)) },
            isError = state.numGuiaError != null,
            supportingText = state.numGuiaError?.let { { Text(it.resolve()) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = state.numArma,
            onValueChange = viewModel::onNumArma,
            label = { Text(stringResource(Res.string.label_weapon_number)) },
            isError = state.numArmaError != null,
            supportingText = state.numArmaError?.let { { Text(it.resolve()) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Checkbox(checked = state.customCupo, onCheckedChange = viewModel::onCustomCupo)
            Text(stringResource(Res.string.label_custom_quota))
        }

        OutlinedTextField(
            value = state.cupo,
            onValueChange = viewModel::onCupo,
            label = { Text(stringResource(Res.string.label_annual_quota)) },
            isError = state.cupoError != null,
            supportingText = state.cupoError?.let { { Text(it.resolve()) } },
            enabled = state.customCupo,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        if (state.showGastado) {
            OutlinedTextField(
                value = state.gastado,
                onValueChange = viewModel::onGastado,
                label = { Text(stringResource(Res.string.label_spent_ammunition)) },
                isError = state.gastadoError != null,
                supportingText =
                    state.gastadoError?.let { compras ->
                        { Text(stringResource(Res.string.error_gastado_below_purchases, compras)) }
                    },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
