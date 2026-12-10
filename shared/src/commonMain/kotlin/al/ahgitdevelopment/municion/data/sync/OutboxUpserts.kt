package al.ahgitdevelopment.municion.data.sync

import al.ahgitdevelopment.municion.data.local.room.entities.Compra
import al.ahgitdevelopment.municion.data.local.room.entities.Guia
import al.ahgitdevelopment.municion.data.local.room.entities.Licencia
import al.ahgitdevelopment.municion.data.local.room.entities.Tirada

/** Enqueues an UPSERT of a record exactly as given; a null [userId] (pre-login) enqueues nothing. */
interface OutboxUpserts {
    suspend fun enqueueUpsert(
        entity: Licencia,
        userId: String?,
    )

    suspend fun enqueueUpsert(
        entity: Guia,
        userId: String?,
    )

    suspend fun enqueueUpsert(
        entity: Compra,
        userId: String?,
    )

    suspend fun enqueueUpsert(
        entity: Tirada,
        userId: String?,
    )
}
