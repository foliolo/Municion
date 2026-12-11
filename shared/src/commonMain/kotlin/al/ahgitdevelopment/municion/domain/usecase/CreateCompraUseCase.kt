package al.ahgitdevelopment.municion.domain.usecase

import al.ahgitdevelopment.municion.data.local.room.entities.Compra
import al.ahgitdevelopment.municion.firebase.CrashReporter

/**
 * Creates a purchase, validating the parent guía's quota and then storing its spent quota again.
 *
 * Spanish law: ammunition bought IN A STORE counts against the annual quota; ammunition
 * bought AT THE SHOOTING RANGE (campo de tiro) does not (consumed on site). A purchase only takes
 * quota from the year it is dated in ([AnnualQuota.unitsCounted]).
 */
class CreateCompraUseCase(
    private val compraStore: CompraStore,
    private val guiaQuota: GuiaQuota,
    private val crashReporter: CrashReporter,
) {
    companion object {
        private val CAMPO_TIRO_VALUES = setOf("campo de tiro", "shooting range")

        fun isCompraCampoTiro(tienda: String?): Boolean = tienda?.lowercase()?.trim() in CAMPO_TIRO_VALUES
    }

    suspend operator fun invoke(
        compra: Compra,
        userId: String?,
    ): Result<Long> =
        try {
            val guia =
                guiaQuota.guiaOf(compra)
                    ?: return Result.failure(IllegalArgumentException("Guía no encontrada: ${compra.idPosGuia}"))

            val requerido = AnnualQuota.unitsCounted(compra, guiaQuota.currentPeriod())
            if (requerido > 0 && requerido > guia.disponible()) {
                return Result.failure(
                    IllegalStateException("Cupo insuficiente. Disponible: ${guia.disponible()}, Requerido: $requerido"),
                )
            }

            val compraId = compraStore.saveCompra(compra, userId).getOrThrow()
            guiaQuota.refreshGastado(guia, userId).getOrThrow()
            Result.success(compraId)
        } catch (e: Exception) {
            crashReporter.recordException(e)
            Result.failure(e)
        }
}
