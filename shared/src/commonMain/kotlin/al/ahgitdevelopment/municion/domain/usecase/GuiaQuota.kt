package al.ahgitdevelopment.municion.domain.usecase

import al.ahgitdevelopment.municion.data.local.room.entities.Compra
import al.ahgitdevelopment.municion.data.local.room.entities.Guia
import al.ahgitdevelopment.municion.data.sync.CompraGuiaLink

/** Quota side of the purchase use cases. Implemented over Room in `GuiaRepository`. */
interface GuiaQuota {
    /** The guía with this syncId, deleted guías included. */
    suspend fun guiaBySyncId(syncId: String): Guia?

    /** The guía [compra] belongs to (see [CompraGuiaLink]); null when it is not on this device. */
    suspend fun guiaOf(compra: Compra): Guia? = CompraGuiaLink.guiaSyncIdOf(compra)?.let { guiaBySyncId(it) }

    /** Adds [delta] (negative to release units) to the spent quota of the guía, never below zero. */
    suspend fun adjustGastado(
        guiaSyncId: String,
        delta: Int,
        userId: String?,
    ): Result<Unit>
}
