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

    private companion object {
        const val USER = "uid-1"
    }
}
