# Tareas — Cupo anual por año natural y orden por fecha

- Spec: `specs/cupo-anual-y-orden/spec.md` · Plan: `specs/cupo-anual-y-orden/plan.md` · Log: `specs/cupo-anual-y-orden/journal.md`
- Estado: `implementado` (gates de define y tasks preaprobados por el owner el 2026-12-10)

Tests primero, con `cupo-anual-y-orden AC#` en el nombre, en `commonTest` salvo T18–T19 (`androidHostTest`). Gradle
siempre con `./scripts/sdd/gradle-signal.sh`. Rutas relativas a `al/ahgitdevelopment/municion/` en `shared/src/`.

## Fase 1 — Preparación
- [x] T1 Spike D10, con `:shared:testAndroidHostTest` verde antes: `sqlite-bundled-jvm` solo en `androidHostTest`; test humo: v33 creada desde `33.json` con `BundledSQLiteDriver` (`MigrationTestHelper` no corre en host: D10 cambiado); resultado en `journal.md`

## Fase 2 — Refactor preparatorio (preserva el comportamiento)
- [x] T2 `util/DateOrder.kt` con `newestFirst(date, id)` y `earliestFirst(date, id)`, fecha nula al final; `List<Tirada>.newestFirst()` delega; `TiradaOrderTest` verde sin tocarlo; commit propio → R1, AC17
- [x] T3 Borrar lo listado en R2 (incluido `getGuiaByNumero`, DAO y repo) tras confirmar cero llamadores; `:shared:compileAndroidMain` y tests verdes; commit propio → R2

## Fase 3 — Tests (rojo)
- [x] T4 `domain/usecase/AnnualQuotaTest`: `quotaPeriodOf` incluye 1 ene y 31 dic y excluye el 31 dic anterior; con `today` 15/01/2027, las compras de 2026 dan 0 → AC1, AC2
- [x] T5 `AnnualQuotaTest`: `unitsCounted` da 0 con fecha de otro año, fecha inválida (D8), campo de tiro o compra borrada → AC1, AC8, AC15
- [x] T6 `AnnualQuotaTest`: misma guía con distinto espejo y mismo ajuste da el mismo efectivo; `resolveAll` agrupa con `CompraGuiaLink` → AC3
- [x] T7 `AnnualQuotaTest`: heredada de 600 con 300 de 2025 y 400 de 2026 da 600 en 2026; en 2027, solo compras de 2027 (D4) → AC4
- [x] T8 `AnnualQuotaTest`: un ajuste de 2026 cuenta en 2026 y no en 2027 → AC5
- [x] T9 `AnnualQuotaTest`: `refreshedRow` escribe espejo = efectivo y el ajuste resuelto; null si nada cambia → AC9, AC15
- [x] T10 `fakes/FakeGuiaQuota.kt` al puerto nuevo: resuelve con `AnnualQuota` sobre `FakeCompraStore` y `today` 10/12/2026; asserts de `CompraUseCasesTest` intactos → AC14, AC15, AC16
- [x] T11 `CompraUseCasesTest`: con ajuste fijado, una compra de tienda de 2026 sube el gastado esas unidades → AC6
- [x] T12 `CompraUseCasesTest`: crear o editar una compra de tienda de 2025 por encima del disponible la guarda sin cambiar el gastado → AC8
- [x] T13 `CompraUseCasesTest`: mover a 2026 una compra de 2025 que excede el disponible se rechaza → AC14
- [x] T14 `ui/forms/compra/CompraFormStateTest`: los actuales reciben el periodo 2026; `excedeCupo` y `fromCompra` ignoran compras de otro año → AC8
- [x] T15 `ui/forms/guia/GuiaFormStateTest` (nuevo): `toGuia` guarda `ajusteGastado = gastado − comprasGastado` del año y espejo = gastado; en alta, ajuste 0 → AC5, AC9
- [x] T16 `GuiaFormStateTest`: un gastado menor que `comprasGastado` da `gastadoError` con esa suma y bloquea el guardado (D7) → AC7
- [x] T17 `data/sync/TolerantParsersTest`: lee `ajusteGastado` (negativo a 0) y `ajusteAnio`; un DTO sin ellos da `ajusteAnio` nulo → AC3, AC4
- [x] T18 `data/sync/GuiaDtoCompatTest`: `decode` de GitLive con copia del `GuiaDto` de 4.1.0 y claves nuevas conserva `gastado`; verde ya, fija D11; si falta `decode`, `firebase-common-internal` solo en `androidHostTest` → AC9
- [x] T19 `data/local/room/MunicionMigrationTest`: v33 con guías y compras migra a 34; filas y `gastado` intactos, `ajuste_gastado` 0, `ajuste_anio` NULL → AC4
- [x] T20 `data/local/room/entities/CompraOrderTest`: fecha desc, empate `id` desc, fecha inválida al final → AC10, AC12, AC13
- [x] T21 `data/local/room/entities/LicenciaOrderTest`: caducidad asc, `NO_EXPIRY_DATE` detrás, inválida al final, empate `id` asc → AC11, AC12, AC13

