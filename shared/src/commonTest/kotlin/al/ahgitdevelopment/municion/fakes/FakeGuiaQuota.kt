package al.ahgitdevelopment.municion.fakes

import al.ahgitdevelopment.municion.data.local.room.entities.Compra
import al.ahgitdevelopment.municion.data.local.room.entities.Guia
import al.ahgitdevelopment.municion.domain.usecase.GuiaQuota

/** In-memory [GuiaQuota] over a list of guías; [guia] reads back the current state of one by syncId. */
class FakeGuiaQuota(
    vararg initial: Guia,
) : GuiaQuota {
    private val guias = initial.toMutableList()

    fun guia(syncId: String): Guia = guias.single { it.syncId == syncId }

    override suspend fun guiaOf(compra: Compra): Guia? = guias.find { it.id == compra.idPosGuia }

    override suspend fun adjustGastado(
        guiaSyncId: String,
        delta: Int,
        userId: String?,
    ): Result<Unit> =
        runCatching {
            val index = guias.indexOfFirst { it.syncId == guiaSyncId }
            check(index >= 0) { "Guía no encontrada: $guiaSyncId" }
            guias[index] = guias[index].let { it.copy(gastado = (it.gastado + delta).coerceAtLeast(0)) }
        }
}
