# Journal — Enlace compra–guía estable entre dispositivos

Log de solo-añadir de esta feature. Nada aquí es normativo: lo son el spec, el plan y las tareas. Aquí
vive todo lo que si no los inflaría, para que sigan siendo baratos de releer. Los agentes lo leen por
secciones, nunca entero.

Añade las entradas al final de su sección. Nunca reescribas ni borres una anterior: táchala si resultó
ser incorrecta y di por qué.

## Descubrimiento

### 2026-12-08 — define

Raíz: `shared/src/commonMain/kotlin/al/ahgitdevelopment/municion/`.

**Camino de los datos del enlace**

- `data/local/room/entities/Compra.kt`: `idPosGuia: Int` (columna `id_pos_guia`, indexada) y `guiaSyncId: String?`
  (columna `guia_sync_id`, indexada). `Guia.kt`: `id` autoincremental + `syncId` (índice único).
- Subida: `SyncOutboxEnqueuer` serializa la entidad entera (incluido `id` local) y `SyncOutboxDrainer.process`
  la escribe con `MunicionRtdbDatasource.writeGuia/writeCompra` en `users/{uid}/db/{col}/{syncId}`. Consecuencia:
  el campo `id` de una guía en Firebase pasa a ser el id local del último dispositivo 4.x que la subió (p. ej. tras
  un `incrementGastado`). Por eso casar compras antiguas con el `id` remoto de la guía no es fiable (D1).
- Bajada: `SyncDataUseCase.syncFromFirebase` lanza las cuatro colecciones en paralelo (`async`). `GuiaRepository` y
  `CompraRepository.syncFromFirebase` insertan con `parsed.copy(id = 0)` si no hay local → ids nuevos 1..n.
  Solo hacen upsert si `parsed.updatedAt > local.updatedAt`: rellenar el enlace en el parser no curaría filas ya
  descargadas con el mismo `updatedAt` (uno de los motivos de D2).
- `data/sync/TolerantParsers.parseCompra`: copia `idPosGuia` y `guiaSyncId` (`nb()` → `null` si en blanco).
  `resolveSyncId`: `dto.syncId` válido → clave UUID → `deterministicSyncId(tipo, dto.id ?: clave.toInt())`.
  Las guías antiguas (clave Int, sin `syncId`) obtienen `deterministicSyncId("Guia", id)`, igual que en
  `MIGRATION_32_33` (`data/local/room/MunicionDatabase.kt:341-385`), que además enlazó
  `guia_sync_id` vía `g.id = compras.id_pos_guia` en las instalaciones que migraron desde 3.x.
- `SyncIdGenerator`: `newSyncId()` = UUID v4 aleatorio; `deterministicSyncId` = UUID v3 (MD5 de
  `municion:v1:<tabla>:<id>`), con golden tests en `SyncIdGeneratorTest` (`"Guia", 1` → `f052a6d9-…`).
  El nibble de versión distingue una entidad antigua (v3) de una creada en 3.3+/4.x (v4): base de D3.

**Consumidores del enlace por id local (los 5 sitios)**

- `domain/usecase/CreateCompraUseCase.kt:31` `getGuiaById(compra.idPosGuia)`; `:43` `incrementGastado(guia.id)`.
- `domain/usecase/UpdateCompraUseCase.kt:23` `getGuiaById(newCompra.idPosGuia)`; `:55/:57` increment/decrement.
- `domain/usecase/DeleteCompraUseCase.kt:20` `decrementGastado(compra.idPosGuia, …).getOrThrow()` antes de borrar:
  si la guía no está, `GuiaRepository.decrementGastado` lanza `error("Guía no encontrada")` y la compra no se borra.
- `ui/forms/compra/CompraFormViewModel.kt:71` `getGuiaById(guiaId) ?: return@launch` → estado vacío
  («Cupo disponible 0 / 0», sin calibre), y `save()` falla en el caso de uso.
- `ui/compras/ComprasScreen.kt:82` navega con `CompraForm(compraId, guiaId = it.idPosGuia)`.
- `ui/forms/compra/CompraFormState.kt:98` `guiaSyncId = compra.guiaSyncId ?: guia.syncId`: si la guía se resolvió
  mal por colisión de ids, una edición persiste el enlace equivocado (fuera de alcance, irreversible sin datos extra).
