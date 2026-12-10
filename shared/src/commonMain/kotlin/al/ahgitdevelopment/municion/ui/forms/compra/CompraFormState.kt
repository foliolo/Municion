package al.ahgitdevelopment.municion.ui.forms.compra

import al.ahgitdevelopment.municion.data.local.room.entities.Compra
import al.ahgitdevelopment.municion.data.local.room.entities.Guia
import al.ahgitdevelopment.municion.domain.usecase.AnnualQuota
import al.ahgitdevelopment.municion.domain.usecase.CreateCompraUseCase
import al.ahgitdevelopment.municion.resources.Res
import al.ahgitdevelopment.municion.resources.error_enter_ammo_type
import al.ahgitdevelopment.municion.resources.error_enter_brand
import al.ahgitdevelopment.municion.resources.error_enter_caliber
import al.ahgitdevelopment.municion.resources.error_enter_date
import al.ahgitdevelopment.municion.resources.error_exceeds_quota
import al.ahgitdevelopment.municion.resources.error_select_purchase_place
import al.ahgitdevelopment.municion.resources.error_valid_price
import al.ahgitdevelopment.municion.resources.error_valid_units
import al.ahgitdevelopment.municion.resources.error_valid_weight
import al.ahgitdevelopment.municion.resources.purchase_guia_missing
import al.ahgitdevelopment.municion.ui.UiText
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource

/**
 * Compra form state. The purchase is tied to a parent [Guia] by [guiaSyncId]; [guiaId] (the guía's
 * local id) becomes [Compra.idPosGuia]. Image upload is deferred — [imagePath]/[fotoUrl]/[storagePath]
 * are preserved across edits.
 *
 * Spanish law: ammunition bought IN A STORE counts against the annual quota; ammunition bought AT
 * THE SHOOTING RANGE ("campo de tiro") does not (consumed on site). [excedeCupo] respects this, and
 * only counts a purchase dated in [quotaPeriod] ([AnnualQuota.unitsCounted]).
 */
