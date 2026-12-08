package al.ahgitdevelopment.municion.domain.usecase

import al.ahgitdevelopment.municion.data.local.room.entities.Compra
import al.ahgitdevelopment.municion.firebase.CrashReporter

/** Deletes a purchase, releasing the guía's quota only if it was a store purchase. */
class DeleteCompraUseCase(
    private val compraStore: CompraStore,
    private val guiaQuota: GuiaQuota,
    private val crashReporter: CrashReporter,
) {
    suspend operator fun invoke(
        compra: Compra,
        userId: String?,
    ): Result<Unit> =
        try {
            if (!CreateCompraUseCase.isCompraCampoTiro(compra.tienda)) {
                val guia = guiaQuota.guiaOf(compra) ?: error("Guía no encontrada: ${compra.idPosGuia}")
                guiaQuota.adjustGastado(guia.syncId, -compra.unidades, userId).getOrThrow()
            }
            compraStore.deleteCompra(compra, userId).getOrThrow()
            Result.success(Unit)
        } catch (e: Exception) {
            crashReporter.recordException(e)
            Result.failure(e)
        }
}
