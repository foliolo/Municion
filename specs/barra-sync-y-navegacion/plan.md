# Plan — Barra de sincronización y navegación por rutas tipadas

- Spec: `specs/barra-sync-y-navegacion/spec.md`
- Estado: `implementado`

Resumen: Cada fallo se arregla con una regla pura probada en `commonTest`: `syncActionFor` (#62), `tabNavOptions` hacia
la raíz de la sesión (#67), `listPhaseOf` con sincronización (#68), `showAdsOf` sembrado de la caché (#69), la pantalla
por tipo con `hasRoute` (R1, #71) y `shouldInitSync` al entrar en sesión (#84). Sin dependencias de producción ni strings.

## Enfoque

Botón de sincronizar (#62):
- `ui/main/ScreenChrome.kt`: `enum class SyncAction { PROGRESS, BUTTON }` y `syncActionFor(state: SyncState)`:
  `Syncing` → `PROGRESS`; cualquier otro → `BUTTON` (D1).
- `ListTopBar` (`MunicionTopBar.kt:87-98`) pinta según `syncActionFor`. El botón sigue llamando a `syncFromFirebase`,
  que no mira el estado previo: tras `Error` reintenta (AC2).

Pestañas (#67):
- `ui/main/StartDestination.kt`: `val signedInRoot: Route = Licencias`, que también devuelve
  `startDestinationFor(SIGNED_IN)`: una sola fuente para la base de la pila en sesión, se entre arrancando o tras login.
- `tabNavOptions()`: `popUpTo(signedInRoot) { saveState = true }`, `launchSingleTop = true` y `restoreState = true` (D4).
- `MainScreen.kt:162-168`: `navController.navigate(tab, tabNavOptions())`; sale el import de `findStartDestination`.

Listas durante la sincronización (#68):
- `ui/components/ListPhase.kt`: `listPhaseOf(items, isSyncing: Boolean = false)`: lista vacía con `isSyncing` →
  `LOADING` (D3); `null` y con datos, como hoy (AC12). `ListPhaseContent` recibe `isSyncing` (por defecto `false`).
- State hoisting (D2): `MainScreen` crea `isSyncing = { syncState is SyncState.Syncing }` → `MunicionNavHost(isSyncing:
  () -> Boolean)` → `composable` de lista → `XContent` → `XListContent` (ambos sin valor por defecto) → `ListPhaseContent`.

Banner (#69):
- `ui/viewmodel/MainViewModel.kt`: función pura `showAdsOf(hasRemovedAds: StateFlow<Boolean>, scope: CoroutineScope):
  StateFlow<Boolean>` = `hasRemovedAds.map { !it }.stateIn(scope, SharingStarted.Eagerly, !hasRemovedAds.value)` (D5).
- `showAds = showAdsOf(removeAdsManager.hasRemovedAds, viewModelScope)`. `RevenueCatRemoveAdsManager` (single de Koin)
  siembra su flujo desde los ajustes al construirse: el primer valor ya es el de la caché. KDoc sin «phase 7».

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
- Guardia (D11): un test JVM falla si una subclase de `Route` no está en `screenRoutes`.

Sincronización inicial por sesión (#84):
- `MainViewModel.kt`, junto a `showAdsOf`: `shouldInitSync(previous: AuthGate?, current: AuthGate)`, pura (D10).
- `MainViewModel` guarda `lastGate` (sobrevive a la recreación); `onSessionGate(gate)` lo actualiza y llama a `initSync`.
- `MainScreen.kt:87-90`: `LaunchedEffect(gate) { viewModel.onSessionGate(gate) }`.

## Conocimiento reutilizable

- Memoria «Nav route matching iOS gotcha»; deuda en `specs/arranque-sin-sesion/journal.md:116-122`; engram: nada.
- kmp-recipes `navigation-type-safe-routes` §5 y `kotlin-test-turbine-fakes`. android-skills: ninguna (Navigation 2).
- API común comprobada: `hasRoute(KClass)`, `popUpTo(route)`, `popUpToRouteObject` y los `should…` de `NavOptions`.
- Tal cual: `chromeFor` y su test, `startDestinationFor`/`rootNavigationFor` (patrón de D10), `listPhaseOf`, `hasSaveCallback`.

## Evaluación de diseño

- Causa raíz: el marco de `MainScreen` decide con reglas incompletas e implícitas en los composables: `ListTopBar` solo
  contempla `Idle`/`Syncing`; las pestañas apuntan a `findStartDestination()` (inicio del grafo, no base de la pila);
  `listPhaseOf` ignora la sincronización; `showAds` siembra `true`; la pantalla se reconoce por texto; la sincronización
  inicial cuelga de un `LaunchedEffect` que la recreación de la actividad relanza (#84).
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
- D10 #84 — sincroniza solo al pasar a `SIGNED_IN` desde otra puerta o desde ninguna, como `rootNavigationFor`. Descartados:
  recordar el `userId` (cerrar sesión borra los datos locales y el mismo usuario al volver no sincronizaría) y
  `rememberSaveable` (sobrevive a la muerte del proceso: un proceso nuevo no sincronizaría ni iniciaría la compra).
- D11 R1 — guardia con `Route::class.sealedSubclasses`, que en JVM pide `kotlin-reflect` al ejecutar; si falta, se añade
  solo a `androidHostTest`. Descartada una segunda lista a mano junto a `NavRoutes`: se olvidaría igual que `screenRoutes`.

## Áreas afectadas

- Módulos y paquetes: `:shared` — `ui/main/` (`ScreenChrome`, `StartDestination`, `MainScreen`), `ui/components/`
  (`MunicionTopBar`, `MunicionFAB`, `MunicionBottomBar`, `ListPhase`), `ui/navigation/` (`NavRoutes`,
  `MunicionNavHost`), `ui/{licencias,guias,compras,tiradas}/*Screen.kt`, `ui/viewmodel/MainViewModel.kt`.
- Source sets: `commonMain`, `commonTest` y `androidHostTest` (D11). expect/actual, ports, DI (Koin) e i18n: sin cambios.
- Capas: presentation. Navegación: mismas rutas; cambian las opciones de pestaña y cómo se reconoce el destino.
- UI y diseño: sin pantallas nuevas; previews de D8; el proyecto no usa Pencil. Targets: Android e iOS simulador.

## Estrategia de test

- `commonTest/ui/main/SyncActionTest` (nuevo): AC1 y AC3 (`Syncing` → `PROGRESS`; el resto → `BUTTON`), AC2 (`Error`).
- `StartDestinationTest`: AC4 y AC5 — `tabNavOptions().popUpToRouteObject` es la raíz en sesión, sin `inclusive`; AC10 —
  `shouldPopUpToSaveState`, `shouldRestoreState` y `shouldLaunchSingleTop`. Los tests actuales, intactos.
- `ListPhaseTest`: AC6 (vacía y sincronizando → `LOADING`), AC7 y AC11 (vacía sin sincronizar → `EMPTY`), AC12 (con
  datos y sincronizando → `CONTENT`). Los tres `AC11` actuales, intactos.
- `commonTest/ui/viewmodel/ShowAdsTest` (nuevo, `runTest` + `backgroundScope`): AC8 (caché `true` → primer valor
  `false`, sin avanzar el reloj), AC13 (caché `false` → `true`) y que sigue los cambios posteriores.
- `ScreenChromeTest`: AC14 — los `AC10` con clases (`LicenciaForm::class` en vez del texto) y D7. AC9 y AC15 —
  `screenOf { it == c }` devuelve `c` para las 11 rutas, y `null` si ninguna cumple. AC16 — `currentScreen(null, Login)`
  es `Login::class`.
- `commonTest/ui/viewmodel/InitialSyncTest` (nuevo): AC17 y AC18 (`SIGNED_IN` → `SIGNED_IN` no sincroniza); AC19 (`null`,
  `SIGNED_OUT` o `NEEDS_MIGRATION` → `SIGNED_IN` sí); hacia `SIGNED_OUT` o `NEEDS_MIGRATION`, nunca.
- `androidHostTest/ui/navigation/ScreenRoutesTest` (nuevo, D11): R1 y AC15; se comprueba que muerde quitando una ruta.
- AC9 también en converge: en `ui/` no quedan `qualifiedName`, `routeName`, `destination.route` ni `contains("…Form")`.
- Sin test unitario: `destination.hasRoute(it)` (un `NavDestination` real pediría stubs de Android; no hay Robolectric) y
  el cableado de `onSessionGate` (`MainViewModel` sin costura). Los cubren la compilación de iOS, AC15 y AC17 (No comprobado).
- Dispositivo: ninguno aprobado. Con aprobación: Android, login, pestañas y «atrás» (AC4, AC5, AC10) y girar con sesión
  (AC17); iOS, títulos y FAB de listas y formularios (AC15); compra en caché al arrancar (AC8).
- Checks rápidos con `gradle-signal.sh`: `:shared:compileAndroidMain`, `:shared:compileKotlinIosSimulatorArm64`,
  `:shared:testAndroidHostTest`, `:shared:ktlintCheck`, `:androidApp:assembleDebug`.

## Riesgos

- `hasRoute` en iOS resuelve el serializador por `KClass` en Native → mismo mecanismo que ya usan `navigate(route)` y
  `composable<T>` en iOS; AC15 queda No comprobado en dispositivo.
- `navOptions {}` o `popUpTo(objeto)` fuera del común de JetBrains → `NavOptions.Builder().setPopUpTo(…)`; T1: no hizo falta.
- Una ruta nueva fuera de `screenRoutes` se queda sin marco → la lista vive junto a `Route` y la guardia de D11 falla.
- Preexistente, no empeora: un estado de pestaña guardado sobrevive al cierre de sesión y se restaura (hallazgo en journal).
- Una sincronización manual de una cuenta vacía deja el cuerpo en blanco mientras dura (Q1) → aceptado.
- Un cambio de cuenta sin pasar por otra puerta no resincronizaría (D10) → hoy no existe: el login solo se ve sin sesión.
