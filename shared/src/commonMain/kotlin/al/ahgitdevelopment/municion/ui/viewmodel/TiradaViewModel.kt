package al.ahgitdevelopment.municion.ui.viewmodel

import al.ahgitdevelopment.municion.data.local.room.entities.Tirada
import al.ahgitdevelopment.municion.data.repository.TiradaRepository
import al.ahgitdevelopment.municion.firebase.CrashReporter
import al.ahgitdevelopment.municion.firebase.CurrentUserIdProvider
import al.ahgitdevelopment.municion.resources.Res
import al.ahgitdevelopment.municion.resources.error_delete
import al.ahgitdevelopment.municion.resources.tirada_deleted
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

class TiradaViewModel(
    private val tiradaRepository: TiradaRepository,
    private val currentUserId: CurrentUserIdProvider,
    private val crashReporter: CrashReporter,
) : ViewModel() {
    /** `null` until the database answers for the first time: the list must not look empty before. */
    val tiradas: StateFlow<List<Tirada>?> =
        tiradaRepository.tiradas
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val needsAttentionCount: StateFlow<Int> =
        tiradaRepository.needsAttentionCount
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _uiState = MutableStateFlow<EntityUiState>(EntityUiState.Idle)
    val uiState: StateFlow<EntityUiState> = _uiState.asStateFlow()

    fun deleteTirada(tirada: Tirada) =
        run(Res.string.tirada_deleted) {
            tiradaRepository.deleteTirada(tirada, currentUserId.currentUserId()).getOrThrow()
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
