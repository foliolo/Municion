# Plan — Barra de sincronización y navegación por rutas tipadas

- Spec: `specs/barra-sync-y-navegacion/spec.md`
- Estado: `implementado`

Resumen: Cada fallo se arregla con una regla pura junto a `chromeFor`, probada en `commonTest`: `syncActionFor` (#62),
`tabNavOptions` hacia la raíz de la sesión (#67), `listPhaseOf` con sincronización (#68), `showAdsOf` sembrado de la
caché (#69) y la pantalla reconocida por tipo con `hasRoute` (R1, #71). Sin dependencias ni strings nuevas.

## Enfoque

Botón de sincronizar (#62):
- `ui/main/ScreenChrome.kt`: `enum class SyncAction { PROGRESS, BUTTON }` y `syncActionFor(state: SyncState)`:
  `Syncing` → `PROGRESS`; cualquier otro → `BUTTON` (D1).
- `ListTopBar` (`MunicionTopBar.kt:87-98`) pinta según `syncActionFor`. El botón sigue llamando a `syncFromFirebase`,
  que no mira el estado previo: tras `Error` reintenta (AC2).

Pestañas (#67):
- `ui/main/StartDestination.kt`: `val signedInRoot: Route = Licencias`, que también devuelve
  `startDestinationFor(SIGNED_IN)`: una sola fuente para la base de la pila en sesión, se entre arrancando o tras login.
- `fun tabNavOptions(): NavOptions = navOptions { popUpTo(signedInRoot) { saveState = true }; launchSingleTop = true;
  restoreState = true }` (D4).
- `MainScreen.kt:162-168`: `navController.navigate(tab, tabNavOptions())`; sale el import de `findStartDestination`.

Listas durante la sincronización (#68):
- `ui/components/ListPhase.kt`: `listPhaseOf(items, isSyncing: Boolean = false)`: lista vacía con `isSyncing` →
  `LOADING` (D3); `null` y con datos, como hoy (AC12). `ListPhaseContent` recibe `isSyncing` (por defecto `false`).
- State hoisting (D2): `MainScreen` crea `isSyncing = { syncState is SyncState.Syncing }` → `MunicionNavHost(isSyncing:
  () -> Boolean)` → cada `composable` de lista llama a `XContent(…, isSyncing = isSyncing())` → `XListContent` →
  `ListPhaseContent`. En `XContent` y `XListContent` es obligatorio: el compilador no deja ninguna de las cuatro sin él.

Banner (#69):
- `ui/viewmodel/MainViewModel.kt`: función pura `showAdsOf(hasRemovedAds: StateFlow<Boolean>, scope: CoroutineScope):
  StateFlow<Boolean>` = `hasRemovedAds.map { !it }.stateIn(scope, SharingStarted.Eagerly, !hasRemovedAds.value)` (D5).
- `showAds = showAdsOf(removeAdsManager.hasRemovedAds, viewModelScope)`. `RevenueCatRemoveAdsManager` (single de Koin)
  siembra su flujo desde los ajustes al construirse (línea 34): el primer valor ya es el de la caché. Se corrige el
  KDoc obsoleto de la clase («phase 7»).

Pantalla por tipo (#71, R1):
- `ui/navigation/NavRoutes.kt`, junto a `Route`: alias `RouteClass` (la `KClass` de una `Route`, con varianza `out`) y
  `screenRoutes`, la lista de las 11 clases de ruta (D6).
- `ui/main/ScreenChrome.kt`:
  - `screenOf(matches: (RouteClass) -> Boolean): RouteClass?` — la primera de `screenRoutes` que cumple `matches`.
  - `currentScreen(destination: NavDestination?, startDestination: Route): RouteClass?` — sin destino (antes de la
    primera entrada) → `startDestination::class` (AC16); si no, `screenOf { destination.hasRoute(it) }`.
  - `authScreens`, `listScreens`, `formScreens`: conjuntos de clases. `chromeFor(screen: RouteClass?, …)` conserva su
    `when`. Se borra `Route.routeName`.
- `MainScreen.kt:68-71`: `val screen = remember(entry) { currentScreen(entry?.destination, startDestination) }`; lo
  reciben `chromeFor`, `MunicionTopBar`, `MunicionBottomBar` y `MunicionFAB` (parámetro `currentScreen: RouteClass?`).
- `MunicionTopBar.kt`: `isList = screen in listScreens` (borra el duplicado de las líneas 160-166),
  `isForm = screen in formScreens`, `isSettings = screen == Settings::class`; títulos por `when` sobre la clase.
- `MunicionFAB.kt:39-48`: `when (screen)` sobre la clase; el de guardar sigue con `hasSaveCallback`.
- `MunicionBottomBar.kt:91`: `selected = screen == item.route::class`; su preview pasa `Guias::class`.

## Conocimiento reutilizable

- Memoria del proyecto «Nav route matching iOS gotcha» (el texto de ruta ya escondió el FAB de guardar en iOS) y deuda
  de `specs/arranque-sin-sesion/journal.md:116-122`. engram: sin observaciones aplicables.
- kmp-recipes `architecture/navigation-type-safe-routes` §5 (`popUpTo` con la instancia de la ruta) y
  `testing/kotlin-test-turbine-fakes` (`runTest`, `backgroundScope`, Turbine para `showAdsOf`).
- android-skills: ninguna aplica; no se toca `androidMain` ni API de Android, y el proyecto usa Navigation 2.
- API comprobada en la referencia de androidx (marcada «Cmn»): `NavDestination.hasRoute(KClass)` (2.8.0),
  `NavOptionsBuilder.popUpTo(route: T)` (2.8.0), `NavOptions.popUpToRouteObject`, `shouldRestoreState`,
  `shouldPopUpToSaveState`, `shouldLaunchSingleTop`. JetBrains `navigation-compose` 2.10.0-rc01 las publica en común.
- Tal cual: `chromeFor` y su test, `startDestinationFor`/`rootNavigationFor`, `listPhaseOf`, `hasSaveCallback`.

## Evaluación de diseño

- Causa raíz: el marco de `MainScreen` decide con reglas incompletas e implícitas en los composables: `ListTopBar` solo
  contempla `Idle`/`Syncing`; las pestañas apuntan a `findStartDestination()` (inicio del grafo, no base de la pila);
  `listPhaseOf` ignora la sincronización; `showAds` siembra `true`; la pantalla se reconoce por texto.
- Señales: caso especial (`else -> Unit`) · duplicación (`listScreenRoutes` en dos ficheros, `contains("Form")`) ·
  pelea con el diseño (texto frente a rutas tipadas; ya falló en iOS) · `MainViewModel` sin costura de test.
- Opciones:
  - A — in situ: parchear cada composable · coste S · deja las reglas sin test y el texto.
  - B — una función pura por regla junto a `chromeFor`, y R1 · coste S/M · riesgo: firmas de 4 composables y del NavHost.
  - C — A ahora, B como deuda.
- Recomendación: B, porque cada AC queda probado en `commonTest` sin dispositivo, y R1 es lo que pide #71.
- Refactors aprobados:
  - R1 Pantalla por tipo: el marco, la barra, el FAB y la barra inferior reciben `RouteClass`; un conjunto por clase de
    pantalla; fuera `Route.routeName`. Mismo comportamiento (`ScreenChromeTest`, AC14–AC16).
- Deuda (C): costura de test de `MainViewModel` (interfaz para `SyncDataUseCase`); para #69 basta `showAdsOf`.

## Decisiones

- D1 #62 — el botón sale en todo estado salvo `Syncing`; descartado volver a `Idle` al terminar: el aviso del snackbar
  depende del resultado, y haría falta un temporizador.
- D2 #68 — `isSyncing` baja por parámetros desde `MainScreen`. El NavHost recibe `() -> Boolean` y lo lee cada destino,
  para que su builder no capture un valor que cambia (recrearía el grafo en cada sincronización). Descartado
  `koinViewModel<MainViewModel>()` en el destino: sería otra instancia, ligada a la entrada de la pila.
- D3 #68 — cualquier `Syncing` con la lista vacía da `LOADING` (Q1); descartado un indicador de «primera
  sincronización»: más estado sin diferencia visible. `LOADING` se pinta como hoy (Q2).
- D4 #67 — `popUpTo(signedInRoot)` con `saveState`, `restoreState` y `launchSingleTop`. Descartados: `popUpTo(graph.id)`
  («atrás» saldría desde cualquier pestaña, contra AC5); recrear el NavHost con `key(gate)` (vuelve el fotograma en
  blanco que quitó arranque-sin-sesion y se pierde estado); `graph.setStartDestination` (muta el grafo en caliente).
- D5 #69 — `showAdsOf` puro, probado con `MutableStateFlow`; descartado hacer testeable `MainViewModel` (deuda, C).
- D6 #71 — clasificar por `RouteClass`; descartado un `ScreenKind` sellado nuevo: duplicaría `Route`. `screenRoutes`
  vive junto a `Route` para no olvidar una ruta nueva; `currentScreen` se memoriza por entrada de la pila.
- D7 Tests — los nuevos se llaman `barra-sync-y-navegacion AC#`; los `AC10`/`AC11` de arranque-sin-sesion conservan
  nombre y aserciones, con clases en vez de texto. `AC10 a parameterless route is named like…` pasa a ser `AC10 before
  the first back-stack entry the screen is the start destination`: `routeName` desaparece; protege el primer fotograma.
- D8 Previews en `MunicionTheme`: `MunicionTopBar` (lista tras un error, formulario), `MunicionFAB` (añadir) y
  `ListPhaseContent` (vacía sincronizando). Las `XListContent` no: piden entidades de ejemplo (journal).
- D9 Literales — «Añadir …» del FAB y los textos del snackbar se quedan como están (#64).

## Áreas afectadas

- Módulos y paquetes: `:shared` — `ui/main/` (`ScreenChrome`, `StartDestination`, `MainScreen`), `ui/components/`
  (`MunicionTopBar`, `MunicionFAB`, `MunicionBottomBar`, `ListPhase`), `ui/navigation/` (`NavRoutes`,
  `MunicionNavHost`), `ui/{licencias,guias,compras,tiradas}/*Screen.kt`, `ui/viewmodel/MainViewModel.kt`.
- Source sets: `commonMain` y `commonTest`; nada de plataforma. expect/actual, ports, DI (Koin) e i18n: sin cambios.
- Capas: presentation. Navegación: mismas rutas; cambian las opciones de pestaña y cómo se reconoce el destino.
- UI y diseño: sin pantallas nuevas; previews de D8; el proyecto no usa Pencil. Targets: Android e iOS simulador.

## Estrategia de test

- `commonTest/ui/main/SyncActionTest` (nuevo): AC1 y AC3 (cada `SyncState` salvo `Syncing` → `BUTTON`; `Syncing` →
  `PROGRESS`), AC2 (`Error` → `BUTTON`).
- `StartDestinationTest`: AC4 y AC5 — `tabNavOptions().popUpToRouteObject` es `startDestinationFor(SIGNED_IN)` y
  `rootNavigationFor(SIGNED_OUT o NEEDS_MIGRATION, SIGNED_IN)`, sin `inclusive`. AC10 — `shouldPopUpToSaveState`,
  `shouldRestoreState` y `shouldLaunchSingleTop`. Los tests actuales, intactos.
- `ListPhaseTest`: AC6 (vacía y sincronizando → `LOADING`), AC7 y AC11 (vacía sin sincronizar → `EMPTY`), AC12 (con
  datos y sincronizando → `CONTENT`). Los tres `AC11` actuales, intactos.
- `commonTest/ui/viewmodel/ShowAdsTest` (nuevo, `runTest` + `backgroundScope`): AC8 (caché `true` → primer valor
  `false`, sin avanzar el reloj), AC13 (caché `false` → `true`) y que sigue los cambios posteriores.
- `ScreenChromeTest`: AC14 — los `AC10` con clases (`LicenciaForm::class` en vez del texto) y D7. AC9 y AC15 —
  `screenOf { it == c }` devuelve `c` para las 11 rutas, y `null` si ninguna cumple. AC16 — `currentScreen(null, Login)`
  es `Login::class`.
- AC9 también en converge: en `ui/` no quedan `qualifiedName`, `routeName`, `destination.route` ni `contains("…Form")`.
- Sin test unitario: la línea `destination.hasRoute(it)`; un `NavDestination` real en el host Android pediría stubs de
  Android (no hay Robolectric). La cubren la compilación de iOS y AC15 (No comprobado).
- Dispositivo: ninguno aprobado. Con aprobación: Android, login en la misma ejecución, alternar pestañas y «atrás»
  (AC4, AC5, AC10); iOS, títulos y FAB de listas y formularios (AC15); compra en caché al arrancar (AC8).
- Checks rápidos con `gradle-signal.sh`: `:shared:compileAndroidMain`, `:shared:compileKotlinIosSimulatorArm64`,
  `:shared:testAndroidHostTest`, `:shared:ktlintCheck`, `:androidApp:assembleDebug`.

## Riesgos

- `hasRoute` en iOS resuelve el serializador por `KClass` en Native → mismo mecanismo que ya usan `navigate(route)` y
  `composable<T>` en iOS; AC15 queda No comprobado en dispositivo.
- `navOptions {}` o `popUpTo(objeto)` fuera del común de JetBrains 2.10.0-rc01 → `NavOptions.Builder().setPopUpTo(…)`,
  también común; lo destapa `compileKotlinIosSimulatorArm64`.
- Una ruta nueva fuera de `screenRoutes` se queda sin marco → la lista vive junto a `Route` y el test enumera las 11.
- Preexistente, no empeora: un estado de pestaña guardado sobrevive al cierre de sesión y se restaura en la siguiente
  (hallazgo en journal).
- Una sincronización manual de una cuenta vacía deja el cuerpo en blanco mientras dura (Q1) → aceptado.