- Creación: `ui/main/MainScreen.kt:125` `CompraForm(guiaId = guia.id)` con la guía elegida en la lista; correcto en
  el dispositivo. `CompraFormState.fromGuia` pone `guiaSyncId = guia.syncId` (base de A2).

**Código muerto por id local (R2)**: `CompraDao.getComprasByGuiaFlow/getComprasByGuia/countComprasByGuia/
getTotalUnidadesByGuia`, `CompraRepository.getComprasByGuia` y `GuiaDao.updateGastado/incrementGastado/
decrementGastado` no tienen llamadores. `CompraDao.getComprasByGuiaSyncId` tampoco; se deja (no usa id local).
`GuiaDao.resetAllGastado` tampoco se llama (reinicio anual pendiente, fuera de alcance).

**Testabilidad**: `GuiaRepository`/`CompraRepository` son clases finales que exigen `MunicionRtdbDatasource`, y esta
exige un `FirebaseDatabase` de GitLive: no se pueden construir en `commonTest`. Mokkery está sin `allOpen`.
Precedente de costura: `domain/usecase/AccountGateway.kt` + `commonTest/fakes/FakeAccountGateway.kt`.
Los VMs de compra dependen de repositorios concretos → se prueba la lógica pura (estado del formulario, mapeo de avisos).

**Mensajes**: `CompraViewModel.run` ya convierte el fallo de borrado en `EntityUiState.Error` y `ComprasContent`
muestra `"Error: …"` por snackbar. Leyendo el código el mensaje debería verse; en el simulador no se vio. Sin explicar
(¿snackbar tapado por el banner o la barra inferior?). Los textos de estos VMs están en español a mano (deuda previa).
`values/strings.xml` es español (idioma por defecto) y `values-en/` inglés: el repo invierte la convención de la regla
de oro 1; los textos nuevos siguen al repo (D5).

