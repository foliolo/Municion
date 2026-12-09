package al.ahgitdevelopment.municion.data.sync

import al.ahgitdevelopment.municion.data.local.room.entities.Compra

/**
 * The one rule that links a purchase to its guía across devices. [Compra.idPosGuia] is a local Room
 * id that changes when guías are downloaded again, so it is never compared with a local guía id.
 */
object CompraGuiaLink {
    /**
     * The syncId of the guía [compra] belongs to, or null when it has none:
     * 1. its stored [Compra.guiaSyncId];
     * 2. for a legacy purchase (deterministic syncId), the legacy guía id it points at, mapped the way
     *    [TolerantParsers] and the 32→33 migration mapped legacy guías;
     * 3. otherwise null: a recent purchase without a link is never guessed.
     */
    fun guiaSyncIdOf(compra: Compra): String? {
        compra.guiaSyncId?.takeIf { it.isNotBlank() }?.let { return it }
        if (SyncIdGenerator.isDeterministic(compra.syncId) && compra.idPosGuia > 0) {
            return SyncIdGenerator.deterministicSyncId("Guia", compra.idPosGuia)
        }
        return null
    }
}
