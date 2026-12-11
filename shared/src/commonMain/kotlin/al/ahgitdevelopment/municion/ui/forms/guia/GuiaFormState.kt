package al.ahgitdevelopment.municion.ui.forms.guia

import al.ahgitdevelopment.municion.data.local.room.entities.Guia
import al.ahgitdevelopment.municion.resources.Res
import al.ahgitdevelopment.municion.resources.error_enter_brand
import al.ahgitdevelopment.municion.resources.error_enter_caliber
import al.ahgitdevelopment.municion.resources.error_enter_guide_number
import al.ahgitdevelopment.municion.resources.error_enter_model
import al.ahgitdevelopment.municion.resources.error_enter_nickname
import al.ahgitdevelopment.municion.resources.error_enter_weapon_number
import al.ahgitdevelopment.municion.resources.error_valid_quota
import al.ahgitdevelopment.municion.ui.UiText

/**
 * Guía form state. The annual quota (cupo) can be auto-derived from the weapon type unless the
 * user opts into a custom value. Image upload is deferred to phase 7 — [imagePath]/[fotoUrl]/
 * [storagePath] are preserved across edits and passed through unchanged in [toGuia].
 *
 * [gastado] shows the spent ammunition of this quota year and is saved as that year's adjustment on
 * top of its store purchases ([comprasGastado]), so next year only new purchases count.
 */
data class GuiaFormState(
    val marca: String = "",
    val modelo: String = "",
    val apodo: String = "",
    val tipoArma: Int = 0,
    val calibre1: String = "",
    val calibre2: String = "",
    val showCalibre2: Boolean = false,
    val numGuia: String = "",
    val numArma: String = "",
    val cupo: String = "",
    val gastado: String = "0",
    val customCupo: Boolean = false,
    /** This year's store purchases of the guía: [gastado] cannot be lower (they are not hidden by hand). */
    val comprasGastado: Int = 0,
    /** Quota year whose spent ammunition the form edits. */
    val ajusteAnio: Int? = null,
    /** Set when [gastado] is below [comprasGastado]: the sum the error shows. */
    val gastadoError: Int? = null,
    // Edit metadata / passthrough
    val guiaId: Int = 0,
    val syncId: String = "",
    val tipoLicencia: Int = 0,
    val imagePath: String? = null,
    val fotoUrl: String? = null,
    val storagePath: String? = null,
    val isEditing: Boolean = false,
    // Validation errors
    val marcaError: UiText? = null,
    val modeloError: UiText? = null,
    val apodoError: UiText? = null,
    val calibre1Error: UiText? = null,
    val numGuiaError: UiText? = null,
    val numArmaError: UiText? = null,
    val cupoError: UiText? = null,
) {
    val hasErrors: Boolean
        get() =
            gastadoError != null ||
                listOf(marcaError, modeloError, apodoError, calibre1Error, numGuiaError, numArmaError, cupoError).any { it != null }

    /**
     * This form with an error on each field that stops it from being saved. The spent ammunition cannot
     * hide this year's store purchases ([withGastadoChecked]): the purchases are corrected instead.
     */
    fun validated(): GuiaFormState =
        copy(
            marcaError = UiText(Res.string.error_enter_brand).takeIf { marca.isBlank() },
            modeloError = UiText(Res.string.error_enter_model).takeIf { modelo.isBlank() },
            apodoError = UiText(Res.string.error_enter_nickname).takeIf { apodo.isBlank() },
            calibre1Error = UiText(Res.string.error_enter_caliber).takeIf { calibre1.isBlank() },
            numGuiaError = UiText(Res.string.error_enter_guide_number).takeIf { numGuia.isBlank() },
            numArmaError = UiText(Res.string.error_enter_weapon_number).takeIf { numArma.isBlank() },
            cupoError = UiText(Res.string.error_valid_quota).takeIf { (cupo.toIntOrNull() ?: 0) <= 0 },
        ).withGastadoChecked()

    /** Spent ammunition is only editable when modifying an existing guía. */
    val showGastado: Boolean get() = isEditing

    private val gastadoValue: Int get() = gastado.toIntOrNull() ?: 0

    /** This state with [gastadoError] set when [gastado] is below this year's purchases. */
    fun withGastadoChecked(): GuiaFormState = copy(gastadoError = comprasGastado.takeIf { gastadoValue < it })

    fun toGuia(): Guia =
        Guia(
            id = guiaId,
            tipoLicencia = tipoLicencia,
            marca = marca,
            modelo = modelo,
            apodo = apodo,
            tipoArma = tipoArma,
            calibre1 = calibre1,
            calibre2 = if (showCalibre2) calibre2.ifBlank { null } else null,
            numGuia = numGuia,
            numArma = numArma,
            cupo = cupo.toIntOrNull() ?: 0,
            gastado = gastadoValue,
            ajusteGastado = (gastadoValue - comprasGastado).coerceAtLeast(0),
            ajusteAnio = ajusteAnio,
            imagePath = imagePath,
            fotoUrl = fotoUrl,
            storagePath = storagePath,
            syncId = syncId,
        )

    companion object {
        fun fromGuia(g: Guia): GuiaFormState =
            GuiaFormState(
                guiaId = g.id,
                syncId = g.syncId,
                tipoLicencia = g.tipoLicencia,
                marca = g.marca,
                modelo = g.modelo,
                apodo = g.apodo,
                tipoArma = g.tipoArma,
                calibre1 = g.calibre1,
                calibre2 = g.calibre2 ?: "",
                showCalibre2 = !g.calibre2.isNullOrBlank(),
                numGuia = g.numGuia,
                numArma = g.numArma,
                cupo = g.cupo.toString(),
                gastado = g.gastado.toString(),
                // [g] is resolved: its spent ammunition is this year's purchases plus its adjustment.
                comprasGastado = g.gastado - g.ajusteGastado,
                ajusteAnio = g.ajusteAnio,
                imagePath = g.imagePath,
                fotoUrl = g.fotoUrl,
                storagePath = g.storagePath,
                isEditing = true,
            )
    }
}
