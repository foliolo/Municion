package al.ahgitdevelopment.municion.data.sync

import al.ahgitdevelopment.municion.data.local.room.entities.SyncOperation
import al.ahgitdevelopment.municion.data.local.room.entities.Tirada
import al.ahgitdevelopment.municion.fakes.FakeLocalSyncRecords
import al.ahgitdevelopment.municion.fakes.FakeOutboxUpserts
import al.ahgitdevelopment.municion.fakes.FakeSyncOperationDao
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class DeletedFlagNormalizerTest {
    private val settings = MapSettings()
    private val outbox = FakeOutboxUpserts()

    private fun recordsOfFourTypes(onRead: suspend (type: String) -> Unit = {}) =
        FakeLocalSyncRecords(
            licencias = listOf(SyncFixtures.licencia("l1"), SyncFixtures.licencia("l2", deleted = true)),
            guias = listOf(SyncFixtures.guia("g1"), SyncFixtures.guia("g2", deleted = true)),
            compras = listOf(SyncFixtures.compra("c1"), SyncFixtures.compra("c2", deleted = true)),
            tiradas = listOf(SyncFixtures.tirada("t1"), SyncFixtures.tirada("t2", deleted = true)),
            onRead = onRead,
        )

    private val completeRecords = recordsOfFourTypes()

    // Real enqueuer over an in-memory outbox, for the runs that race a local write.
    private val dao = FakeSyncOperationDao()
    private val enqueuer = SyncOutboxEnqueuer(dao)

    private fun opsFor(syncId: String) = dao.operations.filter { it.entitySyncId == syncId }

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

    @Test
    fun `deleted-booleano AC11 takes its since mark before the first read and uses it for every record`() =
        runTest {
            var now = 100L
            val records = recordsOfFourTypes(onRead = { now += 50 })

            DeletedFlagNormalizer(records, outbox, settings, enabled = true, clock = { now })
                .normalizeOnce(USER, downloadSucceeded = true)

            assertEquals(allComplete.size, outbox.enqueued.size)
            assertTrue(outbox.enqueued.all { it.since == 100L }, outbox.enqueued.toString())
        }

    @Test
    fun `deleted-booleano AC11 an edit saved while the re-upload runs keeps its own payload`() =
        runTest {
            val edited = SyncFixtures.guia("g1").copy(apodo = "Escopeta nueva", updatedAt = SyncFixtures.UPDATED_AT + 1)
            val records = recordsOfFourTypes(onRead = { type -> if (type == "guias") enqueuer.enqueueUpsert(edited, USER) })

            DeletedFlagNormalizer(records, enqueuer, settings, enabled = true).normalizeOnce(USER, downloadSucceeded = true)

            assertTrue("Escopeta nueva" in opsFor("g1").single().payloadJson)
            assertEquals(allComplete.size, dao.operations.size)
        }

    @Test
    fun `deleted-booleano AC11 a delete saved while the re-upload runs is not followed by the stale copy`() =
        runTest {
            val deleted = SyncFixtures.tirada("t1", deleted = true, updatedAt = SyncFixtures.UPDATED_AT + 1)
            val payload = Json.encodeToString(Tirada.serializer(), deleted)
            val records =
                recordsOfFourTypes(onRead = { type ->
                    if (type == "tiradas") enqueuer.enqueueDelete("Tirada", "t1", payload, USER)
                })

            DeletedFlagNormalizer(records, enqueuer, settings, enabled = true).normalizeOnce(USER, downloadSucceeded = true)

            assertEquals(listOf(SyncOperation.Operation.DELETE), opsFor("t1").map { it.operation })
        }

    @Test
    fun `deleted-booleano AC11 an edit already being uploaded is not followed by the stale copy`() =
        runTest {
            val edited = SyncFixtures.licencia("l1").copy(numLicencia = "B-999", updatedAt = SyncFixtures.UPDATED_AT + 1)
            val records =
                recordsOfFourTypes(onRead = { type ->
                    if (type == "licencias") {
                        enqueuer.enqueueUpsert(edited, USER)
                        dao.markInFlight(opsFor("l1").single().id, now = 0L)
                    }
                })

            DeletedFlagNormalizer(records, enqueuer, settings, enabled = true).normalizeOnce(USER, downloadSucceeded = true)

            val ops = opsFor("l1")
            assertEquals(listOf(SyncOperation.Status.IN_FLIGHT), ops.map { it.status })
            assertTrue("B-999" in ops.single().payloadJson)
        }

    private companion object {
        const val USER = "uid-1"
        const val OTHER_USER = "uid-2"
    }
}
