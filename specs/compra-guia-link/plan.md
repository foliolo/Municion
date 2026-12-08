# Plan — Enlace compra–guía estable entre dispositivos

- Spec: `specs/compra-guia-link/spec.md`
- Estado: `implementado`

Resumen: Una regla única enlaza cada compra con su guía por `syncId` (derivado para compras antiguas). Los casos de uso
y el formulario la usan a través de dos puertos nuevos. Sin migración Room, sin tocar parser, merge ni outbox.

## Enfoque

- Regla única `CompraGuiaLink.guiaSyncIdOf(compra): String?` en `data/sync/`, junto a `SyncIdGenerator`:
  1. `compra.guiaSyncId` si no está en blanco.
  2. Si la compra es antigua (su `syncId` es UUID v3 determinista) e `idPosGuia > 0`:
     `SyncIdGenerator.deterministicSyncId("Guia", idPosGuia)`.
  3. Si no, `null`: compra sin guía.
- El paso 2 repite la derivación de `TolerantParsers.resolveSyncId` y `MIGRATION_32_33`: la guía antigua N ya tiene
  ese `syncId` en todos los dispositivos, sin escribir nada.
- `SyncIdGenerator.isDeterministic(syncId)`: comprueba el nibble de versión 3. Lo usa el paso 2.
- Puerto `GuiaQuota` en `domain/usecase/` (mismo patrón que `AccountGateway`), implementado por `GuiaRepository`:
  - `guiaOf(compra): Guia?` — regla + `getGuiaBySyncId` (incluye guías borradas, como hoy `getGuiaById`).
  - `adjustGastado(guiaSyncId, delta, userId): Result<Unit>` — sustituye a `increment/decrementGastado(id)`.
- Puerto `CompraStore`, implementado por `CompraRepository`: `saveCompra`, `updateCompra`, `deleteCompra` (firmas actuales).
- `CreateCompraUseCase`, `UpdateCompraUseCase` y `DeleteCompraUseCase` dependen solo de los puertos y resuelven con `guiaOf`.
- `DeleteCompraUseCase` devuelve `Result<DeleteCompraOutcome>`: `Deleted` o `DeletedWithoutQuota` (tienda y sin guía).
- `CompraViewModel.deleteCompra`: con `DeletedWithoutQuota` emite un aviso `StringResource` (patrón
  `AccountSettingsViewModel.deleteMessage`); con `Deleted`, todo sigue igual.
- `CompraFormViewModel.initialize(compraId, guiaId)`: en edición carga primero la compra y luego su guía con `guiaOf`.
- `CompraFormState.fromCompra(compra, guia: Guia?)` rellena siempre los campos; sin guía marca `guiaMissing`.
- `CompraFormState` expone la comprobación de guardado; con `guiaMissing` el VM no guarda y emite el aviso (Q1).
- Al guardar, `toCompra()` lleva `guiaSyncId` = `syncId` de la guía resuelta: la compra antigua queda curada (AC8) y
  sube por el outbox como cualquier edición.
- Ruta `CompraForm(compraId: Int? = null, guiaId: Int? = null)`: crear pasa `guiaId` (id local de la lista recién
  mostrada); editar pasa solo `compraId`. `ComprasScreen` deja de pasar `idPosGuia`.
- `idPosGuia` se sigue escribiendo como hoy (id local), pero solo lo lee la regla.

## Conocimiento reutilizable

