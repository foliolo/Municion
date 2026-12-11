# Tareas — Arranque sin saltos antes de conocer la sesión

- Spec: `specs/arranque-sin-sesion/spec.md` · Plan: `specs/arranque-sin-sesion/plan.md`
- Estado: `implementado`

- [x] T1 `StartDestinationTest` en rojo: gate → ruta (UNKNOWN → null, SIGNED_OUT → Login, NEEDS_MIGRATION → Migration, SIGNED_IN → Licencias) y `Loading`/`NotAuthenticated`/`Error` → gate → AC1, AC2, AC3
- [x] T2 `AuthGate` + `AuthState.gate` (when exhaustivo) + `startDestinationFor` → verde → AC1, AC2, AC3
- [x] T3 `StartupScreen` (fondo del tema, logo 96 dp / 20 dp, centrado) con @Preview claro y oscuro → AC5, AC6
- [x] T4 `App.kt` pinta `StartupScreen` con UNKNOWN; `MainScreen` usa `startDestinationFor` una sola vez → AC1, AC7, AC8
- [x] T5 Android: `core-splashscreen`, `Theme.Municion.Starting` (día/noche) en `MainActivity`, `installSplashScreen` + keep condition → AC4, AC6
- [x] T6 iOS: `LaunchBackground`, `LaunchLogo` (redondeado, 96 pt) y `UILaunchScreen` en `Info.plist` → AC5, AC6
- [x] T7 Checks rápidos + build de simulador iOS sin parámetros → todos
- [x] T8 Simulador iOS (aprobado): instalación limpia sin sesión → arranque → login, sin Licencias; modo oscuro → AC1, AC2, AC5, AC6
- [ ] T9 Android físico (lo verifica el usuario): splash hasta el login, sin Licencias → AC4
- [x] T10 Tests en rojo: `rootNavigationFor` (mismo gate → null; cambios → ruta), `chromeFor`/`routeName`, `listPhaseOf` → AC9, AC10, AC11, AC13
- [x] T11 `rootNavigationFor`, `ScreenChrome`/`chromeFor`, `ListPhase`/`listPhaseOf` → verde → AC9, AC10, AC11, AC13
- [x] T12 `MainScreen`: navegar solo en cambios de gate, `initSync` al entrar con sesión, cromo desde el destino inicial → AC9, AC10, AC13
- [x] T13 ViewModels y pantallas de lista: `List<T>?` hasta la primera emisión; sin mensaje de vacío en LOADING → AC11
- [x] T14 `scripts/branding/render-app-logo.swift` + recursos por densidad en composeResources, Android e iOS; login y arranque usan `app_logo_rounded` → AC12
- [x] T15 Android: `splash_icon.xml` (logo 96 dp sin reescalar), `Theme.Municion` día/noche como tema de la app → AC6, AC12
- [x] T16 Checks rápidos + builds de simulador iOS y APK debug → todos
- [x] T17 Simulador iOS: arranque sin sesión → login una sola vez; arranque con sesión sin mensaje de lista vacía (alcance reducido a petición del usuario) → AC9, AC10, AC11
- [x] T18 Emulador Android: el splash muestra el logo a 96 dp, nítido, y la app llega a Licencias (alcance reducido a petición del usuario) → AC4, AC12
