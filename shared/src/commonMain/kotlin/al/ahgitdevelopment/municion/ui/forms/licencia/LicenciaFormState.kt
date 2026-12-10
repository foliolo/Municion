package al.ahgitdevelopment.municion.ui.forms.licencia

import al.ahgitdevelopment.municion.data.local.room.entities.Licencia
import al.ahgitdevelopment.municion.resources.Res
import al.ahgitdevelopment.municion.resources.error_enter_age
import al.ahgitdevelopment.municion.resources.error_enter_issue_date
import al.ahgitdevelopment.municion.resources.error_enter_license_number
import al.ahgitdevelopment.municion.resources.error_enter_policy_number
import al.ahgitdevelopment.municion.ui.UiText

/**
 * Licencia form state. Field visibility depends on the licence type. Image upload is deferred
 * to phase 7 — [fotoUrl]/[storagePath] are preserved across edits.
 */
data class LicenciaFormState(
    val tipoLicencia: Int = 0,
    val numLicencia: String = "",
    val fechaExpedicion: String = "",
    val fechaCaducidad: String = "",
    val numAbonado: String = "",
    val numSeguro: String = "",
    val autonomia: Int = 0,
    val tipoPermisoConducir: Int = 0,
    val edad: String = "",
    val escala: Int = 0,
    val categoria: Int = 0,
    // Edit metadata / passthrough
    val licenciaId: Int = 0,
    val syncId: String = "",
    val fotoUrl: String? = null,
    val storagePath: String? = null,
    val isEditing: Boolean = false,
    // Validation errors
    val numLicenciaError: UiText? = null,
    val fechaExpedicionError: UiText? = null,
    val numSeguroError: UiText? = null,
    val edadError: UiText? = null,
) {
    val hasErrors: Boolean
        get() = listOf(numLicenciaError, fechaExpedicionError, numSeguroError, edadError).any { it != null }

    /** This form with an error on each field that stops it from being saved. */
    fun validated(): LicenciaFormState =
        copy(
            numLicenciaError = UiText(Res.string.error_enter_license_number).takeIf { numLicencia.isBlank() },
            fechaExpedicionError = UiText(Res.string.error_enter_issue_date).takeIf { fechaExpedicion.isBlank() },
            numSeguroError = UiText(Res.string.error_enter_policy_number).takeIf { showNumSeguro && numSeguro.isBlank() },
            edadError = UiText(Res.string.error_enter_age).takeIf { showEdad && edad.isBlank() },
        )

    val showEscala: Boolean get() = tipoLicencia == 0
    val showFechaCaducidad: Boolean get() = tipoLicencia != 0
    val showNumAbonado: Boolean get() = tipoLicencia in 9..11
    val showNumSeguro: Boolean get() = tipoLicencia in 9..10
    val showAutonomia: Boolean get() = tipoLicencia in 9..11
    val showPermisoConducir: Boolean get() = tipoLicencia == 12
    val showEdad: Boolean get() = tipoLicencia == 12
    val showCategoria: Boolean get() = tipoLicencia == 11

    fun toLicencia(): Licencia =
        Licencia(
            id = licenciaId,
            tipo = tipoLicencia,
            nombre = null,
            tipoPermisoConduccion = if (showPermisoConducir) tipoPermisoConducir else -1,
            edad = edad.toIntOrNull() ?: 30,
            fechaExpedicion = fechaExpedicion,
            fechaCaducidad = fechaCaducidad.ifBlank { Licencia.NO_EXPIRY_DATE },
            numLicencia = numLicencia,
            numAbonado = if (showNumAbonado) numAbonado.toIntOrNull() ?: -1 else -1,
            numSeguro = if (showNumSeguro) numSeguro.ifBlank { null } else null,
            autonomia = if (showAutonomia) autonomia else -1,
            escala = if (showEscala) escala else -1,
            categoria = if (showCategoria) categoria else -1,
            fotoUrl = fotoUrl,
            storagePath = storagePath,
            syncId = syncId,
        )

    /** A new licence gets its permanent [syncId] from [generate]; one that already has it keeps it. */
    fun withSyncId(generate: () -> String): LicenciaFormState = if (syncId.isBlank()) copy(syncId = generate()) else this

    companion object {
        fun fromLicencia(l: Licencia): LicenciaFormState =
            LicenciaFormState(
                licenciaId = l.id,
                syncId = l.syncId,
                tipoLicencia = l.tipo,
                numLicencia = l.numLicencia,
                fechaExpedicion = l.fechaExpedicion,
                fechaCaducidad = l.fechaCaducidad,
                numAbonado = l.numAbonado.takeIf { it >= 0 }?.toString() ?: "",
                numSeguro = l.numSeguro ?: "",
                autonomia = l.autonomia.takeIf { it >= 0 } ?: 0,
                tipoPermisoConducir = l.tipoPermisoConduccion.takeIf { it >= 0 } ?: 0,
                edad = l.edad.toString(),
                escala = l.escala.takeIf { it >= 0 } ?: 0,
                categoria = l.categoria.takeIf { it >= 0 } ?: 0,
                fotoUrl = l.fotoUrl,
                storagePath = l.storagePath,
                isEditing = true,
            )
    }
}
