package al.ahgitdevelopment.municion.domain.usecase

import al.ahgitdevelopment.municion.data.local.room.entities.Compra
import al.ahgitdevelopment.municion.firebase.CrashReporter

/**
 * Updates a purchase, rejecting it only when it takes more of this year's quota than is available,
 * and then stores the guía's spent quota again.
 */
class UpdateCompraUseCase(
    private val compraStore: CompraStore,
    private val guiaQuota: GuiaQuota,
    private val crashReporter: CrashReporter,
) {
    suspend operator fun invoke(
        oldCompra: Compra,
        newCompra: Compra,
        userId: String?,
    ): Result<Unit> =
        try {
            val guia =
                guiaQuota.guiaOf(newCompra)
                    ?: return Result.failure(IllegalArgumentException("Guía no encontrada: ${newCompra.idPosGuia}"))

            // One check for every store/range and year transition: the extra units this year's quota takes.
            val period = guiaQuota.currentPeriod()
            val incremento = AnnualQuota.unitsCounted(newCompra, period) - AnnualQuota.unitsCounted(oldCompra, period)
            if (incremento > 0 && incremento > guia.disponible()) {
                return Result.failure(
                    IllegalStateException("Cupo insuficiente. Disponible: ${guia.disponible()}, Incremento: $incremento"),
                )
            }

            compraStore.updateCompra(newCompra, userId).getOrThrow()
            guiaQuota.refreshGastado(guia, userId).getOrThrow()
            Result.success(Unit)
        } catch (e: Exception) {
            crashReporter.recordException(e)
            Result.failure(e)
        }
}
