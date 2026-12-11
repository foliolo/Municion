# Journal — Arranque sin saltos antes de conocer la sesión

Log de solo-añadir de esta feature. Nada aquí es normativo: lo son el spec, el plan y las tareas. Aquí
vive todo lo que si no los inflaría, para que sigan siendo baratos de releer. Los agentes lo leen por
secciones, nunca entero.

Añade las entradas al final de su sección. Nunca reescribas ni borres una anterior: táchala si resultó
ser incorrecta y di por qué.

## Descubrimiento

<Cómo es el código hoy: ficheros implicados, el camino de los datos, qué existe y se puede reutilizar
(incluidas recetas de kmp-recipes y observaciones de engram), qué falta, y las señales de diseño que
encontró `define`.>

## Hallazgos

### <YYYY-MM-DD> — <título corto>

<Una medición base, un comportamiento sorprendente, un sondeo de un endpoint, un enfoque descartado y
el motivo.>

## Deuda de diseño

### <YYYY-MM-DD> — <título corto>

<Un refactor aplazado a propósito (opción C), o un `shortcut:` que quedó en el código: qué y dónde, por
qué esperó, y el disparador para revisarlo.>

## Cambios tras la aprobación

### <YYYY-MM-DD> — <qué cambió>

<Lo escribe el paso `change`: qué se movió, por qué y qué documentos se actualizaron.>

## Hallazgos de converge

### <YYYY-MM-DD>

<Lo escribe el paso `converge`: qué criterios se verificaron y contra qué ficheros, qué dijeron los
checks y qué huecos se añadieron a `tasks.md`.>

### 2026-12-10

Primer converge de este spec (issue #65). Revisado sobre `develop` = 4.1.0 (`42076b0`) leyendo el código
actual; el cambio (`3cd67de..9357c41`) ya está publicado.

- Checks con `gradle-signal.sh`, todos en verde:
  - `:shared:ktlintCheck`, `:shared:compileAndroidMain` y `:androidApp:assembleDebug`.
  - `:shared:testAndroidHostTest --rerun`: 98 tests y 0 fallos. Este spec aporta 18: `StartDestinationTest` 9,
    `ScreenChromeTest` 6 y `ListPhaseTest` 3.
  - `:shared:compileKotlinIosSimulatorArm64 --rerun`: los 6 avisos previos de `getOrThrow`/`runCatching`,
    ninguno nuevo. `spec-lint`: ok.
- Trazabilidad por criterio:
  - AC1 → `App.kt:26-27`, `AuthViewModel.kt:46` y `StartDestination.kt:16` (`StartDestinationTest` AC1 ×2).
  - AC2 → `AuthViewModel.kt:47` y `StartDestination.kt:17` (AC2 ×2). AC3 → `StartDestination.kt:18-19` (AC3 ×2).
  - AC4 → `MainActivity.kt:23`, `values/themes.xml:14-18` y `AndroidManifest.xml:41`. Sin test de host: emulador
    API 37 en T18; falta el Android físico (T9).
  - AC5 → `StartupScreen.kt:32-43`, `Info.plist:244-252`, `LaunchBackground.colorset` y `project.pbxproj:411/450`
    (T8). AC6 → `values-night/themes.xml:4`, el colorset oscuro (= `Color.kt:89`) y las dos `@Preview` de
    `StartupScreen.kt:45-55`.
  - AC7 y AC13 → `MainScreen.kt:84-93` con `rootNavigationFor` (AC13 ×2). AC8 → el `AuthViewModel` vive en el
    ViewModelStore: volver de segundo plano no regresa a `Loading`.
  - AC9 → `StartDestination.kt:26-29` y `MainScreen.kt:84-89` (AC9). AC10 → `ScreenChrome.kt:29-38` y
    `MainScreen.kt:71` (`ScreenChromeTest` ×6); `AnimatedVisibility` arranca en su estado, sin animar la entrada.
  - AC11 → `ListPhase.kt:14-38`, los cuatro ViewModels de lista con `StateFlow<List<T>?>` que empieza en `null` y
    las cuatro pantallas con `ListPhaseContent` (`ListPhaseTest` ×3).
  - AC12 → `StartupScreen.kt:24/38`, `LoginScreen.kt:180-182` y `splash_icon.xml`. Por densidad,
    `app_logo_rounded`, `splash_logo` y `LaunchLogo` son el mismo fichero (md5 idéntico) de 96 dp exactos
    (96–384 px). El máster de 1024 px ya no está en el binario.
- Diseño: sin `shortcut:`, `runBlocking`/`GlobalScope`, colores fijos ni código generado editado. El rango solo
  añade tests. El spec no añade strings (el logo es decorativo).
- Observaciones, no bloqueantes (no se añaden tareas):
  - En Android, cada recreación de `MainActivity` (girar el móvil, cambiar a modo oscuro) recompone `MainScreen`, y
    `LaunchedEffect(gate)` (`MainScreen.kt:91-93`) relanza `initSync()`: otra sincronización completa y otro
    `RemoveAdsManager.initialize`. Ya pasaba antes del spec (el efecto anterior hacía lo mismo). Arreglo: que
    `MainViewModel` recuerde el uid ya inicializado. No hay issue: conviene abrir uno.
  - Las cuatro `*ListContent` (p. ej. `TiradasScreen.kt:89`) no tienen estado, este spec las tocó y no tienen
    `@Preview`. Pueden ir con #64, que toca los mismos ficheros.
  - `AppAndroidPreview` (`MainActivity.kt:42-46`) pinta `App()`, que pide ViewModels a Koin, así que la preview no
    puede renderizarse. Arreglo: borrarla.
- Deuda ya registrada como issue: #61 (MobileAds en el hilo principal), #67 (pestañas tras iniciar sesión), #68
  (vacío durante la primera sync) y #69 (hueco del banner). También #71 (rutas por nombre de clase en
  `ScreenChrome` y `MunicionFAB`) y #64 (textos escritos en código en `MainScreen`).
