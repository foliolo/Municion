package al.ahgitdevelopment.municion.fakes

import al.ahgitdevelopment.municion.data.local.room.entities.Guia
import al.ahgitdevelopment.municion.domain.usecase.AnnualQuota
import al.ahgitdevelopment.municion.domain.usecase.GuiaQuota
import kotlinx.datetime.LocalDate

/**
 * In-memory [GuiaQuota] over stored guía rows, resolved with [AnnualQuota] against the purchases of
 * [compras] on a fixed [today], so tests do not change with the calendar. [guia] reads back a stored row.
 */
class FakeGuiaQuota(
    private val compras: FakeCompraStore,
    vararg initial: Guia,
    private val today: LocalDate = LocalDate(2026, 12, 10),
) : GuiaQuota {
    private val rows = initial.toMutableList()

    /** The stored row of a guía; its `gastado` mirrors the spent quota after each refresh. */
    fun guia(syncId: String): Guia = rows.single { it.syncId == syncId }

    override suspend fun guiaBySyncId(syncId: String): Guia? =
        rows.find { it.syncId == syncId }?.let { AnnualQuota.resolve(it, compras.compras.values.toList(), today) }

    override fun currentPeriod() = AnnualQuota.quotaPeriodOf(today)

    override suspend fun refreshGastado(
        guia: Guia,
        userId: String?,
    ): Result<Unit> =
        runCatching {
            val index = rows.indexOfFirst { it.syncId == guia.syncId }
            check(index >= 0) { "Guía no encontrada: ${guia.syncId}" }
            AnnualQuota.refreshedRow(rows[index], guia, compras.compras.values.toList(), today)?.let { rows[index] = it }
        }
}
