package al.ahgitdevelopment.municion.data.local.room.dao

import al.ahgitdevelopment.municion.data.local.room.entities.SyncOperation
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

/** DAO for the sync outbox. */
@Dao
interface SyncOperationDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun enqueue(operation: SyncOperation): Long

    /**
     * Coalesces consecutive UPSERTs for the same entity: replaces a pending UPSERT's
     * payload instead of inserting a new row. DELETE always inserts a new row.
     */
    @Transaction
    suspend fun enqueueCoalescing(operation: SyncOperation): Long {
        if (operation.operation == SyncOperation.Operation.UPSERT) {
            val existing = findPendingUpsert(operation.entityType, operation.entitySyncId)
            if (existing != null) {
                updatePending(
                    id = existing.id,
                    payloadJson = operation.payloadJson,
                    createdAt = operation.createdAt,
                )
                return existing.id
            }
        }
        return enqueue(operation)
    }

    /**
     * Enqueues [operation] like [enqueueCoalescing] unless its entity has an op of any kind and status
     * created at or after [since]: a local write made meanwhile is neither replaced nor followed by an
     * older copy. Check and enqueue share one transaction.
     */
    @Transaction
    suspend fun enqueueIfUnchangedSince(
        operation: SyncOperation,
        since: Long,
    ) {
        if (countCreatedSince(operation.entityType, operation.entitySyncId, since) == 0) {
            enqueueCoalescing(operation)
        }
    }

    @Query(
        """
        SELECT COUNT(*) FROM sync_outbox
        WHERE entity_type = :entityType
          AND entity_sync_id = :entitySyncId
          AND created_at >= :since
        """,
    )
    suspend fun countCreatedSince(
        entityType: String,
        entitySyncId: String,
        since: Long,
    ): Int

    @Query(
        """
        SELECT * FROM sync_outbox
        WHERE entity_type = :entityType
          AND entity_sync_id = :entitySyncId
          AND operation = 'UPSERT'
          AND status = 'PENDING'
        LIMIT 1
        """,
    )
    suspend fun findPendingUpsert(
        entityType: String,
        entitySyncId: String,
    ): SyncOperation?

    @Query(
        """
        UPDATE sync_outbox
        SET payload_json = :payloadJson,
            created_at = :createdAt,
            retry_count = 0,
            last_error = NULL
        WHERE id = :id
        """,
    )
    suspend fun updatePending(
        id: Long,
        payloadJson: String,
        createdAt: Long,
    )

    @Query(
        """
        SELECT * FROM sync_outbox
        WHERE status = 'PENDING'
          AND (last_attempt_at IS NULL OR last_attempt_at + :backoffMs <= :now)
        ORDER BY created_at ASC
        LIMIT :limit
        """,
    )
    suspend fun nextBatch(
        limit: Int,
        now: Long,
        backoffMs: Long,
    ): List<SyncOperation>

    @Query(
        """
        UPDATE sync_outbox
        SET status = 'IN_FLIGHT', last_attempt_at = :now
        WHERE id = :id AND status = 'PENDING'
        """,
    )
    suspend fun markInFlight(
        id: Long,
        now: Long,
    ): Int

    @Query(
        """
        UPDATE sync_outbox
        SET status = 'SYNCED', last_attempt_at = :now, last_error = NULL
        WHERE id = :id
        """,
    )
    suspend fun markSynced(
        id: Long,
        now: Long,
    )

    @Query(
        """
        UPDATE sync_outbox
        SET status = 'PENDING', retry_count = retry_count + 1, last_attempt_at = :now, last_error = :error
        WHERE id = :id
        """,
    )
    suspend fun markRetry(
        id: Long,
        now: Long,
        error: String?,
    )

    @Query(
        """
        UPDATE sync_outbox
        SET status = 'FAILED', last_attempt_at = :now, last_error = :error
        WHERE id = :id
        """,
    )
    suspend fun markFailed(
        id: Long,
        now: Long,
        error: String?,
    )

    @Query(
        """
        SELECT entity_sync_id FROM sync_outbox
        WHERE entity_type = :entityType AND status IN ('PENDING', 'IN_FLIGHT')
        """,
    )
    suspend fun pendingSyncIdsFor(entityType: String): List<String>

    @Query("DELETE FROM sync_outbox WHERE status = 'SYNCED' AND last_attempt_at < :before")
    suspend fun purgeSyncedBefore(before: Long): Int

    @Query("SELECT COUNT(*) FROM sync_outbox")
    suspend fun countAll(): Int

    /** Resets rows stuck IN_FLIGHT back to PENDING (called at startup after a killed drain). */
    @Query(
        """
        UPDATE sync_outbox
        SET status = 'PENDING', last_error = 'reset_in_flight_at_startup'
        WHERE status = 'IN_FLIGHT'
        """,
    )
    suspend fun resetInFlight(): Int

    /** Resets FAILED rows to PENDING (automatic recovery: called by SyncDataUseCase before each drain). */
    @Query(
        """
        UPDATE sync_outbox
        SET status = 'PENDING', retry_count = 0, last_attempt_at = NULL, last_error = NULL
        WHERE status = 'FAILED'
        """,
    )
    suspend fun resetFailedToRetry(): Int

    @Query("DELETE FROM sync_outbox")
    suspend fun deleteAll()
}
