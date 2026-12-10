package al.ahgitdevelopment.municion.fakes

import al.ahgitdevelopment.municion.data.local.room.dao.SyncOperationDao
import al.ahgitdevelopment.municion.data.local.room.entities.SyncOperation

/** In-memory outbox: keeps the real default methods (`enqueueCoalescing`, `enqueueIfUnchangedSince`); drain-side queries are not faked. */
class FakeSyncOperationDao : SyncOperationDao {
    val operations = mutableListOf<SyncOperation>()

    override suspend fun enqueue(operation: SyncOperation): Long {
        val id = operations.size + 1L
        operations += operation.copy(id = id)
        return id
    }

    override suspend fun countCreatedSince(
        entityType: String,
        entitySyncId: String,
        since: Long,
    ): Int = operations.count { it.entityType == entityType && it.entitySyncId == entitySyncId && it.createdAt >= since }

    override suspend fun findPendingUpsert(
        entityType: String,
        entitySyncId: String,
    ): SyncOperation? =
        operations.firstOrNull {
            it.entityType == entityType &&
                it.entitySyncId == entitySyncId &&
                it.operation == SyncOperation.Operation.UPSERT &&
                it.status == SyncOperation.Status.PENDING
        }

    override suspend fun updatePending(
        id: Long,
        payloadJson: String,
        createdAt: Long,
    ) {
        val index = operations.indexOfFirst { it.id == id }
        operations[index] = operations[index].copy(payloadJson = payloadJson, createdAt = createdAt)
    }

    override suspend fun nextBatch(
        limit: Int,
        now: Long,
        backoffMs: Long,
    ): List<SyncOperation> = notFaked()

    override suspend fun markInFlight(
        id: Long,
        now: Long,
    ): Int {
        val index = operations.indexOfFirst { it.id == id && it.status == SyncOperation.Status.PENDING }
        if (index < 0) return 0
        operations[index] = operations[index].copy(status = SyncOperation.Status.IN_FLIGHT, lastAttemptAt = now)
        return 1
    }

    override suspend fun markSynced(
        id: Long,
        now: Long,
    ) = notFaked()

    override suspend fun markRetry(
        id: Long,
        now: Long,
        error: String?,
    ) = notFaked()

    override suspend fun markFailed(
        id: Long,
        now: Long,
        error: String?,
    ) = notFaked()

    override suspend fun pendingSyncIdsFor(entityType: String): List<String> = notFaked()

    override suspend fun purgeSyncedBefore(before: Long): Int = notFaked()

    override suspend fun countAll(): Int = operations.size

    override suspend fun resetInFlight(): Int = notFaked()

    override suspend fun resetFailedToRetry(): Int = notFaked()

    override suspend fun deleteAll() = operations.clear()

    private fun notFaked(): Nothing = error("Not faked: the enqueue tests never drain")
}