- No comprobado: T9, en Android físico y también en API 26–30. Necesita dispositivo, sin aprobación en este
  converge. Los pasos están en `specs/verificacion-4.1.0.md`.
- Veredicto: convergido. `spec.md`, `plan.md` y `tasks.md` pasan a `implementado`. `hecho` espera a que el
  propietario verifique T9.

## Excepciones

<Lo que se deja sin hacer a sabiendas, con el motivo y qué lo desbloquearía. Los problemas previos del
repositorio que bloquean un check van aquí, para no confundirlos con deuda de esta feature. También los
checks de dispositivo que el usuario no aprobó, con el comando exacto.>

### 2026-12-10 — T9 sin ejecutar

T9 (splash hasta el login en un Android físico, también en API 26–30) es una prueba manual del propietario en su
móvil y no tiene comando. El converge del 2026-12-10 no tenía aprobación para usar dispositivos. Se desbloquea con la
verificación del propietario siguiendo `specs/verificacion-4.1.0.md`.

## Gate — 2026-12-08

Diseño aprobado por el usuario («Me parece buena propuesta. Impleméntala y corrige ambas plataformas»): API SplashScreen en Android, launch screen + pantalla de arranque idénticos en iOS, regla de primera pantalla sin rama por defecto. Spec, plan y tasks se escriben ya aprobados.

## Implementación — 2026-12-08

- T1 rojo: 6 tests de `StartDestinationTest` fallan con `NotImplementedError` (declaraciones vacías). T2 verde: 82/82.
- T3–T6 hechos; T7: ktlint, `testAndroidHostTest --rerun` (82), Android, iOS (`--rerun`), `assembleDebug` y build de simulador sin parámetros OK; la app iOS lleva `UILaunchScreen` con `LaunchBackground` y `LaunchLogo` en `Assets.car`.

## T8 — simulador iOS (iPhone 17 Pro Max, iOS 27.2), 2026-12-08

Instalación limpia sin sesión (llavero del simulador reseteado). Vídeo del arranque muestreado cada 100 ms (74 fotogramas): ninguno tiene la barra superior ni la navegación inferior verdes de las listas (AC1, AC2). Secuencia: inicio → launch screen (fondo crema, logo redondeado centrado) → `StartupScreen` idéntica → login (AC5). En modo oscuro el arranque usa el fondo `#141310` (AC6). En el simulador en frío (Debug), la pantalla de arranque dura unos 4 s hasta que Firebase responde. AC8 (volver de segundo plano) no se ha probado en dispositivo: el gate nunca vuelve a UNKNOWN tras resolverse. T9 (Android físico) lo verifica el usuario.

## Cambio — 2026-12-08 (verificación del usuario en dispositivo)

El usuario probó en Android físico y en el simulador de iPhone e informó de dos cosas: el icono del splash se ve
pixelado y, tras el arreglo, el login «parpadea dos veces». Pidió revisar a fondo el flujo de inicio y la primera
navegación.

Método: grabación de vídeo del simulador (`simctl io … recordVideo`) y un lector de TODOS los fotogramas
(`.artifacts/tools/storyboard.swift`) que agrupa fotogramas iguales en segmentos. El muestreo cada 100 ms de T8 no
veía transiciones de 1–4 fotogramas: T8 dio por bueno AC2 con un método insuficiente.

