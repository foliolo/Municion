package al.ahgitdevelopment.municion.fakes

import al.ahgitdevelopment.municion.data.local.room.entities.Compra
import al.ahgitdevelopment.municion.domain.usecase.CompraStore

/** In-memory [CompraStore]: [compras] holds the live purchases, keyed by id. */
class FakeCompraStore(
    vararg initial: Compra,
) : CompraStore {
    val compras = initial.associateBy { it.id }.toMutableMap()
    private var nextId = (compras.keys.maxOrNull() ?: 0) + 1

    override suspend fun saveCompra(
        compra: Compra,
        userId: String?,
    ): Result<Long> {
        val id = nextId++
        compras[id] = compra.copy(id = id)
        return Result.success(id.toLong())
    }

    override suspend fun updateCompra(
        compra: Compra,
        userId: String?,
    ): Result<Unit> {
        compras[compra.id] = compra
        return Result.success(Unit)
    }

    override suspend fun deleteCompra(
        compra: Compra,
        userId: String?,
    ): Result<Unit> {
        compras.remove(compra.id)
        return Result.success(Unit)
    }
}
