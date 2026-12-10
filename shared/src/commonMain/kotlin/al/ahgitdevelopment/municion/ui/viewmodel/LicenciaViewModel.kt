package al.ahgitdevelopment.municion.ui.viewmodel

import al.ahgitdevelopment.municion.data.local.room.entities.Licencia
import al.ahgitdevelopment.municion.data.repository.LicenciaRepository
import al.ahgitdevelopment.municion.domain.usecase.LicenseReminders
import al.ahgitdevelopment.municion.firebase.CrashReporter
import al.ahgitdevelopment.municion.firebase.CurrentUserIdProvider
import al.ahgitdevelopment.municion.resources.Res
import al.ahgitdevelopment.municion.resources.error_delete
import al.ahgitdevelopment.municion.resources.licencia_deleted
import al.ahgitdevelopment.municion.ui.UiText
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource

class LicenciaViewModel(
    private val licenciaRepository: LicenciaRepository,
    private val currentUserId: CurrentUserIdProvider,
    private val crashReporter: CrashReporter,
    private val licenseReminders: LicenseReminders,
) : ViewModel() {
    /** `null` until the database answers for the first time: the list must not look empty before. */
    val licencias: StateFlow<List<Licencia>?> =
        licenciaRepository.licencias
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val needsAttentionCount: StateFlow<Int> =
        licenciaRepository.needsAttentionCount
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _uiState = MutableStateFlow<EntityUiState>(EntityUiState.Idle)
    val uiState: StateFlow<EntityUiState> = _uiState.asStateFlow()

    fun deleteLicencia(licencia: Licencia) =
        run(Res.string.licencia_deleted) {
            licenciaRepository.deleteLicencia(licencia, currentUserId.currentUserId()).getOrThrow()
            // Best-effort: remove the expiry reminders too.
            licenseReminders.cancel(licencia)
        }

    fun resetUiState() {
        _uiState.value = EntityUiState.Idle
    }

    private fun run(
        successMessage: StringResource,
        block: suspend () -> Unit,
    ) {
        viewModelScope.launch {
            _uiState.value = EntityUiState.Loading
            _uiState.value =
                try {
                    block()
                    EntityUiState.Success(UiText(successMessage))
                } catch (e: Exception) {
                    crashReporter.recordException(e)
                    EntityUiState.Error(UiText(Res.string.error_delete))
                }
        }
    }
}