Línea base sin sesión: arranque (2,8 s) → login con hueco de banner (3 fotogramas, 65 ms) → pantalla en blanco
(4 fotogramas, 190 ms) → login. Línea base con sesión: arranque → «No licenses registered» sin barras (1 fotograma)
→ lista con barra superior (6 fotogramas) → aparece la barra inferior → banner → anuncio nativo.

Logo: `ic_launcher-playstore.png` (512 px, en `develop` y en la carpeta de releases) es el original; `app_logo.png`
y el AppIcon de iOS (1024 px) son ampliaciones suavizadas con fondo morado. No hay fuente de más resolución. En
components-resources 1.12.2 un drawable sin calificador se trata como mdpi y no se amplía (CMP-5657): el dentado
viene de reducir 1024 → 288 px con filtro bilineal al dibujar.

Causas y arreglos: ver «Cambio 2026-12-08» en plan.md. AC9–AC13 y T10–T18 añadidos; el usuario lo pidió
explícitamente, así que el cambio queda aprobado.

## Implementación del cambio — 2026-12-08

- T10 rojo: 12 tests nuevos fallan con `NotImplementedError` (94 tests, 12 fallos). T11 verde: 94/94.
- T12: `MainScreen` recibe `gate`; navega solo cuando el gate cambia (`rootNavigationFor`), lanza `initSync` al
  entrar con sesión y calcula el cromo con `chromeFor(currentRoute ?: startDestination.routeName, …)`.
  `MunicionBottomBar` pasa a ser sin estado (`currentRoute`, `onTabClick`): tenía su propia lectura del
  NavController y se ocultaba sola hasta que este informaba, así que llegaba 200 ms después que la barra superior.
- T13: los cuatro ViewModels de lista exponen `List<T>?` (null hasta la primera emisión de Room) y las pantallas
  usan `ListPhaseContent`: en LOADING no pintan nada.
- T14–T15: `scripts/branding/render-app-logo.swift` genera el logo de 96 dp para mdpi–xxxhdpi. Login y arranque
  usan `app_logo_rounded`; el splash de Android usa `splash_icon.xml` (inset del 33,33 %: el sistema estira el
  icono sobre 288 dp, así que el tercio central son 96 dp) y `Theme.Municion` día/noche; `LaunchLogo` de iOS se
  regenera con los mismos píxeles. El máster de 1024 px (1 MB) ya no va en el binario.
- T16: ktlint, `testAndroidHostTest --rerun` (94), Android, iOS (`--rerun`), `assembleDebug` y build de simulador OK.

## Verificación en dispositivo — 2026-12-08

El usuario pidió a mitad del cambio no seguir revisando fotograma a fotograma y centrarse en lo que pidió, así que
T17 y T18 se redujeron a una comprobación cada una:

- T17 (simulador iPhone 17 Pro Max): arranque sin sesión → pantalla de arranque → login UNA vez, sin pantalla en
  blanco ni hueco de banner (antes: login → blanco 190 ms → login). Arranque con sesión: arranque → Licencias con
  barra superior y botón; la lista llega ~200 ms después (build Debug) sin el mensaje «No licenses registered».
  La barra inferior tardía se arregló después de esa grabación y no se volvió a grabar.
- T18 (emulador Pixel 8 Pro, Android 37, modo oscuro): el splash del sistema muestra el logo redondeado a ~288 px
  (96 dp a 3x), nítido, sobre el fondo oscuro del tema; la app llega a Licencias. Arranque en frío: 2,6 s hasta el
  primer fotograma (Debug, emulador). Sin comprobar en API 26–30 (ruta de compatibilidad del splash).

No comprobado: Android físico (lo prueba el usuario), iPad, inicio y cierre de sesión grabados, AC8.

## Deuda de diseño (vista en esta revisión, fuera de lo pedido)

- Tras iniciar sesión en la misma ejecución, las pestañas hacen `popUpTo(findStartDestination())`, que es el
  login y ya no está en la pila: cada cambio de pestaña apila una entrada. Con sesión al arrancar no pasa.
  Disparador: cualquier cambio en la navegación de pestañas (probar con «atrás» en Android).
- Tras un login en instalación limpia, la lista muestra el mensaje de vacío mientras dura la primera
  sincronización. Disparador: tocar el estado de sincronización en las listas.
- `MainViewModel.showAds` arranca en `true` aunque la compra «Quitar anuncios» ya esté en caché: el hueco del
  banner puede asomar un fotograma a quien compró. Disparador: tocar el banner o RevenueCat.
- `MobileAds.initialize` corre en el hilo principal al arrancar en Android (ANR ya visto en Crashlytics) y alarga
  el splash. Disparador: el ticket de ANR de AdMob.
