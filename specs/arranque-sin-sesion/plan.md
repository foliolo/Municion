# Plan — Arranque sin saltos antes de conocer la sesión

- Spec: `specs/arranque-sin-sesion/spec.md`
- Estado: `implementado`

Resumen: la regla de la primera pantalla pasa a una función pura testeable sin rama por defecto; mientras la
sesión es desconocida no se monta el NavHost; Android usa la API SplashScreen y iOS un launch screen idéntico a
la pantalla de arranque de Compose.

## Enfoque

- `AuthGate` (UNKNOWN, SIGNED_OUT, NEEDS_MIGRATION, SIGNED_IN), derivado de `AuthState` con un `when` exhaustivo,
  y `startDestinationFor(gate): Route?` (null para UNKNOWN). Sin `else`: un estado nuevo no puede caer en Licencias.
- `App.kt`: con UNKNOWN pinta `StartupScreen` (fondo del tema y `app_logo` de 96 dp con esquinas de 20 dp,
  centrado); si no, `MainScreen`, que calcula una sola vez (`remember`) su destino inicial con `startDestinationFor`.
  Login/logout siguen por el `LaunchedEffect` actual.
- Android: `androidx.core:core-splashscreen` 1.2.0; tema `Theme.Municion.Starting` (padre `Theme.SplashScreen`,
  fondo `#FDF9F3` / noche `#141310`, `postSplashScreenTheme` = el tema actual) solo en `MainActivity`;
  `installSplashScreen()` con `setKeepOnScreenCondition { authState is Loading }` sobre el mismo `AuthViewModel`
  (Koin, mismo ViewModelStore que `koinViewModel()`).
- iOS: `Assets.xcassets` con `LaunchBackground` (claro/oscuro) y `LaunchLogo` (logo redondeado, 96 pt a @1x/@2x/@3x);
  `UILaunchScreen` en `Info.plist` con `UIColorName`/`UIImageName`, sin respetar safe area (centro de pantalla,
  como el `Box` de Compose); `INFOPLIST_KEY_UILaunchScreen_Generation = NO`.

### Cambio 2026-12-08: arranque medido fotograma a fotograma (AC9–AC13)

Grabando el arranque y leyendo todos los fotogramas (no un muestreo) aparecieron cuatro defectos más:

- Renavegación: `LaunchedEffect(authState)` se ejecuta también en la primera composición y hace
  `navigate(Login) { popUpTo(0) }` aunque el destino inicial ya es el login: login (65 ms) → blanco (190 ms) → login.
  Arreglo: `rootNavigationFor(previous, current)` devuelve ruta solo cuando el gate CAMBIA; `initSync()` se lanza
  al entrar en SIGNED_IN (`LaunchedEffect(gate)`).
- Cromo: con `currentRoute == null` (primeros fotogramas) no se reconocía pantalla de auth y se pintaba el hueco
  del banner sobre el login; con sesión, la barra superior y la inferior aparecían en fotogramas distintos.
  Arreglo: `chromeFor(route, hasSaveCallback, showAds)` puro (ruta desconocida → nada) y
  `currentRoute ?: startDestination.routeName`.
- Lista vacía: los ViewModels de lista arrancan con `emptyList()` y la pantalla mostraba «No hay licencias» un
  fotograma antes de la primera emisión de Room. Arreglo: flujos `List<T>?` (null = aún sin datos) y
  `listPhaseOf(items)` (LOADING no pinta nada).
- Logo: Compose dibujaba `drawable/app_logo.png` (1024 px, tratado como mdpi) a 96 dp con filtro bilineal →
  dentado; el splash de Android ampliaba el foreground de 108 dp a 240 dp. El original real es de 512 px (el de
  1024 es una ampliación). Arreglo: `scripts/branding/render-app-logo.swift` genera el logo de 96 dp con esquinas
  de 20 dp para mdpi–xxxhdpi (remuestreo de alta calidad) y lo escribe en composeResources (`app_logo_rounded`),
  en el `res` de Android (`splash_logo` + `splash_icon.xml`, 96 dp centrado en 288 dp, sin fondo de icono) y en
  `LaunchLogo` de iOS. El máster de 1024 px sale del binario (pasa a `scripts/branding/`).
- Android: `Theme.Municion` (fondo de ventana = fondo del tema, día/noche) como tema de la app y
  `postSplashScreenTheme`, para que no asome una ventana blanca en modo oscuro.

## Conocimiento reutilizable

- API SplashScreen de AndroidX (documentación oficial) · logo y tamaño del login (`LoginScreen.kt:182-188`).

## Evaluación de diseño

- Causa raíz: `MainScreen.kt:63-68` (`else -> Licencias` incluye `Loading`) y `App.kt` sin estado de carga.
- Señales: rama por defecto que oculta un estado; no testeable en commonTest (la regla vive en un composable).
- Opciones: A — añadir `Loading` al `when` in situ · S · sigue sin test. B — regla pura + `AuthGate` · S · testeable.
- Recomendación: B (sin refactor previo necesario).
- Refactors aprobados: ninguno.

## Decisiones

- D1 Splash de Android: API SplashScreen; descartado un splash solo en Compose (deja la ventana en blanco previa).
- D2 iOS: launch screen + `StartupScreen` idénticos; no hay API para mantener el launch screen.

## Áreas afectadas

- commonMain: `auth/AuthViewModel.kt` (gate), `ui/main/StartDestination.kt` (nuevo), `App.kt`,
  `ui/main/MainScreen.kt`, `ui/main/StartupScreen.kt` (nuevo, con @Preview claro/oscuro).
- androidApp: catálogo (`core-splashscreen`), `res/values{,-night}/themes.xml`, `AndroidManifest.xml`,
  `MainActivity.kt`.
- iosApp: `Assets.xcassets`, `Info.plist`, `project.pbxproj` (generación del launch screen).
- i18n: ninguna (el logo no lleva texto; `contentDescription` null, es decorativo).

## Estrategia de test

- `commonTest`: `StartDestinationTest` (AC1–AC3 con `AuthGate`; `Loading`, `NotAuthenticated` y `Error` → gate).
  `StartDestinationTest` (AC9, AC13 con `rootNavigationFor`), `ScreenChromeTest` (AC10), `ListPhaseTest` (AC11).
- Dispositivo: vídeo del arranque leído fotograma a fotograma en simulador iOS y emulador Android (AC9–AC12).
- Dispositivo: simulador iOS, instalación limpia sin sesión (AC1, AC2, AC5, AC6); Android físico lo verifica el
  usuario (AC4).
- Checks rápidos de los Guardarraíles.

## Riesgos

- Firebase tarda en emitir sin red → GitLive emite el usuario guardado sin red; el splash no debería bloquearse.
- Tema del splash aplicado a otras activities → se pone solo en `MainActivity`.
