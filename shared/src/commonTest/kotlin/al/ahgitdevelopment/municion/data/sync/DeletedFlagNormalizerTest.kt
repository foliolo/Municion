package al.ahgitdevelopment.municion.data.sync

import al.ahgitdevelopment.municion.fakes.FakeLocalSyncRecords
import al.ahgitdevelopment.municion.fakes.FakeOutboxUpserts
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class DeletedFlagNormalizerTest {
    private val settings = MapSettings()
    private val outbox = FakeOutboxUpserts()

    private val completeRecords =
        FakeLocalSyncRecords(
            licencias = listOf(SyncFixtures.licencia("l1"), SyncFixtures.licencia("l2", deleted = true)),
            guias = listOf(SyncFixtures.guia("g1"), SyncFixtures.guia("g2", deleted = true)),
            compras = listOf(SyncFixtures.compra("c1"), SyncFixtures.compra("c2", deleted = true)),
            tiradas = listOf(SyncFixtures.tirada("t1"), SyncFixtures.tirada("t2", deleted = true)),
        )

    private val allComplete =
        listOf(
            SyncFixtures.licencia("l1"),
            SyncFixtures.licencia("l2", deleted = true),
            SyncFixtures.guia("g1"),
            SyncFixtures.guia("g2", deleted = true),
            SyncFixtures.compra("c1"),
            SyncFixtures.compra("c2", deleted = true),
            SyncFixtures.tirada("t1"),
            SyncFixtures.tirada("t2", deleted = true),
        )

    private fun normalizer(
        records: LocalSyncRecords = completeRecords,
        enabled: Boolean = true,
    ) = DeletedFlagNormalizer(records, outbox, settings, enabled)

    @Test
    fun `deleted-booleano AC4 enqueues every complete dated record of the four types, tombstones included`() =
        runTest {
            normalizer().normalizeOnce(USER, downloadSucceeded = true)

            assertEquals(allComplete.toSet(), outbox.records.toSet())
            assertEquals(allComplete.size, outbox.enqueued.size)
            assertTrue(outbox.enqueued.all { (_, userId) -> userId == USER })
        }

    @Test
    fun `deleted-booleano AC5 skips degraded, lost and undated records`() =
        runTest {
            val records =
                FakeLocalSyncRecords(
                    licencias =
                        listOf(
                            SyncFixtures.licencia("l-ok"),
                            SyncFixtures.licencia("l-degraded", dataQuality = "degraded"),
                            SyncFixtures.licencia("l-lost", dataQuality = "lost"),
                            SyncFixtures.licencia("l-undated", updatedAt = 0L),
                        ),
                    guias =
                        listOf(
                            SyncFixtures.guia("g-degraded", dataQuality = "degraded"),
                            SyncFixtures.guia("g-lost", deleted = true, dataQuality = "lost"),
                            SyncFixtures.guia("g-undated", deleted = true, updatedAt = 0L),
                        ),
                    compras =
                        listOf(
                            SyncFixtures.compra("c-degraded", dataQuality = "degraded"),
                            SyncFixtures.compra("c-lost", dataQuality = "lost"),
                            SyncFixtures.compra("c-undated", updatedAt = 0L),
                        ),
                    tiradas =
                        listOf(
                            SyncFixtures.tirada("t-degraded", dataQuality = "degraded"),
                            SyncFixtures.tirada("t-lost", dataQuality = "lost"),
                            SyncFixtures.tirada("t-undated", updatedAt = 0L),
                        ),
                )

            normalizer(records).normalizeOnce(USER, downloadSucceeded = true)

            assertEquals(listOf<Any>(SyncFixtures.licencia("l-ok")), outbox.records)
        }

    @Test
    fun `deleted-booleano AC6 runs once per user on this device`() =
        runTest {
            val normalizer = normalizer()

            normalizer.normalizeOnce(USER, downloadSucceeded = true)
            normalizer.normalizeOnce(USER, downloadSucceeded = true)
            assertEquals(allComplete.size, outbox.enqueued.size)

            normalizer.normalizeOnce(OTHER_USER, downloadSucceeded = true)
            assertEquals(allComplete.size, outbox.enqueued.count { (_, userId) -> userId == OTHER_USER })
        }

    @Test
    fun `deleted-booleano AC6 the done mark survives a new normalizer over the same settings`() =
        runTest {
            normalizer().normalizeOnce(USER, downloadSucceeded = true)
            normalizer().normalizeOnce(USER, downloadSucceeded = true)

            assertEquals(allComplete.size, outbox.enqueued.size)
        }

    @Test
    fun `deleted-booleano AC7 a failed download enqueues nothing and the next sync retries`() =
        runTest {
            val normalizer = normalizer()

            normalizer.normalizeOnce(USER, downloadSucceeded = false)
            assertTrue(outbox.enqueued.isEmpty())
            assertTrue(settings.keys.isEmpty())

            normalizer.normalizeOnce(USER, downloadSucceeded = true)
            assertEquals(allComplete.size, outbox.enqueued.size)
        }

    @Test
    fun `deleted-booleano AC7 a failing enqueue leaves it unmarked and the next sync retries`() =
        runTest {
            val normalizer = normalizer()
            outbox.failure = IllegalStateException("disk full")

            assertFailsWith<IllegalStateException> { normalizer.normalizeOnce(USER, downloadSucceeded = true) }
            assertTrue(settings.keys.isEmpty())

            outbox.failure = null
            normalizer.normalizeOnce(USER, downloadSucceeded = true)
            assertEquals(allComplete.toSet(), outbox.records.toSet())
        }

    @Test
    fun `deleted-booleano AC9 disabled on this platform it never enqueues nor marks`() =
        runTest {
            normalizer(enabled = false).normalizeOnce(USER, downloadSucceeded = true)

            assertTrue(outbox.enqueued.isEmpty())
            assertTrue(settings.keys.isEmpty())
        }

    @Test
    fun `deleted-booleano AC11 enqueues each record exactly as stored, updatedAt included`() =
        runTest {
            val stored = SyncFixtures.compra("c1", deleted = true, updatedAt = 1_700_000_000_123L)

            normalizer(FakeLocalSyncRecords(compras = listOf(stored))).normalizeOnce(USER, downloadSucceeded = true)

            assertEquals(listOf<Any>(stored), outbox.records)
        }

    private companion object {
        const val USER = "uid-1"
        const val OTHER_USER = "uid-2"
    }
}
