package al.ahgitdevelopment.municion.data.sync

import al.ahgitdevelopment.municion.data.local.room.entities.Compra
import al.ahgitdevelopment.municion.data.local.room.entities.Guia
import al.ahgitdevelopment.municion.data.local.room.entities.Licencia
import al.ahgitdevelopment.municion.data.local.room.entities.Tirada

/** Every local record of the synced types, tombstones included. */
interface LocalSyncRecords {
    suspend fun licencias(): List<Licencia>

    suspend fun guias(): List<Guia>

    suspend fun compras(): List<Compra>

    suspend fun tiradas(): List<Tirada>
}
