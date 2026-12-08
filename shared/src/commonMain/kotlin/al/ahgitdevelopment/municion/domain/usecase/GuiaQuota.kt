package al.ahgitdevelopment.municion.domain.usecase

import al.ahgitdevelopment.municion.data.local.room.entities.Compra
import al.ahgitdevelopment.municion.data.local.room.entities.Guia

/** Quota side of the purchase use cases. Implemented over Room in `GuiaRepository`. */
interface GuiaQuota {
    /** The guía [compra] belongs to, deleted guías included; null when it is not on this device. */
    suspend fun guiaOf(compra: Compra): Guia?

    /** Adds [delta] (negative to release units) to the spent quota of the guía, never below zero. */
    suspend fun adjustGastado(
        guiaSyncId: String,
        delta: Int,
        userId: String?,
    ): Result<Unit>
}