- engram: `mem_search` en el proyecto y transversal sin observaciones aplicables (#572–#579 son logs de build).
- Memoria del proyecto `project_compra_guia_link_bug`: reproducción del 2026-12-07 (guías 6, 7, 2 pasan a 1, 2, 3).
- kmp-recipes y android-skills: no aplican (sin código de plataforma ni integración nueva). Este agente no puede cargar skills.
- Tal cual: `SyncIdGenerator.deterministicSyncId` (golden tests), `GuiaRepository.getGuiaBySyncId`, puerto + fake de
  `AccountGateway`/`FakeAccountGateway`, `FakeCrashReporter`, aviso por `StringResource` de `AccountSettingsContent`.

## Evaluación de diseño

- Causa raíz: el enlace es `Compra.idPosGuia`, id local de Room; `GuiaRepository.syncFromFirebase` inserta guías con `id = 0`.
- Señales: duplicación (5 sitios resuelven por id local) · cupo con clave local · no testeable en commonTest (repos con `FirebaseDatabase`).
- Opciones:
  - A — in situ: cambiar los 5 sitios a `syncId` · coste S · deja la regla duplicada y sin tests.
  - B — refactor primero: regla única + puertos, luego el arreglo · coste M · riesgo bajo: no toca sync, outbox ni esquema.
  - C — A ahora, B registrado como deuda.
- Recomendación: B, porque la causa es la resolución duplicada, y sin puerto ningún AC se prueba en commonTest.
- Refactors aprobados:
  - R1 Puertos `GuiaQuota` y `CompraStore`; los tres casos de uso dependen de ellos; bindings Koin. Mismo comportamiento.
  - R2 Quitar consultas sin uso por id local: `CompraDao.getComprasByGuia*`, `countComprasByGuia`,
    `getTotalUnidadesByGuia`, `GuiaDao.update/increment/decrementGastado`, `CompraRepository.getComprasByGuia`.

## Decisiones

- D1 Enlace antiguo — elegida: derivarlo al leer (paso 2); descartada: casar al descargar con el `id` remoto de la
  guía, porque cada subida de una guía desde 4.x lo reescribe con el id local (`SyncOutboxDrainer` sube la entidad entera).
- D2 Sin migración — elegida: no persistir el enlace derivado; Room sigue en la versión 33. Descartada: migración
  33→34 + rellenar en `TolerantParsers.parseCompra`, porque es irreversible, toca el sync y la regla ya da lo mismo.
- D3 Solo derivan las compras antiguas — elegida: el paso 2 exige `syncId` v3; descartada: derivar para toda compra
  sin enlace, porque una compra 4.x con id local N caería en la guía antigua N (AC3).
- D4 «La guía existe» incluye guías borradas, como hoy (AC13); descartada: tratarlas como ausentes, porque bloquearía
  editar compras de guías borradas sin que nadie lo pida.
- D5 Textos nuevos en `values/` (es, idioma por defecto del proyecto) y `values-en/` (en), como el resto del repo.
- A1 Supuesto: las compras antiguas sin enlace apuntan a guías antiguas con `syncId` determinista (la misma hipótesis
  que `MIGRATION_32_33`). No verificado en los datos de la cuenta demo.
- A2 Supuesto: toda compra creada o editada por 4.x guarda `guiaSyncId`. Comprobar en implement con
  `git log -S guiaSyncId`; si falla, D3 las deja sin guía en vez de enlazarlas mal.

## Áreas afectadas

- Módulos y paquetes: `:shared` — `data/sync/`, `data/repository/`, `data/local/room/dao/` (R2), `domain/usecase/`,
  `ui/viewmodel/CompraViewModel`, `ui/forms/compra/`, `ui/compras/`, `ui/main/MainScreen`, `ui/navigation/`, `di/`.
- Source sets: todo en `commonMain`; tests en `commonTest`. Nada en `androidMain` ni `iosMain`.
- expect/actual y ports: puertos `GuiaQuota` y `CompraStore`; fakes `FakeGuiaQuota` y `FakeCompraStore` en
  `commonTest/fakes/`. Sin expect/actual.
- Capas: domain (puertos, casos de uso, `DeleteCompraOutcome`) · data (regla, repositorios, DAOs) · presentation (2 VMs,
  estado del formulario, ruta).
- DI (Koin): `singleOf(::GuiaRepository) bind GuiaQuota::class` y `singleOf(::CompraRepository) bind CompraStore::class`.
- Navegación: `CompraForm.guiaId` pasa a `Int? = null`.
- UI y diseño: aviso en el formulario de compra y snackbar en la lista. El proyecto no usa Pencil.
- i18n: `purchase_deleted_quota_unchanged` y `purchase_guia_missing` en `values/` y `values-en/`.
- Base de datos: sin cambio de esquema ni de versión (33); R2 solo quita métodos de DAO.
- Targets: Android e iOS simulador (cambia `commonMain`).

## Estrategia de test

- `commonTest/data/sync/CompraGuiaLinkTest`:
  - AC2 con DTOs antiguos pasados por `TolerantParsers` (guía `id` 6 con clave "6", compra con `idPosGuia` 6):
    el enlace es el `syncId` de la guía.
  - AC3: compra con `syncId` v4, sin enlace e `idPosGuia` 6 da `null`.
  - El enlace estable gana sobre `idPosGuia`; `idPosGuia` 0 da `null`.
- `commonTest/domain/usecase/CompraUseCasesTest` con `FakeGuiaQuota` y `FakeCompraStore`:
  - AC1: guía con id local distinto de `idPosGuia` y mismo `syncId`.
  - AC4: dos guías, una con id local igual a `idPosGuia`; el cupo cambia solo en la enlazada.
  - AC5: borra, cupo intacto, resultado `DeletedWithoutQuota`. AC13: guía borrada, como hoy.
  - AC9–AC12: las cuatro transiciones y el borrado con guía.
- `commonTest/ui/forms/compra/CompraFormStateTest`:
  - AC1 y AC6: `fromCompra` rellena los campos con y sin guía; sin guía marca `guiaMissing`.
  - AC7: la comprobación de guardado bloquea con `guiaMissing`. AC8: `toCompra` lleva el `syncId` de la guía.
- Aviso de AC5: función pura de resultado a `StringResource`, probada en commonTest. Los VMs no se instancian en test
  (dependen de repositorios concretos).
- Tests de plataforma: ninguno.
- Dispositivo: en el simulador iOS con la cuenta demo, cerrar sesión, entrar, editar y borrar compras. Solo con aprobación.
- Checks rápidos: `:shared:compileAndroidMain`, `:shared:compileKotlinIosSimulatorArm64`, `:shared:testAndroidHostTest`,
  `:shared:ktlintCheck`, `:androidApp:assembleDebug`.

## Riesgos

- A1 falla para algún usuario → sus compras antiguas quedan sin guía y se borran con aviso; nunca cupo en otra guía.
- Datos 2.x donde `idPosGuia` era posición de lista → posible enlace a otra guía antigua; misma hipótesis que ya
  aplicó `MIGRATION_32_33`; sin mitigación barata, anotado en journal.
- Guías y compras se descargan en paralelo → en el primer sync una compra puede verse sin guía un instante; si se borra
  entonces, el cupo no se ajusta, y el aviso lo dice.
- El código actual ya emite un snackbar de error al fallar el borrado, pero no se vio en el simulador → el aviso de AC5
  podría no verse; confirmarlo en dispositivo con aprobación.
- Sync: el arreglo no toca parser, merge, outbox ni reglas RTDB → sin riesgo nuevo de pérdida de datos.
