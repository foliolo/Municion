package al.ahgitdevelopment.municion.domain.usecase

import al.ahgitdevelopment.municion.data.local.room.entities.Compra
import al.ahgitdevelopment.municion.firebase.CrashReporter

/**
 * Deletes a purchase and, for a store purchase, then stores its guía's spent quota again. A store
 * purchase whose guía is not on this device is still deleted, and the outcome says the quota was left
 * as is.
 */
class DeleteCompraUseCase(
    private val compraStore: CompraStore,
    private val guiaQuota: GuiaQuota,
    private val crashReporter: CrashReporter,
) {
    suspend operator fun invoke(
        compra: Compra,
        userId: String?,
    ): Result<DeleteCompraOutcome> =
        try {
            val campoTiro = CreateCompraUseCase.isCompraCampoTiro(compra.tienda)
            // Resolved before the purchase goes, so the guía's adjustment is kept as it was.
            val guia = if (campoTiro) null else guiaQuota.guiaOf(compra)
            compraStore.deleteCompra(compra, userId).getOrThrow()
            val outcome =
                when {
                    campoTiro -> DeleteCompraOutcome.Deleted
                    guia == null -> DeleteCompraOutcome.DeletedWithoutQuota
                    else -> {
                        guiaQuota.refreshGastado(guia, userId).getOrThrow()
                        DeleteCompraOutcome.Deleted
                    }
                }
            Result.success(outcome)
        } catch (e: Exception) {
            crashReporter.recordException(e)
            Result.failure(e)
        }
}

/** What deleting a purchase did to the quota. */
sealed interface DeleteCompraOutcome {
    data object Deleted : DeleteCompraOutcome

    /** A store purchase whose guía is not on this device: deleted, quota left as it was. */
    data object DeletedWithoutQuota : DeleteCompraOutcome
}
