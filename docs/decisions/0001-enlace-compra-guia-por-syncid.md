# ADR-0001: Enlace compra-guía por syncId

- Estado: aceptada
- Fecha: 2026-12-08
- Decisores: propietario del proyecto (gates `define` y `tasks` de `specs/compra-guia-link/`, 2026-12-08)

## Contexto

`Compra.idPosGuia` guarda el id local de Room de la guía. Al descargar las guías (instalación limpia,
otro dispositivo o nueva sesión) se insertan con `id = 0` y reciben ids nuevos, así que el enlace por id
local apunta a otra guía o a ninguna. Cinco sitios resolvían la guía así. El resultado fueron compras que
no se podían editar ni borrar, y cupo ajustado en una guía equivocada.

Las compras guardadas desde 3.3.0 ya llevan `guiaSyncId`. Las de 2.x/3.x no lo llevan: su `syncId` es un
UUID v3 determinista y su `idPosGuia` es el id antiguo de la guía, que `TolerantParsers` y
`MIGRATION_32_33` ya convierten en `deterministicSyncId("Guia", id)`.

## Decisión

- Una compra se enlaza con su guía por el `syncId` de la guía, mediante una regla única,
  `CompraGuiaLink.guiaSyncIdOf` (`data/sync/`):
  1. su `guiaSyncId`, si no está en blanco;
  2. si la compra es antigua (`syncId` UUID v3) e `idPosGuia > 0`, `deterministicSyncId("Guia", idPosGuia)`;
  3. si no, la compra no tiene guía. Nunca se adivina.
- El enlace derivado se calcula al leer y no se persiste: sin migración de Room y sin cambios en el
  parser, el merge o el outbox. Cuando se edita y guarda una compra antigua, su `guiaSyncId` queda escrito
  y sube por el outbox como cualquier edición.
- Los casos de uso de compra llegan a las guías por el puerto `GuiaQuota` (`guiaOf` = regla +
  `guiaBySyncId`; `adjustGastado` por `syncId`) y a las compras por `CompraStore`.
- Una compra cuya guía no está en el dispositivo se puede borrar (sin tocar ningún cupo, con aviso), pero
  no se puede guardar.
- `idPosGuia` se sigue escribiendo (id local) para los clientes antiguos, pero solo lo lee la regla.

## Consecuencias

### Positivas
- El enlace es estable entre dispositivos y sesiones.
- Una sola regla, probada en `commonTest` junto con los casos de uso, a través de los puertos.
- Sin cambio de esquema ni del formato de sync; se puede revertir sin tocar datos.

### Negativas
- El paso 2 depende de que las compras antiguas apunten a guías antiguas con `syncId` determinista (la
  misma hipótesis que `MIGRATION_32_33`). En datos 2.x donde `idPosGuia` era una posición de lista, el
  enlace puede caer en otra guía antigua.
- Las compras antiguas que nunca se editan siguen sin `guiaSyncId` guardado: cada lectura lo deriva.
- Una compra sin guía no se puede editar hasta que su guía aparezca en el dispositivo.

## Alternativas consideradas

- Casar al descargar con el `id` remoto de la guía: cada subida de una guía desde 4.x lo reescribe con el
  id local del dispositivo (`SyncOutboxDrainer` sube la entidad entera).
- Migración 33→34 que rellene `guiaSyncId`, más rellenarlo en `TolerantParsers.parseCompra`: es
  irreversible, toca el sync y no cura filas ya descargadas con el mismo `updatedAt`.
- Derivar el enlace para toda compra sin `guiaSyncId`: una compra reciente con id local N caería en la
  guía antigua N.
- Cambiar los cinco sitios a `syncId` sin una regla común: la regla quedaría duplicada y sin tests.
