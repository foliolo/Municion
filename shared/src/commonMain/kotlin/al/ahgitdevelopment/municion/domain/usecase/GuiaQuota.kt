package al.ahgitdevelopment.municion.domain.usecase

import al.ahgitdevelopment.municion.data.local.room.entities.Compra
import al.ahgitdevelopment.municion.data.local.room.entities.Guia
import al.ahgitdevelopment.municion.data.sync.CompraGuiaLink
import kotlinx.datetime.LocalDate

/** Quota side of the purchase use cases. Implemented over Room in `GuiaRepository`. */
interface GuiaQuota {
    /** The guía with this syncId, deleted guías included, resolved for today ([AnnualQuota.resolve]). */
    suspend fun guiaBySyncId(syncId: String): Guia?

    /** The guía [compra] belongs to (see [CompraGuiaLink]); null when it is not on this device. */
    suspend fun guiaOf(compra: Compra): Guia? = CompraGuiaLink.guiaSyncIdOf(compra)?.let { guiaBySyncId(it) }

    /** Today's quota period ([AnnualQuota.quotaPeriodOf]). */
    fun currentPeriod(): ClosedRange<LocalDate>

    /**
     * Stores the spent quota of [guia] again after its purchases changed ([AnnualQuota.refreshedRow]).
     * [guia] is the guía as resolved BEFORE the change, so its adjustment is kept as it was.
     */
    suspend fun refreshGastado(
        guia: Guia,
        userId: String?,
    ): Result<Unit>
}
