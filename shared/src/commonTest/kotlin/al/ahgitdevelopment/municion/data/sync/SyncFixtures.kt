package al.ahgitdevelopment.municion.data.sync

import al.ahgitdevelopment.municion.data.local.room.entities.Compra
import al.ahgitdevelopment.municion.data.local.room.entities.Guia
import al.ahgitdevelopment.municion.data.local.room.entities.Licencia
import al.ahgitdevelopment.municion.data.local.room.entities.Tirada

/** Complete synced records of the four entity types, with a fixed `updatedAt`. */
internal object SyncFixtures {
    const val UPDATED_AT = 1_765_000_000_000L

    fun licencia(
        syncId: String = "lic-1",
        deleted: Boolean = false,
        updatedAt: Long = UPDATED_AT,
        dataQuality: String = "ok",
    ) = Licencia(
        tipo = 1,
        edad = 40,
        fechaExpedicion = "01/01/2020",
        fechaCaducidad = "01/01/2030",
        numLicencia = "B-123",
        updatedAt = updatedAt,
        syncId = syncId,
        deleted = deleted,
        deletedAt = if (deleted) updatedAt else null,
        dataQuality = dataQuality,
    )

    fun guia(
        syncId: String = "guia-1",
        deleted: Boolean = false,
        updatedAt: Long = UPDATED_AT,
        dataQuality: String = "ok",
    ) = Guia(
        tipoLicencia = 1,
        marca = "Beretta",
        modelo = "686",
        apodo = "Escopeta",
        tipoArma = 1,
        calibre1 = "12",
        numGuia = "G-1",
        numArma = "A-1",
        cupo = 1000,
        gastado = 150,
        updatedAt = updatedAt,
        syncId = syncId,
        deleted = deleted,
        deletedAt = if (deleted) updatedAt else null,
        dataQuality = dataQuality,
    )

    fun compra(
        syncId: String = "compra-1",
        deleted: Boolean = false,
        updatedAt: Long = UPDATED_AT,
        dataQuality: String = "ok",
    ) = Compra(
        idPosGuia = 1,
        calibre1 = "12",
        unidades = 250,
        precio = 62.5,
        fecha = "15/03/2026",
        tipo = "Cartucho",
        peso = 32,
        marca = "Fiocchi",
        updatedAt = updatedAt,
        syncId = syncId,
        guiaSyncId = "guia-1",
        deleted = deleted,
        deletedAt = if (deleted) updatedAt else null,
        dataQuality = dataQuality,
    )

    fun tirada(
        syncId: String = "tirada-1",
        deleted: Boolean = false,
        updatedAt: Long = UPDATED_AT,
        dataQuality: String = "ok",
    ) = Tirada(
        descripcion = "Tirada social",
        localizacion = "Galería Municipal",
        modalidad = Tirada.MODALIDAD_PRECISION,
        fecha = "20/04/2026",
        puntuacion = 540,
        updatedAt = updatedAt,
        syncId = syncId,
        deleted = deleted,
        deletedAt = if (deleted) updatedAt else null,
        dataQuality = dataQuality,
    )
}
