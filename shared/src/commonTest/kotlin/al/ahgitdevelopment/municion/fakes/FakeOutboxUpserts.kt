package al.ahgitdevelopment.municion.fakes

import al.ahgitdevelopment.municion.data.local.room.entities.Compra
import al.ahgitdevelopment.municion.data.local.room.entities.Guia
import al.ahgitdevelopment.municion.data.local.room.entities.Licencia
import al.ahgitdevelopment.municion.data.local.room.entities.Tirada
import al.ahgitdevelopment.municion.data.sync.OutboxUpserts

/** Records every enqueued record with its userId; throws [failure] instead while it is set. */
class FakeOutboxUpserts : OutboxUpserts {
    val enqueued = mutableListOf<Pair<Any, String?>>()
    var failure: Throwable? = null

    /** The enqueued records, without their userId. */
    val records: List<Any> get() = enqueued.map { it.first }

    override suspend fun enqueueUpsert(
        entity: Licencia,
        userId: String?,
    ) = record(entity, userId)

    override suspend fun enqueueUpsert(
        entity: Guia,
        userId: String?,
    ) = record(entity, userId)

    override suspend fun enqueueUpsert(
        entity: Compra,
        userId: String?,
    ) = record(entity, userId)

    override suspend fun enqueueUpsert(
        entity: Tirada,
        userId: String?,
    ) = record(entity, userId)

    private fun record(
        entity: Any,
        userId: String?,
    ) {
        failure?.let { throw it }
        enqueued += entity to userId
    }
}
