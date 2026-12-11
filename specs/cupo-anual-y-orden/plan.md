# Plan — Cupo anual por año natural y orden por fecha

- Spec: `specs/cupo-anual-y-orden/spec.md`
- Estado: `implementado`

Resumen: El gastado deja de ser un contador: se deriva de las compras del periodo más un ajuste por año, con funciones
puras en `AnnualQuota`; la columna `gastado` queda como espejo para clientes ≤ 4.1. Room 33→34 añade dos columnas. Las
listas se ordenan en el repositorio con un orden por fecha común (R1).

## Enfoque

Cupo (#60):
- `domain/usecase/AnnualQuota.kt`, funciones puras que reciben `today`:
  - `quotaPeriodOf(today): ClosedRange<LocalDate>` — año natural (D1). Único sitio que define el periodo.
  - `unitsCounted(compra, period): Int` — `unidades` si no está borrada, no es de campo de tiro
    (`CreateCompraUseCase.isCompraCampoTiro`) y `fechaDate()` cae en `period`; si no, 0 (D8).
  - `resolve(guia, compras, today): Guia` — normaliza la guía heredada (D4) y devuelve una copia con `ajusteAnio` = año
    del periodo, `ajusteGastado` = ajuste vigente (0 si es de otro año) y `gastado` = Σ `unitsCounted` + ajuste.
  - `resolveAll(guias, compras, today)` — agrupa las compras con `CompraGuiaLink.guiaSyncIdOf` (engram #587).
  - `refreshedRow(stored, resolved, compras, today): Guia?` — fila a escribir tras cambiar compras (espejo + ajuste
    de `resolved`), o null si no cambia nada.
- `Guia`: `ajusteGastado: Int = 0` (`ajuste_gastado`, `defaultValue = "0"`) y `ajusteAnio: Int? = null`
  (`ajuste_anio`; null = guía heredada). El KDoc de `gastado` pasa a «espejo del efectivo».
- `MIGRATION_33_34` (`internal`, en `MUNICION_MIGRATIONS`): dos `ALTER TABLE guias ADD COLUMN` (D5). Versión 34.
- `GuiaRepository` recibe `CompraDao` y resuelve en toda lectura: `guias` = `combine` de los flujos de guías y compras
  con `resolveAll(…, today())`; `guiaBySyncId` y `getGuiaById` igual. `save/update/deleteGuia` escriben lo recibido.
- Puerto `GuiaQuota`: `adjustGastado(delta)` → `refreshGastado(guia, userId)` (guía resuelta antes del cambio, D6) y
  `currentPeriod()`. `refreshGastado` aplica `refreshedRow` a la fila guardada; si hay fila, la escribe con `updatedAt`
  nuevo y la encola.
- Casos de uso: primero la compra, después `refreshGastado`. Comprobación única: `diff = unitsCounted(nueva) −
  unitsCounted(vieja)`; si `diff > 0` y `disponible() < diff`, se rechaza (AC14). Sustituye las cuatro transiciones.
- `CompraFormState`: campo `quotaPeriod` que reciben `fromGuia`/`fromCompra`; `excedeCupo` usa `unitsCounted`;
  `fromCompra` solo devuelve al disponible `unitsCounted(compra)` (AC8). El VM toma el periodo de `currentPeriod()`.
- `GuiaFormState`: `comprasGastado` (= `gastado − ajusteGastado` de la guía resuelta) y `ajusteAnio`; `toGuia` guarda
  `ajusteGastado = gastado − comprasGastado`; si sale negativo, `gastadoError` (AC7, D7). En alta, ajuste 0 del año.
- Sync: `GuiaDto` y `TolerantParsers.parseGuia` leen `ajusteGastado` (≥ 0) y `ajusteAnio`. Outbox y `writeGuia` ya
  serializan la entidad entera. `database.rules.json`: validadores nuevos (D13).

Orden (#63):
- R1: `util/DateOrder.kt` con `List<T>.newestFirst(date, id)` y `List<T>.earliestFirst(date, id)`; fecha nula al final.
- `List<Compra>.newestFirst()` y `List<Licencia>.soonestExpiryFirst()` junto a sus entidades (desempates en D9).
  `CompraRepository.compras` y `LicenciaRepository.licencias` los aplican con `map`, como `TiradaRepository`.

## Conocimiento reutilizable

- engram #587 — regla de enlace compra–guía: la suma agrupa con ella en Kotlin, no en SQL.
- kmp-recipes `testing/kotlin-test-turbine-fakes` — fakes a mano y tests con `AC#`; `ui/i18n-compose-resources` — texto de AC7.
- android-skills `testing-setup` — pide tests de BD instrumentados; sin aprobación de dispositivo se usa host (D10).
- Tal cual: `newestFirst` de tiradas (generalizada en R1), `parseDdMmYyyy`, `today()`, `isCompraCampoTiro`,
  `FakeGuiaQuota`/`FakeCompraStore`, `MigrationTestHelper` de room-testing 2.8.5, `decode` público de GitLive 2.4.0.

## Evaluación de diseño

- Causa raíz: `Guia.gastado` es un contador sin año movido por deltas (`adjustGastado`); los DAO ordenan texto `dd/MM/yyyy`.
- Señales: estado derivado guardado · lógica de cupo en 3 casos de uso, el formulario y `Guia.consumirCupo` sin uso ·
  dos escrituras no atómicas (compra y guía) · orden por fecha repetido por entidad.
- Opciones:
  - A — in situ: `resetAllGastado` al detectar año nuevo · coste S · deja la divergencia entre dispositivos, depende de
    abrir la app y borra los ajustes.
  - B — derivar el gastado (periodo + ajuste por año) en funciones puras y recalcular tras cada compra · coste M ·
    riesgo: migración Room y convivencia con 4.1.0.
  - C — A ahora, B como deuda.
- Recomendación: B, porque es la deuda registrada en `compra-guia-link` y el owner la aprobó el 2026-12-10.
- Refactors aprobados:
  - R1 Orden por fecha genérico en `util/`; `List<Tirada>.newestFirst()` delega. Mismo comportamiento (`TiradaOrderTest`).
  - R2 Borrar lo que no tiene llamadores y lee el contador u ordena texto: `Guia.porcentajeUsado`, `cupoAgotado`,
    `tieneCupoSuficiente`, `consumirCupo`, `liberarCupo`; `GuiaDao.getGuiasConCupo*`, `resetAllGastado`; `getAllGuias`,
    `getGuiaByNumero`, `getGuiasByTipoLicencia*`, `getLicenciasByTipo*` (DAO y repo); `CompraDao.getComprasByGuiaSyncId`.

## Decisiones

- D1 Periodo — elegido: año natural con `today()` (zona del sistema), solo en `quotaPeriodOf` (Q1); descartado: año
  desde la expedición, porque la ley no lo fija y el owner lo confirmará.
- D2 Efectivo — elegido: derivarlo al leer en el repositorio; descartado: guardarlo y recalcularlo al cambiar de año,
  porque necesita un disparador (AC2) y diverge entre dispositivos (AC3).
- D3 Columna `gastado` — se mantiene y se escribe con el efectivo en toda escritura de la guía (la leen 3.x y 4.1.0);
  nunca se lee como fuente, salvo en D4.
- D4 Guía heredada (`ajusteAnio` nulo) — al leerla, su ajuste es del periodo que contiene `LEGACY_GASTADO_DATE`
  (10/12/2026): `max(0, gastado − Σ unitsCounted de ese periodo)` (Q3, decisión 4 del owner). Descartado calcularlo en
  la migración: no cubre guías heredadas que llegan por sync, y fecha y enlace no se resuelven en SQL. Descartado el
  periodo de `today`: actualizar en 2027 llevaría todo el contador viejo a 2027.
- D5 Migración — solo añade columnas; `ajuste_anio` NULL marca la fila heredada, que resuelve D4.
- D6 Recalcular, no sumar — los casos de uso pasan a `refreshGastado` la guía resuelta antes del cambio, para que el
  ajuste heredado no absorba la compra nueva. Si la escritura falla, el efectivo sigue bien: solo queda viejo el espejo.
- D7 Ajuste ≥ 0 — el formulario rechaza un gastado menor que las compras del año (Q2); descartado el ajuste negativo,
  porque sacaría compras del cupo legal.
- D8 Fecha inválida — la compra no cuenta en ningún periodo; en 2026 la cubre el ajuste heredado (D4).
- D9 Orden — compras: fecha desc, empate `id` desc (como tiradas); licencias: caducidad asc, empate `id` asc; fecha
  inválida al final. El AC5 de #63 (consulta por guía) se resuelve borrándola en R2: no tiene llamadores.
- D10 Test de migración — `androidHostTest` con `BundledSQLiteDriver` (`sqlite-bundled-jvm`, nativos de host, solo en
  ese source set): crea v33 desde `33.json`, migra y compara el esquema con `34.json` (`ExportedSchema`). Descartados:
  `MigrationTestHelper` de Android (lee los esquemas de los assets de `Instrumentation`), Robolectric y el instrumentado.
- D11 Compatibilidad 4.1.0 — GitLive 2.4.0 (`FirebaseClassDecoder`) recorre el descriptor e ignora claves desconocidas:
  las guías nuevas no se descartan. Lo fija un test con `decode` (AC9).
- D12 `DeletedWithoutQuota` y su aviso se quedan (AC16), aunque el efectivo ya se recalcula al llegar la guía.
- D13 Reglas RTDB — `ajusteGastado`: número ≥ 0 o null; `ajusteAnio`: número o null. Despliegue aparte, con aprobación.
- D14 Texto nuevo `error_gastado_below_purchases` en `values/` (es, por defecto) y `values-en/`, como el resto del repo.
- A1 Supuesto: los clientes 3.x ignoran claves desconocidas (el SDK Android de RTDB avisa y sigue). No verificado.

## Áreas afectadas

- Módulos y paquetes: `:shared` — `domain/usecase/`, `data/local/room/` (entidad, DAOs, migración),
  `data/repository/`, `data/sync/` (DTO, parser), `ui/forms/compra/`, `ui/forms/guia/`, `util/`. Además
  `database.rules.json`, `gradle/libs.versions.toml` y `shared/build.gradle.kts` (dependencias solo de test).
- Source sets: código en `commonMain`; tests en `commonTest` y `androidHostTest` (primer uso). Nada en `androidMain`/`iosMain`.
- expect/actual y ports: ningún expect/actual. Cambia el puerto `GuiaQuota`; `FakeGuiaQuota` resuelve con
  `AnnualQuota` sobre un `FakeCompraStore` y un `today` fijo (10/12/2026).
- Capas: domain (`AnnualQuota`, puerto, 3 casos de uso) · data (entidad, migración, repositorios, DTO) · presentation
  (estado y VM de los formularios de compra y guía).
- DI (Koin): sin bindings nuevos; `singleOf(::GuiaRepository)` resuelve el `CompraDao` nuevo.
- Navegación: ninguna.
- UI y diseño: error bajo «Munición gastada» (AC7). El proyecto no usa Pencil.
- i18n: D14 («No puede ser menor que las compras de tienda de este año (%1$d)»).
- Base de datos: versión 34; `34.json` lo genera KSP y se commitea.
- Targets: Android e iOS simulador (cambia `commonMain`).

## Estrategia de test

- Nombres con el slug delante (`cupo-anual-y-orden AC#`), como en `compra-guia-link`.
- `commonTest/domain/usecase/AnnualQuotaTest`:
  - D1: 1 ene y 31 dic dentro del periodo; 31 dic del año anterior fuera.
  - AC1, AC2: compras de 2026 con `today` 15/01/2027 → 0 sin escribir nada.
  - AC3: misma guía con distinto espejo y mismo ajuste → mismo efectivo.
  - AC4: heredada (600) con compras de 2025 (300) y de 2026 (400) → 600 en 2026; en 2027, solo compras de 2027.
  - AC5: el ajuste de 2026 cuenta en 2026 y no en 2027. AC8, D8: `unitsCounted` 0 fuera del periodo o sin fecha válida.
  - AC9: `refreshedRow` escribe espejo = efectivo. AC15: null si nada cambia.
- `CompraUseCasesTest`: los asserts actuales se mantienen (la guía heredada da los mismos números con `today` 10/12/2026);
  solo cambia el montaje de `FakeGuiaQuota`. Nuevos: AC6, AC8 (compra de 2025 sobre el disponible se guarda), AC14.
- `CompraFormStateTest`: AC8 (`excedeCupo` y `fromCompra` con fecha de otro año); los actuales reciben el periodo 2026.
- `ui/forms/guia/GuiaFormStateTest` (nuevo): AC5 (`toGuia` guarda la diferencia), AC7 (error con la suma).
- `TolerantParsersTest`: campos nuevos leídos; un DTO sin ellos da `ajusteAnio` nulo.
- `CompraOrderTest` y `LicenciaOrderTest`: AC10–AC13. `TiradaOrderTest` sin tocar: AC17 y R1.
- `androidHostTest/.../MunicionMigrationTest` (AC4): crea v33 con guías y compras, `runMigrationsAndValidate(34,
  listOf(MIGRATION_33_34))`; filas y `gastado` intactos, `ajuste_gastado` 0, `ajuste_anio` NULL.
- `androidHostTest/.../GuiaDtoCompatTest` (AC9): `decode` de GitLive con una copia del `GuiaDto` de 4.1.0 sobre un mapa
  con las claves nuevas → decodifica y conserva `gastado`.
- Dispositivo: ninguno. Con aprobación: actualizar desde 4.1.0 con datos reales y comparar el gastado de cada guía.
- Checks rápidos con `gradle-signal.sh`: `:shared:compileAndroidMain`, `:shared:compileKotlinIosSimulatorArm64`,
  `:shared:testAndroidHostTest`, `:shared:ktlintCheck`, `:androidApp:assembleDebug`.

## Riesgos

- Guías con compras de años anteriores muestran en 2026 la cifra inflada de hoy (decisión 4 del owner) → se corrige en
  el formulario; desde el 1/1/2027 solo cuentan compras y ajustes de 2027.
- Una versión ≤ 4.1 que escribe la guía después borra los campos de ajuste → vuelve a heredada y D4 la reinterpreta.
- Gana la última escritura de la guía: un recálculo puede pisar un ajuste simultáneo de otro dispositivo → raro.
- App abierta al cambiar de año → el gastado cambia en la siguiente emisión del flujo, no a las 00:00. Aceptado.
- `sqlite-bundled-jvm` choca con el artefacto Android en el classpath de test → plan B de D10. No comprobado.
- Reglas RTDB sin desplegar → los validadores no aplican; nada se rompe (no hay regla `$other`).
