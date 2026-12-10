package al.ahgitdevelopment.municion.ui.licencias

import al.ahgitdevelopment.municion.data.local.room.entities.Licencia
import al.ahgitdevelopment.municion.resources.Res
import al.ahgitdevelopment.municion.resources.license_status_active
import al.ahgitdevelopment.municion.resources.license_status_expired
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource

/** What a licence card says about its expiry. */
sealed interface LicenciaStatus {
    data object Expired : LicenciaStatus

    data class ExpiresIn(
        val days: Int,
    ) : LicenciaStatus

    data object Active : LicenciaStatus
}

fun Licencia.status(): LicenciaStatus =
    when {
        estaCaducada() -> LicenciaStatus.Expired
        caducaProxima() -> LicenciaStatus.ExpiresIn((diasHastaCaducidad() ?: 0).toInt())
        else -> LicenciaStatus.Active
    }

@Composable
fun LicenciaStatus.label(): String =
    when (this) {
        LicenciaStatus.Expired -> stringResource(Res.string.license_status_expired)
        is LicenciaStatus.ExpiresIn -> "Caduca en $days días"
        LicenciaStatus.Active -> stringResource(Res.string.license_status_active)
    }