## Fase 4 — Implementación (verde, luego refactor)
- [x] T22 `data/local/room/entities/Guia.kt`: `ajusteGastado` (`ajuste_gastado`, `defaultValue = "0"`) y `ajusteAnio` (`ajuste_anio`); KDoc de `gastado` como espejo → AC4, AC5
- [x] T23 `data/local/room/MunicionDatabase.kt`: versión 34, `internal MIGRATION_33_34` en `MUNICION_MIGRATIONS`; commitear el `34.json` de KSP; T19 verde → AC4
- [x] T24 `domain/usecase/AnnualQuota.kt` con las funciones del plan y `LEGACY_GASTADO_DATE`; T4–T9 verdes → AC1, AC2, AC3, AC4, AC5, AC8, AC9, AC15
- [x] T25 `GuiaRepository` recibe `CompraDao`; `guias` (con `combine`), `guiaBySyncId` y `getGuiaById` devuelven la guía resuelta con `today()` → AC1, AC2, AC3
- [x] T26 Puerto `GuiaQuota`: `refreshGastado(guia, userId)` sustituye a `adjustGastado`, más `currentPeriod()`; `GuiaRepository` escribe `refreshedRow` con `updatedAt` nuevo y lo encola → AC3, AC9
- [x] T27 `Create/Update/DeleteCompraUseCase`: primero la compra, luego `refreshGastado` con la guía resuelta antes (D6); una sola comprobación por `diff`; T10–T13 verdes → AC6, AC8, AC14, AC15, AC16
- [x] T28 `ui/forms/compra/CompraFormState`: `quotaPeriod` en `fromGuia`/`fromCompra`, `excedeCupo` con `unitsCounted`; el VM usa `currentPeriod()`; T14 verde → AC8
- [x] T29 `error_gastado_below_purchases` en `composeResources/values/strings.xml` (es) y `values-en/strings.xml` (D14) → AC7
- [x] T30 `ui/forms/guia/GuiaFormState`: `comprasGastado`, `ajusteAnio`, `gastadoError`; `toGuia` con el ajuste; T15–T16 verdes → AC5, AC7, AC9
- [x] T31 `GuiaFormViewModel.save` no guarda con `gastadoError` y `onGastado` lo limpia; `GuiaFormScreen.kt` lo muestra bajo «Munición gastada» → AC7
- [x] T32 `data/sync/dto/FirebaseDtos.kt` (`GuiaDto`) y `TolerantParsers.parseGuia` con los campos nuevos; T17 verde → AC3, AC4
- [x] T33 `database.rules.json`: validadores de `ajusteGastado` y `ajusteAnio` (D13); el despliegue queda fuera de esta lista → AC3
- [x] T34 `List<Compra>.newestFirst()` en `Compra.kt` y `List<Licencia>.soonestExpiryFirst()` en `Licencia.kt` sobre R1; T20–T21 verdes → AC10, AC11, AC12, AC13
- [x] T35 `CompraRepository.compras` y `LicenciaRepository.licencias` los aplican con `map`, como `TiradaRepository` → AC10, AC11

## Fase 5 — Validación
- [x] T36 `:shared:ktlintFormat`, luego `:shared:ktlintCheck` y `:shared:testAndroidHostTest` en verde
- [x] T37 Compilan `:shared:compileAndroidMain`, `:shared:compileKotlinIosSimulatorArm64` y `:androidApp:assembleDebug`
- [x] T38 Strings nuevas en `values/` y `values-en/`; `@Preview` solo si se extrae un composable sin estado de `GuiaFormScreen`
- [x] T39 El diff no añade código de solo-QA ni ramas por entorno (App Store 5.6): `today` entra por parámetro
- [x] T40 ADR con `./scripts/sdd/new-adr.sh`: gastado derivado de las compras del periodo más un ajuste por año; `gastado` como espejo (D2–D6)

No comprobado, sin aprobación (no son tareas): actualizar desde 4.1.0 con datos reales y comparar el gastado de cada guía · desplegar las reglas de T33.
