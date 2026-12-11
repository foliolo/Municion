package al.ahgitdevelopment.municion.data.repository

import al.ahgitdevelopment.municion.data.local.room.dao.CompraDao
import al.ahgitdevelopment.municion.data.local.room.dao.GuiaDao
import al.ahgitdevelopment.municion.data.local.room.dao.SyncOperationDao
import al.ahgitdevelopment.municion.data.local.room.entities.Guia
import al.ahgitdevelopment.municion.data.sync.MunicionRtdbDatasource
import al.ahgitdevelopment.municion.data.sync.SyncIdGenerator
import al.ahgitdevelopment.municion.data.sync.SyncOutboxEnqueuer
import al.ahgitdevelopment.municion.data.sync.SyncScheduler
import al.ahgitdevelopment.municion.data.sync.TolerantParsers
import al.ahgitdevelopment.municion.domain.usecase.AnnualQuota
import al.ahgitdevelopment.municion.domain.usecase.GuiaQuota
import al.ahgitdevelopment.municion.domain.usecase.ParseError
import al.ahgitdevelopment.municion.domain.usecase.SyncResultWithErrors
import al.ahgitdevelopment.municion.firebase.CrashReporter
import al.ahgitdevelopment.municion.util.nowMillis
import al.ahgitdevelopment.municion.util.today
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class GuiaRepository(
    private val guiaDao: GuiaDao,
    private val compraDao: CompraDao,
    private val outboxDao: SyncOperationDao,
    private val enqueuer: SyncOutboxEnqueuer,
    private val rtdb: MunicionRtdbDatasource,
    private val crashReporter: CrashReporter,
    private val syncScheduler: SyncScheduler,
) : GuiaQuota {
    /**
     * Live guías resolved for today ([AnnualQuota.resolveAll]): they change with the guías and with the
     * purchases. Every read below resolves too, so the stored `gastado` mirror is never shown.
     */
    val guias: Flow<List<Guia>> =
        combine(guiaDao.getAllGuiasFlow(), compraDao.getAllComprasFlow()) { guias, compras ->
            AnnualQuota.resolveAll(guias, compras, today())
        }
    val needsAttentionCount: Flow<Int> = guiaDao.countNeedsAttentionFlow()

    suspend fun getGuiaById(id: Int): Guia? = guiaDao.getGuiaById(id)?.let { resolved(it) }

    override suspend fun guiaBySyncId(syncId: String): Guia? = guiaDao.getGuiaBySyncId(syncId)?.let { resolved(it) }

    private suspend fun resolved(guia: Guia): Guia = AnnualQuota.resolve(guia, compraDao.getAllCompras(), today())

    suspend fun saveGuia(
        guia: Guia,
        userId: String? = null,
    ): Result<Long> =
        runCatching {
            val stamped =
                guia.copy(
                    syncId = guia.syncId.ifBlank { SyncIdGenerator.newSyncId() },
                    deleted = false,
                    deletedAt = null,
                    updatedAt = nowMillis(),
                )
            val rowId = guiaDao.insert(stamped)
            enqueuer.enqueueUpsert(stamped.copy(id = rowId.toInt()), userId)
            syncScheduler.requestImmediateDrain()
            rowId
        }.onFailure { crashReporter.recordException(it) }

    suspend fun updateGuia(
        guia: Guia,
        userId: String? = null,
    ): Result<Unit> =
        runCatching {
            val stamped =
                guia.copy(
                    syncId = guia.syncId.ifBlank { SyncIdGenerator.newSyncId() },
                    updatedAt = nowMillis(),
                )
            guiaDao.update(stamped)
            enqueuer.enqueueUpsert(stamped, userId)
            syncScheduler.requestImmediateDrain()
        }.onFailure { crashReporter.recordException(it) }

    suspend fun deleteGuia(
        guia: Guia,
        userId: String? = null,
    ): Result<Unit> =
        runCatching {
            val now = nowMillis()
            val tombstoned =
                guia.copy(
                    syncId = guia.syncId.ifBlank { SyncIdGenerator.newSyncId() },
                    deleted = true,
                    deletedAt = now,
                    updatedAt = now,
                )
            guiaDao.update(tombstoned)
            enqueuer.enqueueUpsert(tombstoned, userId)
            syncScheduler.requestImmediateDrain()
        }.onFailure { crashReporter.recordException(it) }

    override fun currentPeriod() = AnnualQuota.quotaPeriodOf(today())

    /** Writes the refreshed row of [guia] ([AnnualQuota.refreshedRow]) and re-enqueues it; nothing when unchanged. */
    override suspend fun refreshGastado(
        guia: Guia,
        userId: String?,
    ): Result<Unit> =
        runCatching {
            val stored = guiaDao.getGuiaBySyncId(guia.syncId) ?: error("Guía no encontrada: ${guia.syncId}")
            val row = AnnualQuota.refreshedRow(stored, guia, compraDao.getAllCompras(), today()) ?: return@runCatching
            val updated = row.copy(updatedAt = nowMillis())
            guiaDao.update(updated)
            enqueuer.enqueueUpsert(updated, userId)
            syncScheduler.requestImmediateDrain()
        }.onFailure { crashReporter.recordException(it) }

    suspend fun syncFromFirebase(userId: String): Result<SyncResultWithErrors> =
        runCatching {
            crashReporter.setUserId(userId)
            val dtos = rtdb.readGuias(userId)
            val parseErrors = mutableListOf<ParseError>()
            val localBySyncId = guiaDao.getAllGuiasIncludingDeleted().associateBy { it.syncId }
            val pending = outboxDao.pendingSyncIdsFor("Guia").toSet()
            var upserted = 0

            dtos.forEach { (key, dto) ->
                val parsed = TolerantParsers.parseGuia(key, dto)
                if (parsed == null) {
                    parseErrors += ParseError("Guia", key ?: "?", "<unparseable>", "InvalidShape", "[REDACTED]")
                    return@forEach
                }
                if (parsed.syncId in pending) return@forEach
                val local = localBySyncId[parsed.syncId]
                if (local == null || parsed.updatedAt > local.updatedAt) {
                    guiaDao.insert(if (local != null) parsed.copy(id = local.id) else parsed.copy(id = 0))
                    upserted++
                }
            }

            SyncResultWithErrors(
                success = true,
                syncedCount = upserted,
                totalInFirebase = dtos.size,
                parseErrors = parseErrors,
                hasLocalData = guiaDao.getCount() > 0,
            )
        }.onFailure { crashReporter.recordException(it) }
}
