# Plan — Arranque sin saltos antes de conocer la sesión

- Spec: `specs/arranque-sin-sesion/spec.md`
- Estado: `aprobado`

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
- Dispositivo: simulador iOS, instalación limpia sin sesión (AC1, AC2, AC5, AC6); Android físico lo verifica el
  usuario (AC4).
- Checks rápidos de los Guardarraíles.

## Riesgos

- Firebase tarda en emitir sin red → GitLive emite el usuario guardado sin red; el splash no debería bloquearse.
- Tema del splash aplicado a otras activities → se pone solo en `MainActivity`.
