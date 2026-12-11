package al.ahgitdevelopment.municion.ui.forms.tirada

import al.ahgitdevelopment.municion.resources.Res
import al.ahgitdevelopment.municion.resources.categoria_tirada
import al.ahgitdevelopment.municion.resources.fecha
import al.ahgitdevelopment.municion.resources.label_category
import al.ahgitdevelopment.municion.resources.label_description
import al.ahgitdevelopment.municion.resources.label_score
import al.ahgitdevelopment.municion.resources.label_tirada_localizacion
import al.ahgitdevelopment.municion.resources.lbl_modalidad_tirada
import al.ahgitdevelopment.municion.resources.modalidad_tirada
import al.ahgitdevelopment.municion.resources.tirada_score_max
import al.ahgitdevelopment.municion.ui.components.DatePickerField
import al.ahgitdevelopment.municion.ui.components.DropdownField
import al.ahgitdevelopment.municion.ui.components.FabClearance
import al.ahgitdevelopment.municion.ui.forms.FormUiState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun TiradaFormScreen(
    tiradaId: Int?,
    onSaved: (message: String) -> Unit,
    snackbarHostState: SnackbarHostState,
    onRegisterSaveCallback: ((() -> Unit)?) -> Unit,
    viewModel: TiradaFormViewModel = koinViewModel(),
) {
    LaunchedEffect(tiradaId) { viewModel.initialize(tiradaId) }
    DisposableEffect(Unit) {
        onRegisterSaveCallback { viewModel.save() }
        onDispose { onRegisterSaveCallback(null) }
    }

    val state by viewModel.state.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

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

    val categorias = stringArrayResource(Res.array.categoria_tirada)
    val modalidades = stringArrayResource(Res.array.modalidad_tirada)

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = FabClearance),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedTextField(
            value = state.descripcion,
            onValueChange = viewModel::onDescripcion,
            label = { Text(stringResource(Res.string.label_description)) },
            isError = state.descripcionError != null,
            supportingText = state.descripcionError?.let { { Text(it.resolve()) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = state.localizacion,
            onValueChange = viewModel::onLocalizacion,
            label = { Text(stringResource(Res.string.label_tirada_localizacion)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        DropdownField(
            label = stringResource(Res.string.label_category),
            options = categorias.toList(),
            selectedOption = state.categoria,
            onOptionSelected = viewModel::onCategoria,
        )

        DropdownField(
            label = stringResource(Res.string.lbl_modalidad_tirada),
            options = modalidades.toList(),
            selectedOption = state.modalidad,
            onOptionSelected = viewModel::onModalidad,
        )

        DatePickerField(
            label = stringResource(Res.string.fecha),
            value = state.fecha,
            error = state.fechaError?.resolve(),
            onValueChange = viewModel::onFecha,
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = state.puntuacion,
            onValueChange = viewModel::onPuntuacion,
            label = { Text(stringResource(Res.string.label_score)) },
            supportingText = { Text(stringResource(Res.string.tirada_score_max, state.maxPuntuacion)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
