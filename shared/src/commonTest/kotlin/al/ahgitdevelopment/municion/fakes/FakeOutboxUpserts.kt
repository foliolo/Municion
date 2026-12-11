package al.ahgitdevelopment.municion.fakes

import al.ahgitdevelopment.municion.data.local.room.entities.Compra
import al.ahgitdevelopment.municion.data.local.room.entities.Guia
import al.ahgitdevelopment.municion.data.local.room.entities.Licencia
import al.ahgitdevelopment.municion.data.local.room.entities.Tirada
import al.ahgitdevelopment.municion.data.sync.OutboxUpserts

/** Records every enqueued record with its userId and `since`; throws [failure] instead while it is set. */
class FakeOutboxUpserts : OutboxUpserts {
    data class Enqueued(
        val record: Any,
        val userId: String,
        val since: Long,
    )

    val enqueued = mutableListOf<Enqueued>()
    var failure: Throwable? = null

    /** The enqueued records, without their userId. */
    val records: List<Any> get() = enqueued.map { it.record }

    override suspend fun enqueueUpsertIfUnchangedSince(
        entity: Licencia,
        userId: String,
        since: Long,
    ) = record(entity, userId, since)

    override suspend fun enqueueUpsertIfUnchangedSince(
        entity: Guia,
        userId: String,
        since: Long,
    ) = record(entity, userId, since)

    override suspend fun enqueueUpsertIfUnchangedSince(
        entity: Compra,
        userId: String,
        since: Long,
    ) = record(entity, userId, since)

    override suspend fun enqueueUpsertIfUnchangedSince(
        entity: Tirada,
        userId: String,
        since: Long,
    ) = record(entity, userId, since)

    private fun record(
        entity: Any,
        userId: String,
        since: Long,
    ) {
        failure?.let { throw it }
        enqueued += Enqueued(entity, userId, since)
    }
}
