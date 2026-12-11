package al.ahgitdevelopment.municion.data.sync

/**
 * Drains outbox batches back to back while each one makes progress: stops when nothing is left,
 * when a batch has failures (network down: the next trigger retries with backoff) or when a batch
 * syncs nothing (its rows were taken by another drain or are waiting for backoff).
 *
 * [maxBatches] is only a safety bound against rows that never leave the outbox even though they
 * are reported as synced; at 50 ops per batch it is far above what a user can have pending.
 */
suspend fun drainUntilIdle(
    maxBatches: Int = 1_000,
    drainOnce: suspend () -> SyncOutboxDrainer.DrainResult,
) {
    repeat(maxBatches) {
        val result = drainOnce()
        if (!result.hasMore || result.failed > 0 || result.synced == 0) return
    }
}
