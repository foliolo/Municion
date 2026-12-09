# Tareas — Enlace compra–guía estable entre dispositivos

- Spec: `specs/compra-guia-link/spec.md` · Plan: `specs/compra-guia-link/plan.md` · Log: `specs/compra-guia-link/journal.md`
- Estado: `implementado`

Tests primero, en `shared/src/commonTest`; checks con `./scripts/sdd/gradle-signal.sh`. Todo en commonMain: compilar iOS.
Strings en `values/` (es) y `values-en/` (D5). Rama `feature/kmp-migration`, sin ramas nuevas.

## Fase 1 — Preparación
- [x] T1 `:shared:testAndroidHostTest` en verde antes de tocar código; anotarlo en `journal.md`
- [x] T2 Comprobar A2 con `git log -S guiaSyncId`; resultado en `journal.md`

## Fase 2 — Refactor preparatorio (preserva el comportamiento)
- [x] T3 Puertos `domain/usecase/GuiaQuota.kt` (`guiaOf`, `adjustGastado`) y `domain/usecase/CompraStore.kt` → R1
- [x] T4 `GuiaRepository`: `guiaOf` por `idPosGuia` como hoy, `adjustGastado` por `syncId` con mínimo 0; `CompraRepository` implementa `CompraStore` → R1
- [x] T5 `di/Modules.kt`: `bind GuiaQuota::class` y `bind CompraStore::class` → R1
- [x] T6 `commonTest/fakes/FakeGuiaQuota.kt` y `FakeCompraStore.kt`; el fake resuelve por id local, como hoy → R1
- [x] T7 `CompraUseCasesTest` de caracterización: crear en tienda descuenta y rechaza el exceso; campo de tiro no toca cupo → R1, AC9, AC10
- [x] T8 `CompraUseCasesTest` de caracterización: cuatro transiciones al editar; borrar devuelve unidades; guía borrada como hoy → R1, AC11, AC12, AC13
- [x] T9 Los tres casos de uso dependen solo de los puertos; T7–T8 verdes; commit propio → R1
- [x] T10 Quitar `GuiaRepository.increment/decrementGastado` y las consultas de R2, tras confirmar cero llamadores; commit propio → R1, R2

## Fase 3 — Tests (rojo)
- [x] T11 `SyncIdGeneratorTest`: `isDeterministic` cierto para `deterministicSyncId` y falso para `newSyncId` → AC2, AC3
- [x] T12 `data/sync/CompraGuiaLinkTest`: DTOs antiguos vía `TolerantParsers` (guía "6", `idPosGuia` 6) enlazan al `syncId` de la guía → AC2
- [x] T13 `CompraGuiaLinkTest`: compra v4 sin enlace con `idPosGuia` 6 da `null`; `idPosGuia` 0 da `null` → AC3
- [x] T14 `CompraGuiaLinkTest`: un `guiaSyncId` no vacío gana sobre `idPosGuia` → AC1
- [x] T15 `CompraUseCasesTest`: guía con id local distinto de `idPosGuia` y mismo `syncId`; editar y borrar ajustan su cupo → AC1
- [x] T16 `CompraUseCasesTest`: otra guía con id local igual a `idPosGuia`; solo cambia el cupo de la enlazada → AC4
- [x] T17 `CompraUseCasesTest`: borrar compra de tienda sin guía la borra, ningún cupo cambia, devuelve `DeletedWithoutQuota` → AC5
- [x] T18 Test del aviso en `commonTest/ui/viewmodel/`: `DeletedWithoutQuota` da `purchase_deleted_quota_unchanged`; `Deleted`, ninguno → AC5
- [x] T19 `CompraFormStateTest`: `fromCompra` rellena los campos con y sin guía; sin guía marca `guiaMissing` → AC1, AC6
- [x] T20 `CompraFormStateTest`: con `guiaMissing`, la comprobación de guardado bloquea con `purchase_guia_missing` → AC7
- [x] T21 `CompraFormStateTest`: compra antigua sin `guiaSyncId` editada; `toCompra` lleva el `syncId` de la guía → AC8

## Fase 4 — Implementación (verde, luego refactor)
- [x] T22 `SyncIdGenerator.isDeterministic`: nibble de versión 3; T11 verde → AC2, AC3
- [x] T23 `data/sync/CompraGuiaLink.kt` con `guiaSyncIdOf` y los tres pasos del plan; T12–T14 verdes → AC1, AC2, AC3
- [x] T24 `GuiaQuota.guiaOf` por defecto: regla + `guiaBySyncId`; repo y fake implementan solo `guiaBySyncId` (D6); T15–T16 verdes → AC1, AC4
- [x] T25 `DeleteCompraUseCase` devuelve `Result<DeleteCompraOutcome>`; tienda sin guía borra sin tocar cupo; T17 verde → AC5
- [x] T26 `purchase_deleted_quota_unchanged` y `purchase_guia_missing` en `values/strings.xml` y `values-en/strings.xml` → AC5, AC6, AC7
- [x] T27 Función pura de resultado a `StringResource`; `CompraViewModel.deleteCompra` emite el aviso; `ComprasScreen` lo muestra; T18 verde → AC5
- [x] T28 `CompraFormState`: `fromCompra(compra, guia: Guia?)`, `guiaMissing`, comprobación de guardado, `syncId` de la guía; T19–T21 verdes → AC6, AC7, AC8
- [x] T29 `CompraFormViewModel.initialize`: en edición carga la compra y luego `guiaOf`; con `guiaMissing` no guarda y avisa → AC1, AC6, AC7
- [x] T30 `CompraFormScreen.kt`: con `guiaMissing` muestra `purchase_guia_missing` en lugar del cupo `0 / 0` → AC6
- [x] T31 `NavRoutes.kt`: `CompraForm(compraId: Int? = null, guiaId: Int? = null)`; `ComprasScreen.kt:82` pasa solo `compraId` → AC1

## Fase 5 — Validación
- [x] T32 `:shared:ktlintFormat`, luego `:shared:ktlintCheck` y `:shared:testAndroidHostTest` en verde
- [x] T33 Compilan `:shared:compileAndroidMain`, `:shared:compileKotlinIosSimulatorArm64` y `:androidApp:assembleDebug`
- [x] T34 Strings nuevas en `values/` y `values-en/`; `@Preview` solo si se extrae un composable sin estado
- [x] T35 El diff no añade código de solo-QA ni ramas por entorno (App Store 5.6)
- [x] T36 ADR en `docs/decisions/`: enlace compra–guía por `syncId`, derivado al leer en compras antiguas (D1–D3)
- [x] T37 Simulador iOS (necesita aprobación), cuenta demo: instalación limpia; salir, entrar, editar y borrar una compra; borrar una sin guía (D7) → AC1, AC5, AC12
