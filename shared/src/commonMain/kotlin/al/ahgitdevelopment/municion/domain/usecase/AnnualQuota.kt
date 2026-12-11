package al.ahgitdevelopment.municion.domain.usecase

import al.ahgitdevelopment.municion.data.local.room.entities.Compra
import al.ahgitdevelopment.municion.data.local.room.entities.Guia
import al.ahgitdevelopment.municion.data.sync.CompraGuiaLink
import kotlinx.datetime.LocalDate

/**
 * The spent annual quota of a guía, derived instead of counted: the units of its store purchases dated in
 * the quota period plus the adjustment fixed by hand for that period ([Guia.ajusteGastado]). Every
 * function is pure and takes `today`, so the same guías and purchases give the same number on every
 * device and a new year starts on its own (see `AnnualQuotaTest`).
 */
object AnnualQuota {
    /**
     * Clients ≤ 4.1 kept the spent quota as a counter that never reset. Such a guía ([Guia.ajusteAnio]
     * null) has its counter read as an adjustment of the quota period that contains this date.
     */
    val LEGACY_GASTADO_DATE = LocalDate(2026, 12, 10)

    /** The quota period [today] falls in: its calendar year (the law does not define the year). */
    fun quotaPeriodOf(today: LocalDate): ClosedRange<LocalDate> = LocalDate(today.year, 1, 1)..LocalDate(today.year, 12, 31)

    /** Units [compra] takes from the quota of [period]: a live store purchase with a valid date in it, else 0. */
    fun unitsCounted(
        compra: Compra,
        period: ClosedRange<LocalDate>,
    ): Int {
        val counts =
            !compra.deleted &&
                !CreateCompraUseCase.isCompraCampoTiro(compra.tienda) &&
                compra.fechaDate()?.let { it in period } == true
        return if (counts) compra.unidades else 0
    }

    /**
     * [guia] as of [today]: [Guia.gastado] is the spent quota of the period, and [Guia.ajusteGastado] and
     * [Guia.ajusteAnio] are the adjustment of that period (0 when the stored one is of another period).
     * Only the purchases of [compras] linked to the guía ([CompraGuiaLink]) count.
     */
    fun resolve(
        guia: Guia,
        compras: List<Compra>,
        today: LocalDate,
    ): Guia = resolveLinked(guia, compras.filter { CompraGuiaLink.guiaSyncIdOf(it) == guia.syncId }, today)

    /** [resolve] for every guía, grouping the purchases by their guía once. */
    fun resolveAll(
        guias: List<Guia>,
        compras: List<Compra>,
        today: LocalDate,
    ): List<Guia> {
        val byGuia = compras.groupBy { CompraGuiaLink.guiaSyncIdOf(it) }
        return guias.map { resolveLinked(it, byGuia[it.syncId].orEmpty(), today) }
    }

    /**
     * The row to store after the purchases of a guía changed: [stored] with the adjustment of [resolved]
     * (the guía resolved before the change, so a legacy counter does not absorb the new purchase) and
     * [Guia.gastado] mirroring the new spent quota. Null when the stored row already says that.
     */
    fun refreshedRow(
        stored: Guia,
        resolved: Guia,
        compras: List<Compra>,
        today: LocalDate,
    ): Guia? {
        val row = resolve(stored.copy(ajusteGastado = resolved.ajusteGastado, ajusteAnio = resolved.ajusteAnio), compras, today)
        val unchanged =
            row.gastado == stored.gastado &&
                row.ajusteGastado == stored.ajusteGastado &&
                row.ajusteAnio == stored.ajusteAnio
        return row.takeUnless { unchanged }
    }

    private fun resolveLinked(
        guia: Guia,
        compras: List<Compra>,
        today: LocalDate,
    ): Guia {
        val period = quotaPeriodOf(today)
        val year = period.start.year
        val purchased = compras.sumOf { unitsCounted(it, period) }
        val ajuste =
            when (guia.ajusteAnio) {
                year -> guia.ajusteGastado
                // Legacy counter: what it holds beyond this period's purchases, and only in its own period.
                null -> if (LEGACY_GASTADO_DATE in period) (guia.gastado - purchased).coerceAtLeast(0) else 0
                else -> 0
            }
        return guia.copy(gastado = purchased + ajuste, ajusteGastado = ajuste, ajusteAnio = year)
    }
}