**Conocimiento previo**: engram sin observaciones aplicables (proyecto y transversal; #572–#579 son logs de build).
Memoria `project_compra_guia_link_bug` (reproducción con la cuenta demo: guías con `id` remoto 6, 7, 2 → locales
1, 2, 3; compras con `idPosGuia` 6/7 y `guia_sync_id` vacío). `internal-docs/SYNC_REDESIGN.md` §2 BUG #11 y §4.2 ya
preveían sustituir `idPosGuia` por `guiaSyncId`. kmp-recipes / android-skills: no aplican.

**No comprobado**: el `syncId` real de las guías de la cuenta demo (A1); el historial de `guiaSyncId` en
`CompraFormState` (A2); si 3.3.0 llegó a producción (si llegó, sus compras ya traen `guiaSyncId`).

## Hallazgos

### <YYYY-MM-DD> — <título corto>

<Una medición base, un comportamiento sorprendente, un sondeo de un endpoint, un enfoque descartado y
el motivo.>

### 2026-12-08 — T1 línea base de tests

`:shared:testAndroidHostTest --rerun` en verde antes de tocar código: 46 tests, 0 fallos (SyncIdGenerator 4,
SyncOutboxConfig 5, TolerantParsers 6, DeleteAccountUseCase 13, LicenseReminders 12, CompraFormState 6).

### 2026-12-08 — T2 comprobación de A2 (`git log -S guiaSyncId`)

A2 se sostiene. 3.3.0 (`493e76b`, «Database sync refactor») ya rellenaba `guiaSyncId` al guardar
(`CompraRepository` de 3.3.0 lo toma de la guía padre; `LegacyConverter` lo deriva con `deterministicSyncId`).
En 4.x, desde el primer formulario KMP (`2192803`, 2026-06-09), `CompraFormState.fromGuia` pone
`guiaSyncId = guia.syncId` y `fromCompra` conserva `compra.guiaSyncId ?: guia.syncId`; `TolerantParsers.parseCompra`
y `CompraDto` lo transportan. Ninguna versión 3.3+/4.x crea compras con `syncId` v4 sin enlace, salvo que la guía
padre ya tuviera `syncId` en blanco (imposible: `saveGuia`/`updateGuia` lo rellenan).

### 2026-12-08 — implement: rojo → verde

- R1 (T7–T8): 11 tests de caracterización contra los puertos; no podían ejecutarse contra el código previo
  (A3: los casos de uso exigían repositorios con `FirebaseDatabase`). En verde al cerrar T9 (57 tests).
- Rojo (T11–T21), con stubs `TODO()` solo para compilar: 73 tests, 15 fallos. `NotImplementedError` en
  `isDeterministic`, `guiaSyncIdOf`, `notice()`, `saveBlocker` y `fromCompra(…, null)`. Los tres de casos
  de uso fallan por la resolución por id local: AC1 `updated.isSuccess` falso (guía no encontrada), AC4
  `expected:<650> but was:<600>` (el cupo cambió en la otra guía), AC5 `expected:<DeletedWithoutQuota> but
  was:<Deleted>` (descontó de la guía que coincide por id local).
- T21 (AC8) en verde desde el principio: `fromCompra` ya guardaba `compra.guiaSyncId ?: guia.syncId`. Se
  queda como guarda; T28 lo cambia a `guia?.syncId ?: compra.guiaSyncId`, equivalente con la regla.
- Verde: T22–T23 → 7 tests; T24–T27 → 69 con el formulario aparte (commit comprobado aislado); T28 → 73/73.
- Orden: T26 (strings) se hizo en la fase de rojo, porque `Res.string.*` debe existir para compilar T18/T20.
  El cambio de firma de `DeleteCompraUseCase` a `Result<DeleteCompraOutcome>` también, para que compilara
  T17; el comportamiento (tienda sin guía) llegó en T25.
- Nombres: los tests de este spec empiezan por `compra-guia-link` para no confundirse con los `AC8`/`AC9`/
  `AC17` de `appstore-resubmission` en `CompraFormStateTest`.

### 2026-12-08 — implement: decisiones menores

- `CompraViewModel.deleteCompra`: con `DeletedWithoutQuota` el aviso sustituye al «Compra eliminada»
  (un solo snackbar; el texto empieza por «Compra eliminada.»). `run` pasa a apoyarse en `launchOperation`.
- `CompraFormScreen`: la línea de cupo se extrajo a `CompraQuotaInfo` (sin estado, con dos `@Preview`) y usa
  el string existente `info_available_quota` en lugar del texto escrito a mano: ahora dice «… unidades».
- `GuiaRepository.getGuiaBySyncId` (sin otros llamadores) pasa a ser el `guiaBySyncId` del puerto.
- T35: `git diff fb5f616` de `shared/androidApp/iosApp` sin `BuildConfig`, tipo de build, launch arguments,
  entorno, región ni fecha; solo coinciden las `@Preview`.

## Deuda de diseño

### 2026-12-08 — `gastado` es un contador guardado, no un valor derivado

`Guia.gastado` se incrementa y decrementa en cada operación de compra y se sincroniza como campo (gana la última
escritura). Dos dispositivos editando a la vez, o un fallo entre guardar la compra y ajustar el cupo (las dos
escrituras no son atómicas en `CreateCompraUseCase`/`DeleteCompraUseCase`), lo desvían. Derivarlo (suma de
compras de tienda del año) lo arreglaría y resolvería también el reinicio anual, que hoy nunca se aplica
(`GuiaDao.resetAllGastado` sin llamadores). Esperó porque cambia la semántica de un campo que leen clientes 3.x.
Disparador: ticket del reinicio anual del cupo.

### 2026-12-08 — textos en español escritos a mano en los VMs de compra

`CompraViewModel` y `CompraFormViewModel` emiten mensajes como `"Compra eliminada"` o `"Introduce el calibre"` sin
externalizar. Este spec solo externaliza los textos nuevos. Disparador: cualquier cambio de i18n en formularios.

## Cambios tras la aprobación

### <YYYY-MM-DD> — <qué cambió>

<Lo escribe el paso `change`: qué se movió, por qué y qué documentos se actualizaron.>

## Hallazgos de converge

### <YYYY-MM-DD>

<Lo escribe el paso `converge`: qué criterios se verificaron y contra qué ficheros, qué dijeron los
checks y qué huecos se añadieron a `tasks.md`.>

### 2026-12-08

Revisado sobre `0558e2b`, con el diff `177f5f0..2990776`. `appstore-resubmission` (`ba6ad7a`), el arreglo del
calendario Android (`c445dd7`) y el Fastfile (`0558e2b`) no se tratan como alcance de este spec.

- Checks, con `gradle-signal.sh`, todos en verde:
  - `:shared:testAndroidHostTest --rerun`: 73 tests y 0 fallos. Este spec aporta 27: `CompraUseCasesTest` 14,
    `CompraGuiaLinkTest` 5, `CompraFormStateTest` 4, `SyncIdGeneratorTest` 2 y `CompraDeleteNoticeTest` 2.
  - `:shared:compileAndroidMain`, `:shared:compileKotlinIosSimulatorArm64 --rerun` (6 avisos previos de
    `getOrThrow`/`runCatching` sin usar, ninguno nuevo), `:androidApp:assembleDebug` y `:shared:ktlintCheck`.
  - `spec-lint`: ok, 0 avisos.
- Sync:
  - Room sigue en la versión 33, sin cambios en entidades ni esquemas.
  - En `data/sync/` solo se añade `CompraGuiaLink.kt` y `SyncIdGenerator.isDeterministic`. `TolerantParsers`,
    `SyncOutboxDrainer`, `SyncOutboxEnqueuer` y `FirebaseDtos` no cambian.
  - El formato de subida no cambia: `toCompra()` sigue escribiendo `idPosGuia` con el id local, y una compra
    antigua editada sube además con `guiaSyncId`, que es lo que pide AC8.
- Gastado: las tres escrituras pasan por `GuiaRepository.adjustGastado` (`:91-102`), por `syncId` y con
  mínimo 0, igual que el antiguo `decrementGastado`. `UpdateCompraUseCase` resuelve la guía por `newCompra`,
  que lleva el `syncId` de la guía que el formulario resolvió para la compra original: es la misma guía.
- Trazabilidad por criterio:
  - AC1 → `GuiaQuota.kt:13` y `CompraFormViewModel.kt:77` (tests `CompraUseCasesTest` AC1 y
    `CompraFormStateTest` AC1). Se vio en el simulador (T37).
  - AC2 y AC3 → `CompraGuiaLink.kt:17-23` y `SyncIdGenerator.kt:44` (`CompraGuiaLinkTest`, `SyncIdGeneratorTest`).
  - AC4 → `CreateCompraUseCase.kt:29/41` y `UpdateCompraUseCase.kt:21/53` (`CompraUseCasesTest` AC4).
  - AC5 → `DeleteCompraUseCase.kt:33-40`, `CompraViewModel.kt:59-64/100` y `ComprasScreen.kt:68-73`
    (`CompraUseCasesTest` AC5, `CompraDeleteNoticeTest`).
  - AC6 → `CompraFormState.kt:112` y `CompraFormScreen.kt:200-218`, con dos `@Preview`. AC7 →
    `CompraFormState.kt:69` y `CompraFormViewModel.kt:110`. AC8 → `CompraFormState.kt:111`.
  - AC9–AC13 → caracterización R1 en `CompraUseCasesTest`. AC12 también se vio en el simulador (T37).
  - R1 → `di/Modules.kt` (`bind GuiaQuota`/`bind CompraStore`). R2 → métodos quitados de `CompraDao` y `GuiaDao`,
    sin llamadores.
- Diseño:
  - Sin `shortcut:`, `runBlocking`/`GlobalScope`, colores fijos, ramas por entorno (5.6) ni código generado
    editado. No se borra ni debilita ningún test.
  - Strings emparejadas en `values/` y `values-en/` (D5).
- Observación, no bloqueante: `CompraViewModel.deleteNotice` es un `StateFlow`. Si se borra una segunda compra
  sin guía mientras sigue visible el aviso de la primera, el valor no cambia y ese borrado no muestra mensaje
  propio. Es el mismo texto que ya está en pantalla. Arreglo de una línea: poner el aviso a `null` al empezar
  `deleteCompra`.
- No comprobado:
  - AC5–AC7 en el dispositivo (D7): la cuenta demo no tiene compras sin guía. Los cubren T17, T18 y T20.
  - Que `CompraFormViewModel.save` corte con `saveBlocker`: solo se ve leyendo el código, porque los VMs no se
    instancian en test.
- No se añaden tareas. Veredicto: convergido. `spec.md`, `plan.md` y `tasks.md` pasan a `implementado`.

## Excepciones

<Lo que se deja sin hacer a sabiendas, con el motivo y qué lo desbloquearía. Los problemas previos del
repositorio que bloquean un check van aquí, para no confundirlos con deuda de esta feature. También los
checks de dispositivo que el usuario no aprobó, con el comando exacto.>

## Gate define — 2026-12-08

Aprobado por el usuario con todas las recomendaciones: Q1 (bloquear guardar compra sin guía, con aviso; borrar siempre posible), D1 (derivar el enlace legacy al leer), D2 (sin migración de Room ni escritura en el parser), D3 (solo derivar en compras con syncId v3), opción B (R1 puertos, R2 quitar consultas por id local).

## Paso tasks — 2026-12-08 (pendiente de gate)

- D6 propuesta: `GuiaQuota.guiaOf` como método por defecto del puerto (regla + `guiaBySyncId`). Si la regla vive solo
  en `GuiaRepository`, los tests de AC1/AC4 con `FakeGuiaQuota` probarían el fake, no la regla.
- D7 propuesta: en el simulador, buscar en la cuenta demo una compra sin guía; si no existe, anotarlo como no
  comprobado (cubierto por T17–T18), sin editar datos en RTDB.
- A3: la caracterización de R1 (T7–T8) no se puede ejecutar contra el código de hoy (casos de uso atados a
  repositorios con `FirebaseDatabase`). Se escribe contra los puertos con datos donde id local y `syncId` casan, y
  queda en verde en T9. `GuiaDao.update` sigue en uso (`updateGuia`, `deleteGuia`); R2 quita `updateGastado`.
- Aviso: `CompraFormStateTest` ya contiene tests llamados `AC8`/`AC9`/`AC17` del spec `appstore-resubmission`; los de
  este spec deben distinguirse en el nombre para que converge no los confunda.

## Gate tasks — 2026-12-08

Aprobado por el usuario con las recomendaciones: D6 (la regla en un método por defecto de GuiaQuota sobre guiaBySyncId), D7 (buscar una compra huérfana en la cuenta demo; si no hay, no comprobado), T36 (ADR en docs/decisions/). T37 (simulador iOS) aprobada.

## T37 — simulador iOS (iPhone 17 Pro Max, iOS 27.2), 2026-12-08

- AC1, instalación limpia: guías 1–3. La compra Norma muestra «Available quota: 200 / 200 units». Al pasar de 40 a 41
  unidades y guardar sale «Compra actualizada» y solo El Certero pasa de 40 a 41.
- AC1, tras cerrar sesión y volver a entrar: Room renumera las guías a 4–5–6 y las compras siguen con `id_pos_guia`
  1–2–3, que era el escenario del bug. La compra muestra su cupo (no «0 / 0»), se guarda de vuelta a 40 y El Certero
  vuelve a 40. La cuenta demo queda como estaba.
- AC12: una compra temporal de 5 uds. en tienda sobre Harry pasa su gastado de 50 a 55. Al borrarla sale «Compra
  eliminada» y vuelve a 50.
- D7 (AC5–AC7): no comprobado en dispositivo. La cuenta demo ya no tiene compras huérfanas (se borraron con tombstone
  el 2026-12-07). Lo cubren T17, T18 y T20.
- Los snackbars («Compra actualizada», «Compra eliminada») se ven: la duda del plan queda resuelta.

## Arreglo tras converge — 2026-12-08

- «Estaría bien» 1: `CompraViewModel.deleteCompra` limpia `_deleteNotice` antes de borrar, para que un segundo borrado sin guía vuelva a mostrar el aviso (StateFlow descarta valores iguales). Sin test de host: los ViewModels no se instancian en `commonTest`; verificado leyendo el código.
