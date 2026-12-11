package al.ahgitdevelopment.municion.data.sync

import al.ahgitdevelopment.municion.util.nowMillis
import com.russhwolf.settings.Settings

/**
 * One-off re-upload, per user and device, of the records iOS 4.1.0 may have written with
 * `deleted` as 0/1: queued through the outbox exactly as stored (same `updatedAt`, so other
 * devices don't download them again), they reach RTDB with a native boolean.
 *
 * Only complete records with a modification date go up: incomplete ones would upload their
 * placeholder values, and undated legacy ones live under old keys and would be duplicated.
 * A record with an outbox op created since the run started is skipped: the local write behind
 * that op is newer than the copy read here, and it uploads itself.
 */
class DeletedFlagNormalizer(
    private val records: LocalSyncRecords,
    private val outbox: OutboxUpserts,
    private val settings: Settings,
    private val enabled: Boolean,
    private val clock: () -> Long = ::nowMillis,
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

        // Taken before the first read: any op created from here on may carry a newer local write.
        val since = clock()
        records.licencias().filter { isEligible(it.dataQuality, it.updatedAt) }.forEach {
            outbox.enqueueUpsertIfUnchangedSince(it, userId, since)
        }
        records.guias().filter { isEligible(it.dataQuality, it.updatedAt) }.forEach {
            outbox.enqueueUpsertIfUnchangedSince(it, userId, since)
        }
        records.compras().filter { isEligible(it.dataQuality, it.updatedAt) }.forEach {
            outbox.enqueueUpsertIfUnchangedSince(it, userId, since)
        }
        records.tiradas().filter { isEligible(it.dataQuality, it.updatedAt) }.forEach {
            outbox.enqueueUpsertIfUnchangedSince(it, userId, since)
        }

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
