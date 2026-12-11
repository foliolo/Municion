# Tareas — Barra de sincronización y navegación por rutas tipadas

- Spec: `specs/barra-sync-y-navegacion/spec.md` · Plan: `specs/barra-sync-y-navegacion/plan.md` · Log: `specs/barra-sync-y-navegacion/journal.md`
- Estado: `implementado` (gates de tasks y del change del 2026-12-10 preaprobados por el owner; transmitido por el orquestador)

Tests en `commonTest`, código en `commonMain`; rutas relativas a `al/ahgitdevelopment/municion/`. Tests nuevos con
`barra-sync-y-navegacion AC#` en el nombre (D7). Gradle siempre con `./scripts/sdd/gradle-signal.sh`.

## Fase 1 — Preparación
- [x] T1 Spike de API: fichero temporal con `navOptions { popUpTo(r) { saveState = true }; launchSingleTop = true; restoreState = true }` (`r` tipado `Route`) y `hasRoute` con una `KClass` de varianza `out`; test temporal que lo construye y lee `popUpToRouteObject` y los `should…`; verdes `:shared:compileAndroidMain`, `:shared:compileKotlinIosSimulatorArm64` y `:shared:testAndroidHostTest`; se borran; resultado o fallback `NavOptions.Builder().setPopUpTo(…)` en `journal.md`; si falla `hasRoute`, `change`

## Fase 2 — Refactor preparatorio R1 (commit propio; `ScreenChromeTest` está verde hoy)
- [x] T2 `ui/main/ScreenChromeTest`: los `AC10` pasan a clases (`LicenciaForm::class` por el texto); mismos nombres y aserciones → R1, AC14
- [x] T3 `ScreenChromeTest`: el test de `routeName` pasa a `AC10 before the first back-stack entry the screen is the start destination` (D7, Excepciones del journal); nuevo `AC16`: `currentScreen(null, s)` es `s::class` para cada `startDestinationFor` no nulo → R1, AC14, AC16
- [x] T4 `ScreenChromeTest`: `screenOf { it == c }` da `c` para las 11 clases, enumeradas en el test, y `null` si ninguna cumple; `chromeFor` da barra y guardar a las cuatro clases de formulario → R1, AC9, AC15
- [x] T5 `ui/navigation/NavRoutes.kt`: `RouteClass` y `screenRoutes`; `ui/main/ScreenChrome.kt`: `screenOf`, `currentScreen`, `authScreens`/`listScreens`/`formScreens`, `chromeFor(screen: RouteClass?, …)`; fuera `Route.routeName` → R1, AC9, AC16
- [x] T6 Llamadores de T5, misma compilación: `ui/main/MainScreen.kt:68-71` (`remember(entry)`), `ui/components/MunicionTopBar.kt` (conjuntos y títulos por clase, fuera 160-166), `MunicionFAB.kt:39-48`, `MunicionBottomBar.kt:91,110` → R1, AC9, AC15
- [x] T7 Cierre de R1: en `ui/` no quedan `qualifiedName`, `routeName`, `destination.route` ni `contains("…Form")`; verdes `:shared:compileAndroidMain`, `:shared:compileKotlinIosSimulatorArm64` y `:shared:testAndroidHostTest`; commit `refactor(ui)` → R1, AC9

## Fase 3 — Tests (rojo: `:shared:testAndroidHostTest` falla)
- [x] T8 `ui/main/SyncActionTest` (nuevo): `Syncing` → `PROGRESS`; `Idle`, `Success`, `SuccessWithParseErrors`, `PartialSuccess` y `Error` → `BUTTON`; un test `AC2` propio para `Error` → AC1, AC2, AC3
- [x] T9 `ui/main/StartDestinationTest`: `tabNavOptions().popUpToRouteObject` es `startDestinationFor(SIGNED_IN)` y `rootNavigationFor(SIGNED_OUT o NEEDS_MIGRATION, SIGNED_IN)`, sin `inclusive`; los actuales intactos → AC4, AC5
- [x] T10 `StartDestinationTest`: `tabNavOptions()` tiene `shouldPopUpToSaveState`, `shouldRestoreState` y `shouldLaunchSingleTop` → AC10
- [x] T11 `ui/components/ListPhaseTest`: vacía sincronizando → `LOADING`; vacía sin sincronizar → `EMPTY`; con datos sincronizando → `CONTENT`; los `AC11` actuales intactos → AC6, AC7, AC11, AC12
- [x] T12 `ui/viewmodel/ShowAdsTest` (nuevo, `runTest`, `backgroundScope`, Turbine): caché `true` da `false` primero sin avanzar el reloj; caché `false` da `true`; sigue los cambios → AC8, AC13
- [x] T25 `ui/viewmodel/InitialSyncTest` (nuevo): `shouldInitSync` da `true` de `null`, `SIGNED_OUT` y `NEEDS_MIGRATION` a `SIGNED_IN`; `false` de `SIGNED_IN` a `SIGNED_IN` y hacia cualquier otra puerta → AC17, AC18, AC19
- [x] T26 `androidHostTest`, `ui/navigation/ScreenRoutesTest` (nuevo, D11): cada `Route::class.sealedSubclasses` está en `screenRoutes`; nace verde: quita una entrada, comprueba el rojo y restáurala; si sale `KotlinReflectionNotSupportedError`, `kotlin-reflect` (`version.ref = "kotlin"`) solo en `androidHostTest` y nota en el journal; el KDoc de `screenRoutes` cita el test → R1, AC15

