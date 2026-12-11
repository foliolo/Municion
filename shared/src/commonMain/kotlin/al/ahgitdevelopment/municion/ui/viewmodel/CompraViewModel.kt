package al.ahgitdevelopment.municion.ui.viewmodel

import al.ahgitdevelopment.municion.data.local.room.entities.Compra
import al.ahgitdevelopment.municion.data.repository.CompraRepository
import al.ahgitdevelopment.municion.domain.usecase.DeleteCompraOutcome
import al.ahgitdevelopment.municion.domain.usecase.DeleteCompraUseCase
import al.ahgitdevelopment.municion.firebase.CrashReporter
import al.ahgitdevelopment.municion.firebase.CurrentUserIdProvider
import al.ahgitdevelopment.municion.resources.Res
import al.ahgitdevelopment.municion.resources.compra_deleted
import al.ahgitdevelopment.municion.resources.error_delete
import al.ahgitdevelopment.municion.resources.purchase_deleted_quota_unchanged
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

class CompraViewModel(
    private val compraRepository: CompraRepository,
    private val deleteCompraUseCase: DeleteCompraUseCase,
    private val currentUserId: CurrentUserIdProvider,
    private val crashReporter: CrashReporter,
) : ViewModel() {
    /** `null` until the database answers for the first time: the list must not look empty before. */
    val compras: StateFlow<List<Compra>?> =
        compraRepository.compras
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val needsAttentionCount: StateFlow<Int> =
        compraRepository.needsAttentionCount
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _uiState = MutableStateFlow<EntityUiState>(EntityUiState.Idle)
    val uiState: StateFlow<EntityUiState> = _uiState.asStateFlow()

    fun deleteCompra(compra: Compra) =
        launchOperation {
            EntityUiState.Success(deleteCompraUseCase(compra, currentUserId.currentUserId()).getOrThrow().message())
        }

    fun resetUiState() {
        _uiState.value = EntityUiState.Idle
    }

    private fun launchOperation(block: suspend () -> EntityUiState) {
        viewModelScope.launch {
            _uiState.value = EntityUiState.Loading
            _uiState.value =
                try {
                    block()
                } catch (e: Exception) {
                    crashReporter.recordException(e)
                    EntityUiState.Error(UiText(Res.string.error_delete))
                }
        }
    }
}

/** The notice shown instead of the plain "deleted" message, if the deletion needs one. */
internal fun DeleteCompraOutcome.notice(): StringResource? =
    when (this) {
        DeleteCompraOutcome.Deleted -> null
        DeleteCompraOutcome.DeletedWithoutQuota -> Res.string.purchase_deleted_quota_unchanged
    }

/** The message a deletion shows: its notice, if it needs one, or the plain "deleted". */
internal fun DeleteCompraOutcome.message(): UiText = UiText(notice() ?: Res.string.compra_deleted)
