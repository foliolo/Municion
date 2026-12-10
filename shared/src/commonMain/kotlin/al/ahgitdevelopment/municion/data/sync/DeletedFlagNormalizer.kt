package al.ahgitdevelopment.municion.data.sync

import com.russhwolf.settings.Settings

/**
 * One-off re-upload, per user and device, of the records iOS 4.1.0 may have written with
 * `deleted` as 0/1: queued through the outbox exactly as stored (same `updatedAt`, so other
 * devices don't download them again), they reach RTDB with a native boolean.
 *
 * Only complete records with a modification date go up: incomplete ones would upload their
 * placeholder values, and undated legacy ones live under old keys and would be duplicated.
 */
class DeletedFlagNormalizer(
    private val records: LocalSyncRecords,
    private val outbox: OutboxUpserts,
    private val settings: Settings,
    private val enabled: Boolean,
) {
    /**
     * Runs after a sync download; does nothing unless [enabled] and all four collections
     * downloaded ([downloadSucceeded]). The done mark is written last, so a throw retries next sync.
     */
    suspend fun normalizeOnce(
        userId: String,
        downloadSucceeded: Boolean,
    ) {
        if (!enabled || !downloadSucceeded) return
        val doneKey = DONE_KEY_PREFIX + userId
        if (settings.getBoolean(doneKey, false)) return

        records.licencias().filter { isEligible(it.dataQuality, it.updatedAt) }.forEach { outbox.enqueueUpsert(it, userId) }
        records.guias().filter { isEligible(it.dataQuality, it.updatedAt) }.forEach { outbox.enqueueUpsert(it, userId) }
        records.compras().filter { isEligible(it.dataQuality, it.updatedAt) }.forEach { outbox.enqueueUpsert(it, userId) }
        records.tiradas().filter { isEligible(it.dataQuality, it.updatedAt) }.forEach { outbox.enqueueUpsert(it, userId) }

        settings.putBoolean(doneKey, true)
    }

    private fun isEligible(
        dataQuality: String,
        updatedAt: Long,
    ) = dataQuality == "ok" && updatedAt > 0

    private companion object {
        const val DONE_KEY_PREFIX = "deleted_bool_normalized_v1_"
    }
}
