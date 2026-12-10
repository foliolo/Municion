package al.ahgitdevelopment.municion.ui.forms.licencia

import al.ahgitdevelopment.municion.platform.AppPermission
import al.ahgitdevelopment.municion.platform.PermissionRequester
import al.ahgitdevelopment.municion.platform.rememberPermissionRequester
import al.ahgitdevelopment.municion.resources.Res
import al.ahgitdevelopment.municion.resources.action_allow
import al.ahgitdevelopment.municion.resources.calendar_permission_rationale
import al.ahgitdevelopment.municion.resources.calendar_permission_title
import al.ahgitdevelopment.municion.resources.categorias
import al.ahgitdevelopment.municion.resources.ccaa
import al.ahgitdevelopment.municion.resources.label_age
import al.ahgitdevelopment.municion.resources.label_autonomous_community
import al.ahgitdevelopment.municion.resources.label_category
import al.ahgitdevelopment.municion.resources.label_dni_license_number
import al.ahgitdevelopment.municion.resources.label_driving_license
import al.ahgitdevelopment.municion.resources.label_expiry_date
import al.ahgitdevelopment.municion.resources.label_issue_date
import al.ahgitdevelopment.municion.resources.label_license_photo
import al.ahgitdevelopment.municion.resources.label_license_type
import al.ahgitdevelopment.municion.resources.label_policy_number
import al.ahgitdevelopment.municion.resources.label_scale
import al.ahgitdevelopment.municion.resources.label_subscriber_number
import al.ahgitdevelopment.municion.resources.tipo_escala
import al.ahgitdevelopment.municion.resources.tipo_licencias
import al.ahgitdevelopment.municion.resources.tipo_permiso_conducir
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
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
fun LicenciaFormScreen(
    licenciaId: Int?,
    onSaved: (message: String) -> Unit,
    snackbarHostState: SnackbarHostState,
    onRegisterSaveCallback: ((() -> Unit)?) -> Unit,
    viewModel: LicenciaFormViewModel = koinViewModel(),
) {
    LaunchedEffect(licenciaId) { viewModel.initialize(licenciaId) }
    DisposableEffect(Unit) {
        onRegisterSaveCallback { viewModel.save() }
        onDispose { onRegisterSaveCallback(null) }
    }

    val state by viewModel.state.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pickedImage by viewModel.pickedImage.collectAsStateWithLifecycle()
    val calendarPermission = rememberPermissionRequester(AppPermission.CALENDAR)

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

    val tipos = stringArrayResource(Res.array.tipo_licencias)
    val escalas = stringArrayResource(Res.array.tipo_escala)
    val autonomias = stringArrayResource(Res.array.ccaa)
    val permisos = stringArrayResource(Res.array.tipo_permiso_conducir)
    val categorias = stringArrayResource(Res.array.categorias)

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = FabClearance),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CalendarPermissionPrompt(calendarPermission)

        ImagePickerField(
            currentImageUrl = state.fotoUrl,
            pickedBytes = pickedImage,
            isBusy = uiState is FormUiState.Saving,
            onPick = viewModel::onImagePicked,
            onRemove = viewModel::onImageRemoved,
            label = stringResource(Res.string.label_license_photo),
        )

        DropdownField(
            label = stringResource(Res.string.label_license_type),
            options = tipos.toList(),
            selectedOption = tipos.getOrElse(state.tipoLicencia) { "" },
            onOptionSelected = { viewModel.onTipo(tipos.indexOf(it).coerceAtLeast(0)) },
        )

        OutlinedTextField(
            value = state.numLicencia,
            onValueChange = viewModel::onNumLicencia,
            label = { Text(stringResource(Res.string.label_dni_license_number)) },
            isError = state.numLicenciaError != null,
            supportingText = state.numLicenciaError?.let { { Text(it.resolve()) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        DatePickerField(
            label = stringResource(Res.string.label_issue_date),
            value = state.fechaExpedicion,
            error = state.fechaExpedicionError?.resolve(),
            onValueChange = viewModel::onFechaExpedicion,
            modifier = Modifier.fillMaxWidth(),
        )

        if (state.showFechaCaducidad) {
            DatePickerField(
                label = stringResource(Res.string.label_expiry_date),
                value = state.fechaCaducidad,
                error = null,
                onValueChange = viewModel::onFechaCaducidad,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (state.showEscala) {
            DropdownField(
                label = stringResource(Res.string.label_scale),
                options = escalas.toList(),
                selectedOption = escalas.getOrElse(state.escala) { "" },
                onOptionSelected = { viewModel.onEscala(escalas.indexOf(it).coerceAtLeast(0)) },
            )
        }

        if (state.showCategoria) {
            DropdownField(
                label = stringResource(Res.string.label_category),
                options = categorias.toList(),
                selectedOption = categorias.getOrElse(state.categoria) { "" },
                onOptionSelected = { viewModel.onCategoria(categorias.indexOf(it).coerceAtLeast(0)) },
            )
        }

        if (state.showAutonomia) {
            DropdownField(
                label = stringResource(Res.string.label_autonomous_community),
                options = autonomias.toList(),
                selectedOption = autonomias.getOrElse(state.autonomia) { "" },
                onOptionSelected = { viewModel.onAutonomia(autonomias.indexOf(it).coerceAtLeast(0)) },
            )
        }

        if (state.showNumAbonado) {
            OutlinedTextField(
                value = state.numAbonado,
                onValueChange = viewModel::onNumAbonado,
                label = { Text(stringResource(Res.string.label_subscriber_number)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (state.showNumSeguro) {
            OutlinedTextField(
                value = state.numSeguro,
                onValueChange = viewModel::onNumSeguro,
                label = { Text(stringResource(Res.string.label_policy_number)) },
                isError = state.numSeguroError != null,
                supportingText = state.numSeguroError?.let { { Text(it.resolve()) } },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (state.showPermisoConducir) {
            DropdownField(
                label = stringResource(Res.string.label_driving_license),
                options = permisos.toList(),
                selectedOption = permisos.getOrElse(state.tipoPermisoConducir) { "" },
                onOptionSelected = { viewModel.onTipoPermiso(permisos.indexOf(it).coerceAtLeast(0)) },
            )
        }

        if (state.showEdad) {
            OutlinedTextField(
                value = state.edad,
                onValueChange = viewModel::onEdad,
                label = { Text(stringResource(Res.string.label_age)) },
                isError = state.edadError != null,
                supportingText = state.edadError?.let { { Text(it.resolve()) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * Shown only when calendar access is missing: explains why it is needed and asks for it (on iOS,
 * opens Settings once the user has denied it). Once granted, saving the licence creates the
 * expiry reminders.
 */
@Composable
private fun CalendarPermissionPrompt(requester: PermissionRequester) {
    if (!requester.isGranted) CalendarPermissionCard(onAllow = requester::request)
}

@Composable
private fun CalendarPermissionCard(
    onAllow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(Res.string.calendar_permission_title), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(Res.string.calendar_permission_rationale), style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = onAllow) { Text(stringResource(Res.string.action_allow)) }
        }
    }
}

@Preview
@Composable
private fun PreviewCalendarPermissionCard() {
    MunicionTheme {
        Surface {
            CalendarPermissionCard(onAllow = {}, modifier = Modifier.padding(16.dp))
        }
    }
}
