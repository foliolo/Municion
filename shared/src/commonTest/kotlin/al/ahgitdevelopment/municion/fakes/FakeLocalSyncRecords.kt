package al.ahgitdevelopment.municion.fakes

import al.ahgitdevelopment.municion.data.local.room.entities.Compra
import al.ahgitdevelopment.municion.data.local.room.entities.Guia
import al.ahgitdevelopment.municion.data.local.room.entities.Licencia
import al.ahgitdevelopment.municion.data.local.room.entities.Tirada
import al.ahgitdevelopment.municion.data.sync.LocalSyncRecords

/** Fixed local records per type (tombstones included, like the Room adapter). */
class FakeLocalSyncRecords(
    private val licencias: List<Licencia> = emptyList(),
    private val guias: List<Guia> = emptyList(),
    private val compras: List<Compra> = emptyList(),
    private val tiradas: List<Tirada> = emptyList(),
) : LocalSyncRecords {
    override suspend fun licencias(): List<Licencia> = licencias

    override suspend fun guias(): List<Guia> = guias

    override suspend fun compras(): List<Compra> = compras

    override suspend fun tiradas(): List<Tirada> = tiradas
}
