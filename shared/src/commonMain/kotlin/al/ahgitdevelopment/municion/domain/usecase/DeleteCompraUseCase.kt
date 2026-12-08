package al.ahgitdevelopment.municion.domain.usecase

import al.ahgitdevelopment.municion.data.local.room.entities.Compra
import al.ahgitdevelopment.municion.firebase.CrashReporter

/**
 * Deletes a purchase, releasing the guía's quota only if it was a store purchase. A store purchase
 * whose guía is not on this device is still deleted, and the outcome says the quota was left as is.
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
            val outcome =
                if (CreateCompraUseCase.isCompraCampoTiro(compra.tienda)) {
                    DeleteCompraOutcome.Deleted
                } else {
                    releaseQuota(compra, userId)
                }
            compraStore.deleteCompra(compra, userId).getOrThrow()
            Result.success(outcome)
        } catch (e: Exception) {
            crashReporter.recordException(e)
            Result.failure(e)
        }

    private suspend fun releaseQuota(
        compra: Compra,
        userId: String?,
    ): DeleteCompraOutcome {
        val guia = guiaQuota.guiaOf(compra) ?: return DeleteCompraOutcome.DeletedWithoutQuota
        guiaQuota.adjustGastado(guia.syncId, -compra.unidades, userId).getOrThrow()
        return DeleteCompraOutcome.Deleted
    }
}

/** What deleting a purchase did to the quota. */
sealed interface DeleteCompraOutcome {
    data object Deleted : DeleteCompraOutcome

    /** A store purchase whose guía is not on this device: deleted, quota left as it was. */
    data object DeletedWithoutQuota : DeleteCompraOutcome
}