data class CompraFormState(
    val calibre1: String = "",
    val calibre2: String = "",
    val showCalibre2: Boolean = false,
    val marca: String = "",
    val tipo: String = "",
    val peso: String = "",
    val unidades: String = "",
    val precio: String = "",
    val fecha: String = "",
    val tienda: String = "",
    val valoracion: Float = 0f,
    // Parent guía + quota context
    val guiaId: Int = 0,
    val guiaSyncId: String? = null,
    val cupoDisponible: Int = 0,
    val cupoTotal: Int = 0,
    /** Quota period of [cupoDisponible]; a purchase dated outside it takes nothing from it. */
    val quotaPeriod: ClosedRange<LocalDate>? = null,
    // Edit metadata / passthrough
    val compraId: Int = 0,
    val syncId: String = "",
    val imagePath: String? = null,
    val fotoUrl: String? = null,
    val storagePath: String? = null,
    val isEditing: Boolean = false,
    /** Editing a purchase whose guía is not on this device: shown, but not saved. */
    val guiaMissing: Boolean = false,
    // Validation errors
    val calibre1Error: UiText? = null,
    val marcaError: UiText? = null,
    val tipoError: UiText? = null,
    val pesoError: UiText? = null,
    val unidadesError: UiText? = null,
    val precioError: UiText? = null,
    val fechaError: UiText? = null,
    val tiendaError: UiText? = null,
) {
    val hasErrors: Boolean
        get() =
            listOf(calibre1Error, marcaError, tipoError, pesoError, unidadesError, precioError, fechaError, tiendaError)
                .any { it != null }

    /** This form with an error on each field that stops it from being saved. */
    fun validated(): CompraFormState {
        val units = unidades.toIntOrNull()
        return copy(
            calibre1Error = UiText(Res.string.error_enter_caliber).takeIf { calibre1.isBlank() },
            marcaError = UiText(Res.string.error_enter_brand).takeIf { marca.isBlank() },
            tipoError = UiText(Res.string.error_enter_ammo_type).takeIf { tipo.isBlank() },
            pesoError = UiText(Res.string.error_valid_weight).takeIf { (peso.toIntOrNull() ?: 0) <= 0 },
            unidadesError =
                when {
                    units == null || units <= 0 -> UiText(Res.string.error_valid_units)
                    excedeCupo -> UiText(Res.string.error_exceeds_quota, listOf(cupoDisponible))
                    else -> null
                },
            precioError = UiText(Res.string.error_valid_price).takeIf { (precio.replace(",", ".").toDoubleOrNull() ?: -1.0) < 0.0 },
            fechaError = UiText(Res.string.error_enter_date).takeIf { fecha.isBlank() },
            tiendaError = UiText(Res.string.error_select_purchase_place).takeIf { tienda.isBlank() },
        )
    }

    /** Whether this purchase is at the shooting range (does not consume quota). */
    val isCompraCampoTiro: Boolean get() = CreateCompraUseCase.isCompraCampoTiro(tienda)

    /**
     * Whether the entered units exceed the available quota. A purchase that does not count against it
     * (shooting range, or dated outside [quotaPeriod]) never exceeds it.
     */
    val excedeCupo: Boolean
        get() {
            val counted = quotaPeriod?.let { AnnualQuota.unitsCounted(toCompra(), it) } ?: 0
            return counted > 0 && counted > cupoDisponible
        }

    /** Why this purchase cannot be saved regardless of its fields, or null when it can. */
    val saveBlocker: StringResource?
        get() = if (guiaMissing) Res.string.purchase_guia_missing else null

    /** This state with [tienda] set to the default place when it has none; [options] come from `lugar_compra`. */
    fun withDefaultTienda(options: List<String>): CompraFormState =
        if (tienda.isBlank() && options.isNotEmpty()) copy(tienda = options.first()) else this

    fun toCompra(): Compra =
        Compra(
            id = compraId,
            idPosGuia = guiaId,
            calibre1 = calibre1,
            calibre2 = if (showCalibre2) calibre2.ifBlank { null } else null,
            unidades = unidades.toIntOrNull() ?: 0,
            precio = precio.replace(",", ".").toDoubleOrNull() ?: 0.0,
            fecha = fecha,
            tipo = tipo,
            peso = peso.toIntOrNull() ?: 0,
            marca = marca,
            tienda = tienda.ifBlank { null },
            valoracion = valoracion,
            imagePath = imagePath,
            fotoUrl = fotoUrl,
            storagePath = storagePath,
            syncId = syncId,
            guiaSyncId = guiaSyncId,
        )

    companion object {
        /**
         * Initial state for editing an existing purchase, with quota context from its [guia]. Without
         * a guía on this device the fields are still filled, and [guiaMissing] blocks saving.
         */
        fun fromCompra(
            compra: Compra,
            guia: Guia?,
            quotaPeriod: ClosedRange<LocalDate>,
        ): CompraFormState =
            CompraFormState(
                quotaPeriod = quotaPeriod,
                compraId = compra.id,
                syncId = compra.syncId,
                guiaId = guia?.id ?: compra.idPosGuia,
                // The resolved guía's syncId, so an edited legacy purchase is saved with a stable link.
                guiaSyncId = guia?.syncId ?: compra.guiaSyncId,
                guiaMissing = guia == null,
                calibre1 = compra.calibre1,
                calibre2 = compra.calibre2 ?: "",
                showCalibre2 = !compra.calibre2.isNullOrBlank(),
                marca = compra.marca,
                tipo = compra.tipo,
                peso = compra.peso.toString(),
                unidades = compra.unidades.toString(),
                precio = compra.precio.toString(),
                fecha = compra.fecha,
                tienda = compra.tienda ?: "",
                valoracion = compra.valoracion,
                imagePath = compra.imagePath,
                fotoUrl = compra.fotoUrl,
                storagePath = compra.storagePath,
                // When editing, only add back the units the original purchase took from this period's quota.
                cupoDisponible = guia?.let { it.disponible() + AnnualQuota.unitsCounted(compra, quotaPeriod) } ?: 0,
                cupoTotal = guia?.cupo ?: 0,
                isEditing = true,
            )

        /** Initial empty state for a new purchase, prefilled from the parent guía. */
        fun fromGuia(
            guia: Guia,
            fecha: String,
            quotaPeriod: ClosedRange<LocalDate>,
        ): CompraFormState =
            CompraFormState(
                quotaPeriod = quotaPeriod,
                guiaId = guia.id,
                guiaSyncId = guia.syncId,
                calibre1 = guia.calibre1,
                calibre2 = guia.calibre2 ?: "",
                showCalibre2 = !guia.calibre2.isNullOrBlank(),
                fecha = fecha,
                cupoDisponible = guia.disponible(),
                cupoTotal = guia.cupo,
                isEditing = false,
            )
    }
}
