package al.ahgitdevelopment.municion.ui.viewmodel

import al.ahgitdevelopment.municion.data.local.room.entities.Compra
import al.ahgitdevelopment.municion.data.repository.CompraRepository
import al.ahgitdevelopment.municion.domain.usecase.CreateCompraUseCase
import al.ahgitdevelopment.municion.domain.usecase.DeleteCompraOutcome
import al.ahgitdevelopment.municion.domain.usecase.DeleteCompraUseCase
import al.ahgitdevelopment.municion.domain.usecase.UpdateCompraUseCase
import al.ahgitdevelopment.municion.firebase.CrashReporter
import al.ahgitdevelopment.municion.firebase.CurrentUserIdProvider
import al.ahgitdevelopment.municion.resources.Res
import al.ahgitdevelopment.municion.resources.purchase_deleted_quota_unchanged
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
    private val createCompraUseCase: CreateCompraUseCase,
    private val updateCompraUseCase: UpdateCompraUseCase,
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

    /** Shown instead of the success message when a deletion could not adjust the quota. */
    private val _deleteNotice = MutableStateFlow<StringResource?>(null)
    val deleteNotice: StateFlow<StringResource?> = _deleteNotice.asStateFlow()

    fun createCompra(compra: Compra) =
        run("Compra creada") {
            createCompraUseCase(compra, currentUserId.currentUserId()).getOrThrow()
        }

    /** [oldCompra] is needed to compute the quota adjustment across store/range transitions. */
    fun updateCompra(
        oldCompra: Compra,
        newCompra: Compra,
    ) = run("Compra actualizada") {
        updateCompraUseCase(oldCompra, newCompra, currentUserId.currentUserId()).getOrThrow()
    }

    fun deleteCompra(compra: Compra) =
        launchOperation {
            // StateFlow drops equal values: clear the previous notice so deleting a second purchase
            // without its guía shows the message again instead of being silently swallowed.
            _deleteNotice.value = null
            val notice = deleteCompraUseCase(compra, currentUserId.currentUserId()).getOrThrow().notice()
            _deleteNotice.value = notice
            if (notice == null) EntityUiState.Success("Compra eliminada") else EntityUiState.Idle
        }

    fun resetUiState() {
        _uiState.value = EntityUiState.Idle
    }

    fun consumeDeleteNotice() {
        _deleteNotice.value = null
    }

    private fun run(
        successMessage: String,
        block: suspend () -> Unit,
    ) = launchOperation {
        block()
        EntityUiState.Success(successMessage)
    }

    private fun launchOperation(block: suspend () -> EntityUiState) {
        viewModelScope.launch {
            _uiState.value = EntityUiState.Loading
            _uiState.value =
                try {
                    block()
                } catch (e: Exception) {
                    crashReporter.recordException(e)
                    EntityUiState.Error(e.message ?: "Error desconocido")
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
