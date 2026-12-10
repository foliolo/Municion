package al.ahgitdevelopment.municion.data.sync

import al.ahgitdevelopment.municion.data.sync.SyncOutboxDrainer.DrainResult
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class DrainUntilIdleTest {
    private fun batches(vararg results: DrainResult): Pair<MutableList<DrainResult>, suspend () -> DrainResult> {
        val pending = results.toMutableList()
        val drained = mutableListOf<DrainResult>()
        return drained to {
            pending.removeFirst().also { drained += it }
        }
    }

    @Test
    fun `deleted-booleano AC8 keeps draining while there is more`() =
        runTest {
            val (drained, drainOnce) = batches(full, full, DrainResult(synced = 3, failed = 0, hasMore = false))

            drainUntilIdle(drainOnce = drainOnce)

            assertEquals(3, drained.size)
        }

    @Test
    fun `deleted-booleano AC8 stops at the first batch with failures`() =
        runTest {
            val (drained, drainOnce) = batches(full, DrainResult(synced = 49, failed = 1, hasMore = true), full)

            drainUntilIdle(drainOnce = drainOnce)

            assertEquals(2, drained.size)
        }

    @Test
    fun `deleted-booleano AC8 stops at maxBatches`() =
        runTest {
            val (drained, drainOnce) = batches(*Array(10) { full })

            drainUntilIdle(maxBatches = 4, drainOnce = drainOnce)

            assertEquals(4, drained.size)
        }

    private companion object {
        val full = DrainResult(synced = SyncOutboxConfig.BATCH_SIZE, failed = 0, hasMore = true)
    }
}
