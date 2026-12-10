package al.ahgitdevelopment.municion.data.sync

/**
 * Drains outbox batches back to back until it is empty, a batch has failures (network down: the
 * next trigger retries with backoff) or [maxBatches] batches ran.
 */
suspend fun drainUntilIdle(
    maxBatches: Int = 20,
    drainOnce: suspend () -> SyncOutboxDrainer.DrainResult,
) {
    repeat(maxBatches) {
        val result = drainOnce()
        if (!result.hasMore || result.failed > 0) return
    }
}
