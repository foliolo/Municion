package al.ahgitdevelopment.municion.data.sync

import al.ahgitdevelopment.municion.data.local.room.entities.Compra
import al.ahgitdevelopment.municion.data.local.room.entities.Guia
import al.ahgitdevelopment.municion.data.local.room.entities.Licencia
import al.ahgitdevelopment.municion.data.local.room.entities.Tirada

/**
 * Enqueues an UPSERT of a record exactly as given, unless that record has an outbox op of any kind
 * created at or after [since] (a newer local write that must not be replaced or followed by this copy).
 */
interface OutboxUpserts {
    suspend fun enqueueUpsertIfUnchangedSince(
        entity: Licencia,
        userId: String,
        since: Long,
    )

    suspend fun enqueueUpsertIfUnchangedSince(
        entity: Guia,
        userId: String,
        since: Long,
    )

    suspend fun enqueueUpsertIfUnchangedSince(
        entity: Compra,
        userId: String,
        since: Long,
    )

    suspend fun enqueueUpsertIfUnchangedSince(
        entity: Tirada,
        userId: String,
        since: Long,
    )
}
