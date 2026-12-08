package al.ahgitdevelopment.municion.domain.usecase

import al.ahgitdevelopment.municion.data.local.room.entities.Compra

/** Purchase writes used by the purchase use cases. Implemented over Room in `CompraRepository`. */
interface CompraStore {
    suspend fun saveCompra(
        compra: Compra,
        userId: String? = null,
    ): Result<Long>

    suspend fun updateCompra(
        compra: Compra,
        userId: String? = null,
    ): Result<Unit>

    suspend fun deleteCompra(
        compra: Compra,
        userId: String? = null,
    ): Result<Unit>
}
