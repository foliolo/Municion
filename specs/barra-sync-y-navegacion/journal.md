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

### 2026-12-10 — tasks

Decisiones de define aceptadas en el gate de tasks: Q1/D3, Q2, D1, D4, D7 y D9. El owner preaprobó los gates de define
y tasks; la aprobación llegó transmitida por el orquestador, no directamente en esta sesión.
- Dependencias de test ya presentes en `commonTest` (`shared/build.gradle.kts:132-135`: kotlin.test,
  coroutines-test, Turbine): ninguna tarea las crea.
- T1 (spike) amplía el riesgo del plan: comprueba además `hasRoute` con una `KClass` proyectada `out` (inferencia de
  tipo capturado) y que `navOptions {}` se construye en el host Android sin stubs (no hay `isReturnDefaultValues`).
  El plan no da fallback para `hasRoute`: si falla, `change`.
- AC14 no tiene un test que lo cite por nombre: su evidencia son los `AC10` de arranque-sin-sesion adaptados (D7).
  AC16 recibe un test propio (`currentScreen(null, s)` para cada destino inicial), además del renombrado de D7.
- T4 extiende el caso de formularios a las cuatro clases: el `contains("Form")` de hoy las cubría sin decirlo (AC15).
- Sin tarea de ADR: D6 es una convención de presentación, protegida por `screenRoutes` y su test.
- Strings: el proyecto usa `values/` (español) y `values-en/`; este cambio no toca ninguna (D9).
- La fase 3 deja `commonTest` sin compilar hasta la fase 4 (rojo por compilación), como en cupo-anual-y-orden.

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

### 2026-12-10 — Spike de API (T1): sin fallback

Fichero temporal en `commonMain` con `navOptions { popUpTo(r) { saveState = true }; launchSingleTop = true;
restoreState = true }` (`r: Route = Licencias`) y `destination.hasRoute(k)` con `k: KClass<out Route>`, y un test
temporal en `commonTest`. Verdes `:shared:compileAndroidMain`, `:shared:compileKotlinIosSimulatorArm64` y
`:shared:testAndroidHostTest`: `popUpToRouteObject == Licencias`, `shouldPopUpToSaveState()`, `shouldRestoreState()`,
`shouldLaunchSingleTop()` verdaderos e `isPopUpToInclusive()` falso. `navOptions {}` se construye en el host Android
sin stubs, y `hasRoute` acepta la `KClass` proyectada `out` (tipo capturado) en Android e iOS. No hace falta
`NavOptions.Builder().setPopUpTo(…)` ni `change`. Ficheros borrados.

### 2026-12-10 — implement: orden, rojos y detalles

- Orden: R1 (T2–T7) en su propio commit; después cada arreglo es un grupo test → rojo → código → verde → commit
  (#62: T8, T13–T14 · #67: T9–T10, T15–T16 · #68: T11, T17–T18 · #69: T12, T19), en vez de toda la fase 3 seguida.
- Rojos por la razón correcta, no por compilación: `syncActionFor` empezó como `TODO()`; `tabNavOptions()` como
  `navOptions {}`; `listPhaseOf` con `isSyncing` ignorado; `showAdsOf` con la siembra de hoy (`Lazily`, `true`), que
  reproduce #69. Los tests de «sin cambios» (AC5 sin `inclusive`, AC7, AC12, AC13) ya pasaban con el stub: son guardas.
- `chromeFor`: un destino que no casa con ninguna de `screenRoutes` es `null` → sin marco. Antes, un texto de ruta
  desconocido caía en el `else` (barra superior). No es observable: las 11 rutas están en la lista.
- `MunicionNavHost`: el KDoc decía que formularios y ajustes eran provisionales («phases 6 / 8»); obsoleto, se
  sustituye por la razón de `isSyncing: () -> Boolean`. `MunicionFAB`: el comentario del guardar ya no habla del texto.
- Previews de D8 con datos de ejemplo literales («Error de red», «No hay licencias registradas»), como las previas.
- `:shared:compileKotlinIosSimulatorArm64` verde al final (UP-TO-DATE frente a las fuentes finales).

### 2026-12-10 — implement del change: #84 y guardia de `screenRoutes`

- #84 (T25, T27, T28): rojo con un stub que copiaba la regla de hoy (`current == SIGNED_IN`): fallaba solo AC17
  (`SIGNED_IN` → `SIGNED_IN`). `initSync` pasa a `private`: su único llamador era `MainScreen`, ahora vía
  `onSessionGate`. `lastGate` empieza en `null` con cada instancia del ViewModel, así que un proceso nuevo sincroniza.
- D11 (T26): `Route::class.sealedSubclasses` funciona en `androidHostTest` sin tocar el build: `kotlin-reflect` ya
  está en ese classpath de test por transitividad. No se identificó qué dependencia lo trae: buscar en la caché de
  Gradle no lo aclaró, y el task `dependencies` no está en los Guardarraíles. Si un día falta, el test fallará con
  `KotlinReflectionNotSupportedError` y se añade como dice D11. Comprobado que muerde: sin `TiradaForm` en
  `screenRoutes` falla con `expected:<[]> but was:<[TiradaForm]>`; restaurado.

## Deuda de diseño

### 2026-12-10 — `MainViewModel` sin costura de test

`SyncDataUseCase` es una clase final con 8 dependencias, así que `MainViewModel` no se puede construir en `commonTest`.
Para #69 basta la función pura `showAdsOf`. Refactor aplazado: interfaz para el caso de uso de sincronización (o un
puerto `SyncRunner`) con fake. Disparador: el próximo cambio de lógica en `syncFromFirebase` o en `SyncState`.

