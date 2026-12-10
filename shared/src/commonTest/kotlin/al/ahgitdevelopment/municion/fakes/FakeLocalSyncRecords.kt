package al.ahgitdevelopment.municion.fakes

import al.ahgitdevelopment.municion.data.local.room.entities.Compra
import al.ahgitdevelopment.municion.data.local.room.entities.Guia
import al.ahgitdevelopment.municion.data.local.room.entities.Licencia
import al.ahgitdevelopment.municion.data.local.room.entities.Tirada
import al.ahgitdevelopment.municion.data.sync.LocalSyncRecords

/**
 * Fixed local records per type (tombstones included, like the Room adapter). [onRead] runs on each
 * read with the type name ("licencias", "guias", "compras", "tiradas"), before the list is returned,
 * so a test can simulate a local write that lands while a caller holds the older list.
 */
class FakeLocalSyncRecords(
    private val licencias: List<Licencia> = emptyList(),
    private val guias: List<Guia> = emptyList(),
    private val compras: List<Compra> = emptyList(),
    private val tiradas: List<Tirada> = emptyList(),
    private val onRead: suspend (type: String) -> Unit = {},
) : LocalSyncRecords {
    override suspend fun licencias(): List<Licencia> = licencias.also { onRead("licencias") }

    override suspend fun guias(): List<Guia> = guias.also { onRead("guias") }

    override suspend fun compras(): List<Compra> = compras.also { onRead("compras") }

    override suspend fun tiradas(): List<Tirada> = tiradas.also { onRead("tiradas") }
}
