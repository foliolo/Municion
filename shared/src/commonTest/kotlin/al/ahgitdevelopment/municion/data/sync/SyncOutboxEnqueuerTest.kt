package al.ahgitdevelopment.municion.data.sync

import al.ahgitdevelopment.municion.data.local.room.entities.SyncOperation
import al.ahgitdevelopment.municion.fakes.FakeSyncOperationDao
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Characterization of the enqueue path (R1): the port extraction must keep this behaviour. */
class SyncOutboxEnqueuerTest {
    private val dao = FakeSyncOperationDao()
    private val enqueuer = SyncOutboxEnqueuer(dao)

    @Test
    fun `deleted-booleano AC10 each type enqueues an upsert with its entity type, syncId and deleted true`() =
        runTest {
            enqueuer.enqueueUpsert(SyncFixtures.licencia(syncId = "l", deleted = true), USER)
            enqueuer.enqueueUpsert(SyncFixtures.guia(syncId = "g", deleted = true), USER)
            enqueuer.enqueueUpsert(SyncFixtures.compra(syncId = "c", deleted = true), USER)
            enqueuer.enqueueUpsert(SyncFixtures.tirada(syncId = "t", deleted = true), USER)

            assertEquals(
                listOf("Licencia" to "l", "Guia" to "g", "Compra" to "c", "Tirada" to "t"),
                dao.operations.map { it.entityType to it.entitySyncId },
            )
            dao.operations.forEach { op ->
                assertEquals(SyncOperation.Operation.UPSERT, op.operation)
                assertEquals(USER, op.userId)
                assertTrue("\"deleted\":true" in op.payloadJson, op.payloadJson)
            }
        }

    @Test
    fun `deleted-booleano AC10 an active record is enqueued with deleted false`() =
        runTest {
            enqueuer.enqueueUpsert(SyncFixtures.tirada(deleted = false), USER)

            assertTrue("\"deleted\":false" in dao.operations.single().payloadJson)
        }

    @Test
    fun `deleted-booleano without a userId nothing is enqueued`() =
        runTest {
            enqueuer.enqueueUpsert(SyncFixtures.licencia(), null)
            enqueuer.enqueueUpsert(SyncFixtures.guia(), null)
            enqueuer.enqueueUpsert(SyncFixtures.compra(), null)
            enqueuer.enqueueUpsert(SyncFixtures.tirada(), null)

            assertTrue(dao.operations.isEmpty())
        }

    @Test
    fun `deleted-booleano AC11 the re-upload skips a record with any op created since it started`() =
        runTest {
            for (status in OP_STATUSES) {
                for (operation in listOf(SyncOperation.Operation.UPSERT, SyncOperation.Operation.DELETE)) {
                    val dao = FakeSyncOperationDao()
                    dao.enqueue(op("Guia", "g1", operation, status, createdAt = SINCE))
                    val before = dao.operations.toList()

                    SyncOutboxEnqueuer(dao).enqueueUpsertIfUnchangedSince(SyncFixtures.guia("g1"), USER, SINCE)

                    assertEquals(before, dao.operations, "$operation $status")
                }
            }
        }

    @Test
    fun `deleted-booleano AC11 the re-upload skip applies to the four types`() =
        runTest {
            dao.enqueue(op("Licencia", "l1", createdAt = SINCE + 1))
            dao.enqueue(op("Guia", "g1", createdAt = SINCE + 1))
            dao.enqueue(op("Compra", "c1", createdAt = SINCE + 1))
            dao.enqueue(op("Tirada", "t1", createdAt = SINCE + 1))
            val before = dao.operations.toList()

            enqueuer.enqueueUpsertIfUnchangedSince(SyncFixtures.licencia("l1"), USER, SINCE)
            enqueuer.enqueueUpsertIfUnchangedSince(SyncFixtures.guia("g1"), USER, SINCE)
            enqueuer.enqueueUpsertIfUnchangedSince(SyncFixtures.compra("c1"), USER, SINCE)
            enqueuer.enqueueUpsertIfUnchangedSince(SyncFixtures.tirada("t1"), USER, SINCE)

            assertEquals(before, dao.operations)
        }

    @Test
    fun `deleted-booleano AC11 the re-upload enqueues a record whose ops all predate it`() =
        runTest {
            dao.enqueue(op("Tirada", "t1", SyncOperation.Operation.UPSERT, SyncOperation.Status.SYNCED, SINCE - 1))
            dao.enqueue(op("Tirada", "t1", SyncOperation.Operation.DELETE, SyncOperation.Status.SYNCED, SINCE - 1))
            dao.enqueue(op("Tirada", "other", createdAt = SINCE + 1))
            dao.enqueue(op("Guia", "t1", createdAt = SINCE + 1))

            enqueuer.enqueueUpsertIfUnchangedSince(SyncFixtures.tirada("t1", deleted = true), USER, SINCE)

            val added = dao.operations.last()
            assertEquals(5, dao.operations.size)
            assertEquals("Tirada" to "t1", added.entityType to added.entitySyncId)
            assertEquals(SyncOperation.Operation.UPSERT, added.operation)
            assertEquals(SyncOperation.Status.PENDING, added.status)
            assertTrue("\"deleted\":true" in added.payloadJson)
        }

    private fun op(
        entityType: String,
        syncId: String,
        operation: String = SyncOperation.Operation.UPSERT,
        status: String = SyncOperation.Status.PENDING,
        createdAt: Long,
    ) = SyncOperation(
        entityType = entityType,
        entitySyncId = syncId,
        operation = operation,
        payloadJson = "{\"user\":\"edit\"}",
        userId = USER,
        createdAt = createdAt,
        status = status,
    )

    private companion object {
        const val USER = "uid-1"
        const val SINCE = 1_765_000_000_000L
        val OP_STATUSES =
            listOf(
                SyncOperation.Status.PENDING,
                SyncOperation.Status.IN_FLIGHT,
                SyncOperation.Status.SYNCED,
                SyncOperation.Status.FAILED,
            )
    }
}