### 2026-12-10 — Estados de pestaña guardados que sobreviven al cierre de sesión

Ver el hallazgo del mismo día. Opciones: `clearBackStack` de cada pestaña al cerrar sesión, o recrear el
`NavController` por sesión. Disparador: cualquier dato por usuario en memoria de un ViewModel de lista.

## Cambios tras la aprobación

### 2026-12-10 — #84 (sincronización inicial una vez por sesión) y guardia de `screenRoutes`

Cambio de alcance. Gate preaprobado por el plan del sprint del owner (transmitido por el orquestador); no bloquea.

- #84, hallado por converge de arranque-sin-sesion: `MainScreen.kt:87-90` llama a `initSync` desde `LaunchedEffect(gate)`.
  El manifiesto no declara `android:configChanges`: girar o cambiar de tema recrea la actividad, el efecto se relanza y
  repite la sincronización completa y `RemoveAdsManager.initialize`. `MainViewModel` sí sobrevive a la recreación.
- Desvío del enfoque propuesto (la VM recuerda el `userId` ya iniciado): `AccountSettingsViewModel.signOut` llama a
  `clearLocalDataUseCase` antes de cerrar sesión. Si la VM recordara el usuario, el mismo usuario al volver a entrar no
  sincronizaría y vería las listas vacías. D10 recuerda la puerta de sesión, como `rootNavigationFor`: cerrar sesión ya
  la mueve, sin un reinicio aparte que olvidar. Por eso entra AC19 (mismo usuario u otro, y el arranque).
- Guardia de R1: riesgo hallado en implement; un destino fuera de `screenRoutes` se queda sin marco (antes recibía la
  barra superior por el `else`). D11 usa `Route::class.sealedSubclasses` en `androidHostTest` (JVM). Sin confirmar que
  `kotlin-reflect` esté en el classpath de ejecución de `testAndroidHostTest`: este paso no pudo ejecutar Gradle. La
  caché tiene `koin-test-jvm` 4.2.2, que probablemente lo trae; T26 lo resuelve al ejecutarse.
- Fallback propuesto por el orquestador (comparar con otra lista explícita junto a `NavRoutes`), descartado en D11: una
  segunda lista a mano se olvida igual que la primera. Si falta `kotlin-reflect`, se añade solo al source set de test.
- spec: Ticket, Resumen y Comportamiento actual con #84; +AC17, +AC18, +AC19. ~AC6 pierde el ejemplo «como la primera
  tras el login» para caber en 60 líneas; mismo criterio, el test de AC6 no cambia.
