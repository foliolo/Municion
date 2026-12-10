package al.ahgitdevelopment.municion.data.sync

import al.ahgitdevelopment.municion.data.local.room.dao.CompraDao
import al.ahgitdevelopment.municion.data.local.room.dao.GuiaDao
import al.ahgitdevelopment.municion.data.local.room.dao.LicenciaDao
import al.ahgitdevelopment.municion.data.local.room.dao.TiradaDao
import al.ahgitdevelopment.municion.data.local.room.entities.Compra
import al.ahgitdevelopment.municion.data.local.room.entities.Guia
import al.ahgitdevelopment.municion.data.local.room.entities.Licencia
import al.ahgitdevelopment.municion.data.local.room.entities.Tirada

/** [LocalSyncRecords] over Room. */
class RoomLocalSyncRecords(
    private val licenciaDao: LicenciaDao,
    private val guiaDao: GuiaDao,
    private val compraDao: CompraDao,
    private val tiradaDao: TiradaDao,
) : LocalSyncRecords {
    override suspend fun licencias(): List<Licencia> = licenciaDao.getAllLicenciasIncludingDeleted()

    override suspend fun guias(): List<Guia> = guiaDao.getAllGuiasIncludingDeleted()

    override suspend fun compras(): List<Compra> = compraDao.getAllComprasIncludingDeleted()

    override suspend fun tiradas(): List<Tirada> = tiradaDao.getAllTiradasIncludingDeleted()
}