## Fase 4 — Implementación (verde: `:shared:testAndroidHostTest` y `:shared:compileAndroidMain` tras cada tarea)
- [x] T13 `ui/main/ScreenChrome.kt`: `SyncAction` y `syncActionFor` (D1); T8 verde → AC1, AC2, AC3
- [x] T14 `ui/components/MunicionTopBar.kt:87-98`: `ListTopBar` pinta según `syncActionFor`; el botón sigue llamando a `onSyncClick` → AC1, AC2
- [x] T15 `ui/main/StartDestination.kt`: `signedInRoot`, que devuelve `startDestinationFor(SIGNED_IN)`, y `tabNavOptions()` (D4) con la API de T1; T9–T10 verdes → AC4, AC5, AC10
- [x] T16 `ui/main/MainScreen.kt:162-168`: `navController.navigate(tab, tabNavOptions())`; fuera el import de `findStartDestination` → AC4, AC5, AC10
- [x] T17 `ui/components/ListPhase.kt`: `listPhaseOf(items, isSyncing = false)` y `ListPhaseContent(…, isSyncing = false)`; T11 verde → AC6, AC7, AC11, AC12
- [x] T18 `isSyncing` por parámetros (D2): `MainScreen` → `MunicionNavHost(isSyncing: () -> Boolean)` → cuatro `composable` de lista → `XContent` y `XListContent` sin valor por defecto en `ui/{licencias,guias,compras,tiradas}/*Screen.kt` → AC6, AC7, AC11, AC12
- [x] T19 `ui/viewmodel/MainViewModel.kt`: `showAdsOf` (D5) y `showAds = showAdsOf(removeAdsManager.hasRemovedAds, viewModelScope)`; KDoc sin «phase 7»; T12 verde → AC8, AC13
- [x] T27 `ui/viewmodel/MainViewModel.kt`: `shouldInitSync` (D10) junto a `showAdsOf`; `lastGate` y `onSessionGate(gate)`, que lo actualiza y llama a `initSync` solo si `shouldInitSync` lo pide; T25 verde → AC17, AC18, AC19
- [x] T28 `ui/main/MainScreen.kt:87-90`: `LaunchedEffect(gate) { viewModel.onSessionGate(gate) }`, con el comentario al día → AC17, AC19

## Fase 5 — Validación
- [x] T20 `@Preview` de D8 en `MunicionTheme`, al final de su fichero: `MunicionTopBar` (lista tras un error, formulario), `MunicionFAB` (añadir), `ListPhaseContent` (vacía sincronizando)
- [x] T21 Sin strings nuevas (D9): `composeResources/values/` y `values-en/` sin cambios; literales del FAB y del snackbar intactos (#64)
- [x] T22 `:shared:ktlintFormat`, luego `:shared:ktlintCheck` y `:shared:testAndroidHostTest` en verde
- [x] T23 Compilan `:shared:compileAndroidMain`, `:shared:compileKotlinIosSimulatorArm64` y `:androidApp:assembleDebug`
- [x] T24 `./scripts/sdd/spec-lint.sh barra-sync-y-navegacion` sin errores ni avisos
- [x] T29 Tras T25–T28, repite T22, T23 y T24

No comprobado, sin aprobación de dispositivo (no son tareas): Android, login y pestañas con «atrás» (AC4, AC5, AC10) ·
iOS, títulos y FAB (AC15) · arranque con la compra en caché (AC8) · Android, girar con sesión (AC17). Detalle en el journal.