- plan: Resumen, Enfoque (guardia y bloque #84), causa raíz, +D10, +D11, áreas, estrategia y riesgos. Para caber en 150
  líneas se condensan, sin cambiar contenido: Conocimiento reutilizable (el detalle sigue en Descubrimiento), el
  `tabNavOptions` de #67, el hoisting de #68, `RevenueCatRemoveAdsManager` de #69, `SyncActionTest`,
  `StartDestinationTest`, Dispositivo y dos riesgos.
- tasks: +T25, +T26 (Fase 3), +T27, +T28 (Fase 4), +T29 (Fase 5). Estado de spec, plan y tasks: `en-curso`.
- No comprobado en dispositivo, además de los de Excepciones: Android, girar el móvil o cambiar el tema con sesión (AC17).

## Hallazgos de converge

### <YYYY-MM-DD>

<Lo escribe el paso `converge`: qué criterios se verificaron y contra qué ficheros, qué dijeron los
checks y qué huecos se añadieron a `tasks.md`.>

### 2026-12-10 — converge: convergido, sin tareas nuevas

Diff revisado: `git diff origin/fix/60-63-cupo-anual-y-orden...HEAD` (14 commits, 25 ficheros). Rutas relativas a
`shared/src/commonMain/kotlin/al/ahgitdevelopment/municion/`. Todos los AC tienen al menos un test que los cita.

Criterios contra el código y los tests:
- AC1, AC3: `ui/main/ScreenChrome.kt:67` (`syncActionFor`), pintado en `ui/components/MunicionTopBar.kt:98`; sin el
  `else -> Unit`. AC2: el botón llama a `syncFromFirebase` (`MunicionTopBar.kt:105`), que no mira el estado previo
  (`ui/viewmodel/MainViewModel.kt:52-53`). Tests: `SyncActionTest` (3).
- AC4, AC5, AC10: `ui/main/StartDestination.kt:12` (`signedInRoot`, también rama `SIGNED_IN` de `startDestinationFor`)
  y `:42-47` (`tabNavOptions`); usado en `ui/main/MainScreen.kt:158`; sale `findStartDestination`. Tests:
  `StartDestinationTest` (3 nuevos; los 9 previos intactos). Las pestañas solo se pulsan en listas, donde Licencias es
  siempre la base (arranque con sesión, `rootNavigationFor` con `popUpTo(0)` tras login o migración): `popUpTo` nunca
  falla por no encontrar la raíz.
- AC6, AC7, AC11, AC12: `ui/components/ListPhase.kt:24` y `:41`; `isSyncing` de `MainScreen.kt:201` →
  `ui/navigation/MunicionNavHost.kt:52-61` → `XContent` → `XListContent` (sin valor por defecto). AC11, el aviso:
  `MainScreen.kt:116`. Tests: `ListPhaseTest` (3 nuevos; los 3 `AC11` previos intactos).
- AC8, AC13: `ui/viewmodel/MainViewModel.kt:100-103` (`showAdsOf`, `Eagerly`, inicial `!hasRemovedAds.value`) y `:31`;
  la caché siembra el flujo en el constructor de `purchases/RevenueCatRemoveAdsManager.kt:34`, el único binding
  (`di/Modules.kt:88`). Tests: `ShowAdsTest` (3).
- AC9, AC14, AC15, AC16 (R1): `ui/navigation/NavRoutes.kt:17` (`RouteClass`), `:74` (`screenRoutes`, 11 clases);
  `ui/main/ScreenChrome.kt:29-33,40,49`; `MainScreen.kt:68`; `MunicionTopBar.kt:70-72,149,159`;
  `ui/components/MunicionFAB.kt:42-49`; `ui/components/MunicionBottomBar.kt:91`. Grep en `ui/`: ni `qualifiedName`, ni
  `routeName`, ni `destination.route`, ni `contains("…Form")`, ni `findStartDestination`. Tests: `ScreenChromeTest`
  (10: 5 `AC10` adaptados, el de D7 y 4 nuevos) y `ScreenRoutesTest` (androidHostTest).
- AC17, AC18, AC19 (#84): `MainViewModel.kt:36-43` (`lastGate`, `onSessionGate`), `:110-113` (`shouldInitSync`);
  `MainScreen.kt:89`. Tests: `InitialSyncTest` (4).

Checks (`gradle-signal.sh`): `:shared:ktlintCheck` ✅ · `:shared:testAndroidHostTest` ✅ (XML: 39 tests en las 7
suites tocadas, 0 fallos, incluido `ScreenRoutesTest`) · `:shared:compileAndroidMain` ✅ ·
`:shared:compileKotlinIosSimulatorArm64` ✅ · `:androidApp:assembleDebug` ✅ · `spec-lint` ✅ (0 avisos).

Revisión de diseño:
- Pantalla por tipo: `hasRoute(KClass)` es, fuera de Android, `route.serializer().generateHashCode() == id`
  (navigation-common 2.10.0, `NavDestination.nonAndroid.kt:255`): la misma búsqueda de serializador por `KClass` que
  ya hace `navigate(objeto)` en iOS. Primer fotograma: sin entrada, `startDestination::class` (`ScreenChrome.kt:40`).
- D7: el test sustituido protegía que el texto de reserva fuera el que luego daba el NavController, para que el primer
  fotograma y el segundo tuvieran el mismo marco. Con tipos, esa igualdad queda garantizada por construcción
  (`startDestination::class` frente a la clase que casa `hasRoute`); el nuevo `AC10` y `AC16` cubren la reserva, y
  `ScreenRoutesTest` que toda ruta esté en `screenRoutes`. Se conserva la intención.
- D2, sin recrear el grafo: `NavHost` memoriza el grafo con `remember(route, startDestination, builder)` (navigation-compose
  2.10.0-rc01, `NavHost.kt:444`). El builder captura `navController`, `snackbarHostState`, `onRegisterSaveCallback`,
  `onFormSaved` e `isSyncing`; `innerPadding` va fuera, en el `modifier`. La lambda de `MainScreen.kt:201` solo captura
  el delegado `State` de `collectAsStateWithLifecycle`, que se reutiliza entre recomposiciones, y strong skipping
  (por defecto en Kotlin 2.5.0, sin desactivar en los `build.gradle.kts`) la memoriza: misma instancia, mismo builder.
  La lectura `isSyncing()` ocurre en el ámbito de cada destino de lista.
- #84: la puerta sale de `AuthViewModel._authState` (`MutableStateFlow` en un ViewModel de la actividad): tras recrearla,
  `MainScreen` ve `SIGNED_IN` desde el primer fotograma, sin pasar por `UNKNOWN` (`App.kt` no compone `MainScreen` en
  `UNKNOWN`), así que `shouldInitSync(SIGNED_IN, SIGNED_IN)` es `false`. Mismo usuario tras cerrar sesión:
  `SIGNED_IN → SIGNED_OUT` relanza el efecto y deja `lastGate = SIGNED_OUT`; el login siguiente sincroniza.
- Guardia D11: ninguna dependencia de ejecución cacheada de `:shared` declara `kotlin-reflect` en su `.module` o su
  `.pom` (solo plugins de Gradle, lint y `test-parameter-injector`); el origen sigue sin identificar. Si desaparece, el
  test falla con `KotlinReflectionNotSupportedError`, no pasa en falso.
- Strings: ninguna en `composeResources`; literales nuevos solo en previews; «Añadir …» del FAB intactos (#64).
  Sin `runBlocking`, `GlobalScope`, `shortcut:` ni tests borrados salvo el de D7.

Hallazgos sin tarea (no son huecos de este alcance):
- Estaría bien declarar `kotlin-reflect` (`version.ref = "kotlin"`) en `androidHostTest`, para no depender de un
  transitivo desconocido.
- Preexistente desde arranque-sin-sesion, no empeora: al recrear la actividad (girar, cambiar el tema) en un formulario o
  en ajustes, `currentBackStackEntryAsState()` vale `null` en el primer fotograma y la reserva es `startDestination`. Ese
  fotograma pintaría el marco de lista y el siguiente el del formulario. Sin comprobar en dispositivo; arreglo posible
  (`change` o issue): reservar la última pantalla con `rememberSaveable` antes que `startDestination`.
- `PreviewListPhaseContentEmptySyncing` (D8) dibuja un lienzo vacío (`LOADING` es un `Spacer`); la regla ya la cubre
  `ListPhaseTest`.

No comprobado (sin aprobación de dispositivo): los de Excepciones y AC17 en Android (girar o cambiar el tema con sesión).

## Excepciones

### 2026-12-10 — Checks de dispositivo no aprobados

El owner no aprobó dispositivo para este cambio. Quedan como No comprobado hasta una aprobación explícita, que se
haría con la skill `verify-on-device`:
- Android, build debug: iniciar sesión en la misma ejecución, alternar las cuatro pestañas y pulsar «atrás» (AC4, AC5,
  AC10).
- iOS simulador: título, FAB de añadir en las cuatro listas y FAB de guardar en un formulario (AC15).
- Cualquier plataforma, con la compra «Quitar anuncios» en caché: arranque en frío sin hueco del banner (AC8).

### 2026-12-10 — Sustitución aprobada de un test (D7)

Excepción explícita a la regla de oro 2 (no borrar ni ajustar tests), aprobada por el owner el 2026-12-10 (transmitida
por el orquestador en el paso tasks):
- Sale `ScreenChromeTest` · `AC10 a parameterless route is named like the navigation library names it`
  (`ScreenChromeTest.kt:60-63`). Afirmaba que `Login.routeName` es el `qualifiedName` de `Login`.
- Motivo: R1 borra `Route.routeName`, el objeto bajo test; la pantalla deja de reconocerse por texto (#71).
- Entra `AC10 before the first back-stack entry the screen is the start destination`: `currentScreen(null, Login)` es
  `Login::class`. Protege lo mismo que protegía el anterior: el marco correcto en el primer fotograma (T3).
- Los demás `AC10` conservan nombre y aserciones; solo cambian texto por clases (T2).
