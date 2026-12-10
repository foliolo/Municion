# Journal — Barra de sincronización y navegación por rutas tipadas

Log de solo-añadir de esta feature. Nada aquí es normativo: lo son el spec, el plan y las tareas. Aquí
vive todo lo que si no los inflaría, para que sigan siendo baratos de releer. Los agentes lo leen por
secciones, nunca entero.

Añade las entradas al final de su sección. Nunca reescribas ni borres una anterior: táchala si resultó
ser incorrecta y di por qué.

## Descubrimiento

### 2026-12-10 — define (rama `fix/ui-sync-y-navegacion`, apilada sobre `fix/60-63-cupo-anual-y-orden`, PR #81)

Agrupa #62, #67, #68, #69 y #71 porque tocan los mismos ficheros. Los cuerpos de los issues (con sus AC) están
mapeados en el spec como «(#NN ACn)». Rutas relativas a `shared/src/commonMain/kotlin/al/ahgitdevelopment/municion/`.

Inventario:
- `ui/viewmodel/MainViewModel.kt`: `_syncState` (27), `showAds` (32-35, `stateIn(Lazily, true)`), `initSync` (39-44),
  `syncFromFirebase` (46-63; pasa a `Syncing` y luego a `Success`/`SuccessWithParseErrors`/`PartialSuccess`/`Error`;
  nunca vuelve a `Idle`; no comprueba el estado previo, así que reintentar es volver a llamarla). `SyncState` anidado
  (65-86). Constructor: `SyncDataUseCase` (clase final, 8 dependencias), `CurrentUserIdProvider`, `CrashReporter`,
  `RemoveAdsManager`. Koin: `viewModelOf(::MainViewModel)` (`di/Modules.kt:125`).
- `ui/main/MainScreen.kt`: `startDestination` recordado una vez (61); `syncState` y `showAds` (64-65);
  `currentRoute = navBackStackEntry?.destination?.route ?: startDestination.routeName` (71, fallback del primer
  fotograma, AC10 de arranque-sin-sesion); `formSaveCallback` (73); navegación por gate con `popUpTo(0) { inclusive }`
  (84-89); `initSync` por gate (91-93); `chromeFor` (95); snackbar por `syncState` (118-125); `MunicionTopBar` (131-137);
  banner (144-154); pestañas `popUpTo(findStartDestination().id) { saveState }` + `launchSingleTop` + `restoreState`
  (162-168); FAB (175-195); NavHost (201-212).
- `ui/main/ScreenChrome.kt`: `ScreenChrome`, `Route.routeName` (`qualifiedName`), `authScreenRoutes`,
  `listScreenRoutes`, `chromeFor(route: String?, hasSaveCallback, showAds)`.
- `ui/main/StartDestination.kt`: `startDestinationFor(gate)` (SIGNED_IN → `Licencias`), `rootNavigationFor(prev, cur)`.
- `ui/components/MunicionTopBar.kt`: `isListScreen`/`isFormScreen` (`contains("Form")`)/`isSettings` (59-61);
  `ListTopBar` (71-106; acciones 87-98: progreso en `Syncing`, botón solo en `Idle`, nada en el resto);
  `getSectionTitle` (139-146) y `getFormTitle` (149-158, `contains("LicenciaForm")`…); `listScreenRoutes` duplicado
  (160-166). Sin `@Preview`.
- `ui/components/MunicionFAB.kt`: `when (currentRoute)` con `X::class.qualifiedName` (39-48); guardar por
  `hasSaveCallback`. Literales «Añadir …» sin externalizar (los hará #64). Sin `@Preview`.
- `ui/components/MunicionBottomBar.kt`: `selected = currentRoute == item.route.routeName` (91); preview (106-112).
- `ui/components/ListPhase.kt`: `ListPhase { LOADING, EMPTY, CONTENT }`, `listPhaseOf(items)` (14-19),
  `ListPhaseContent` (26-38; `LOADING` pinta un `Spacer`, a propósito); dos previews.
- Listas (`XContent(navController, snackbarHostState, viewModel = koinViewModel())` → `XListContent(items, …)` →
  `ListPhaseContent`): `ui/licencias/LicenciasScreen.kt` 39/89/97, `ui/guias/GuiasScreen.kt` 39/89/98,
  `ui/compras/ComprasScreen.kt` 40/98/107, `ui/tiradas/TiradasScreen.kt` 39/89/97. Ninguna `XListContent` tiene preview.
- `ui/navigation/MunicionNavHost.kt`: firma (29-37), `composable<Licencias>` … (49-60). `NavRoutes.kt`: `sealed
  interface Route`; objetos `Login`, `Migration`, `Licencias`, `Guias`, `Compras`, `Tiradas`, `Settings`; data
  classes `LicenciaForm`, `GuiaForm`, `CompraForm`, `TiradaForm` (11 rutas).
- Anuncios: `ads/RemoveAdsManager.kt` (interfaz con `hasRemovedAds: StateFlow<Boolean>` + `NoOpRemoveAdsManager`);
  `purchases/RevenueCatRemoveAdsManager.kt:34` siembra el `MutableStateFlow` con `settings.getBoolean(cache)` en el
  constructor; `single<RemoveAdsManager>` en `di/Modules.kt:88`; `androidMain/.../AdsBootstrap.kt:22` ya lee `.value`.
- Tests: `commonTest/ui/main/ScreenChromeTest.kt` (6 tests `AC10 …`, uno sobre `routeName`),
  `commonTest/ui/main/StartDestinationTest.kt` (AC1–AC3, AC9, AC13), `commonTest/ui/components/ListPhaseTest.kt`
  (3 tests `AC11 …`). Todos de arranque-sin-sesion.
- Strings: `composeResources/values/` es español (por defecto) y `values-en/` inglés. Este cambio no añade ninguna.
- Versiones: `org.jetbrains.androidx.navigation:navigation-compose` 2.10.0-rc01; lifecycle 2.11.0; Turbine 1.2.1.

Conocimiento consultado:
- engram (`municion` y transversal): búsquedas de `hasRoute`/rutas/iOS, `popUpTo`/pestañas y banner/`showAds`; nada
  aplicable. Memoria del proyecto `project_nav_route_matching_ios` (fallo del FAB de guardar en iOS por texto).
- kmp-recipes `architecture/navigation-type-safe-routes` §5 y gotchas; `testing/kotlin-test-turbine-fakes`.
- android-skills: ninguna aplica (todo en `commonMain`, Navigation 2).
- Referencia de androidx (developer.android.com, `NavDestination`, `NavOptionsBuilder`, `NavOptions`): `hasRoute`,
  `popUpTo(route: T)`, `popUpTo(KClass)` (2.9.0), `popUpToRouteObject` y los `should…` aparecen como «Cmn».
  `popUpTo(id: Int)` aparece solo «android» en androidx, pero el código actual lo usa en común y compila para iOS: el
  fork de JetBrains lo mantiene en común.

## Hallazgos

### 2026-12-10 — Por qué crece la pila tras el login (#67)

El grafo raíz del `NavHost` no tiene ruta, así que su id es 0: `popUpTo(0) { inclusive = true }` vacía la pila entera.
Arrancando sin sesión, `graph.findStartDestination()` es `Login`; tras el login ya no está en la pila, y el `popUpTo`
de las pestañas no encuentra destino y no saca nada. Arrancando con sesión, el inicio del grafo es `Licencias`, que sí
es la base, y por eso no pasa. La base de la pila en sesión es siempre `Licencias` (`startDestinationFor(SIGNED_IN)` y
`rootNavigationFor(…, SIGNED_IN)`), de ahí `signedInRoot`.

### 2026-12-10 — `isSyncing` y el builder del `NavHost` (#68)

`NavHost(navController, startDestination, builder)` recuerda el grafo con el builder como clave (navigation-compose
2.8+; no releído en 2.10.0-rc01). Si el builder captura un `Boolean` que cambia, la lambda es otra y el grafo se
recrea en cada inicio y fin de sincronización. Pasar `() -> Boolean` (captura el `State`, estable) mantiene el builder
y deja la lectura dentro de cada destino. Un `koinViewModel<MainViewModel>()` dentro de un destino crearía otra
instancia, con el `ViewModelStoreOwner` de la entrada de la pila.

### 2026-12-10 — Estado de pestañas entre sesiones (preexistente)

Con `saveState`/`restoreState`, el `NavController` guarda la pila de cada pestaña al dejarla. Cerrar sesión hace
`popUpTo(0) { inclusive = true }` sin `saveState`, pero no borra los estados guardados antes. Tras volver a entrar, la
primera visita a esa pestaña restaura la entrada vieja (y su `ViewModelStore`). Pasa hoy arrancando con sesión; el
arreglo de #67 lo extiende al login en la misma ejecución, sin empeorarlo. Los ViewModels de lista leen Room por
`Flow`, así que muestran los datos actuales. No se toca aquí.

### 2026-12-10 — Costura de test para `hasRoute`

Un `NavDestination` real con id generado por el serializador sale de `ComposeNavigatorDestinationBuilder`
(público en común), pero en el artefacto Android `ComposeNavigator` y el `NavDeepLink` del setter de `route` pueden
tocar clases de Android (no comprobado), y el host test no tiene Robolectric ni `isReturnDefaultValues`. Se descarta
por riesgo: el plan
prueba `screenOf` con un predicado y deja `destination.hasRoute(it)` como glue. Si `implement` quiere intentarlo, que
lo registre aquí.

### 2026-12-10 — Previews que no se añaden

Las `XListContent` de las cuatro listas no tienen preview y necesitarían entidades (`Licencia`, `Guia`, `Compra`,
`Tirada`) de ejemplo. Queda fuera de este PR (D8).

## Deuda de diseño

### 2026-12-10 — `MainViewModel` sin costura de test

`SyncDataUseCase` es una clase final con 8 dependencias, así que `MainViewModel` no se puede construir en `commonTest`.
Para #69 basta la función pura `showAdsOf`. Refactor aplazado: interfaz para el caso de uso de sincronización (o un
puerto `SyncRunner`) con fake. Disparador: el próximo cambio de lógica en `syncFromFirebase` o en `SyncState`.

### 2026-12-10 — Estados de pestaña guardados que sobreviven al cierre de sesión

Ver el hallazgo del mismo día. Opciones: `clearBackStack` de cada pestaña al cerrar sesión, o recrear el
`NavController` por sesión. Disparador: cualquier dato por usuario en memoria de un ViewModel de lista.

## Cambios tras la aprobación

### <YYYY-MM-DD> — <qué cambió>

<Lo escribe el paso `change`: qué se movió, por qué y qué documentos se actualizaron.>

## Hallazgos de converge

### <YYYY-MM-DD>

<Lo escribe el paso `converge`: qué criterios se verificaron y contra qué ficheros, qué dijeron los
checks y qué huecos se añadieron a `tasks.md`.>

## Excepciones

### 2026-12-10 — Checks de dispositivo no aprobados

El owner no aprobó dispositivo para este cambio. Quedan como No comprobado hasta una aprobación explícita, que se
haría con la skill `verify-on-device`:
- Android, build debug: iniciar sesión en la misma ejecución, alternar las cuatro pestañas y pulsar «atrás» (AC4, AC5,
  AC10).
- iOS simulador: título, FAB de añadir en las cuatro listas y FAB de guardar en un formulario (AC15).
- Cualquier plataforma, con la compra «Quitar anuncios» en caché: arranque en frío sin hueco del banner (AC8).
