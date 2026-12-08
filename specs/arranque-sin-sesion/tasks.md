# Tareas — Arranque sin saltos antes de conocer la sesión

- Spec: `specs/arranque-sin-sesion/spec.md` · Plan: `specs/arranque-sin-sesion/plan.md`
- Estado: `en-curso`

- [x] T1 `StartDestinationTest` en rojo: gate → ruta (UNKNOWN → null, SIGNED_OUT → Login, NEEDS_MIGRATION → Migration, SIGNED_IN → Licencias) y `Loading`/`NotAuthenticated`/`Error` → gate → AC1, AC2, AC3
- [x] T2 `AuthGate` + `AuthState.gate` (when exhaustivo) + `startDestinationFor` → verde → AC1, AC2, AC3
- [x] T3 `StartupScreen` (fondo del tema, logo 96 dp / 20 dp, centrado) con @Preview claro y oscuro → AC5, AC6
- [x] T4 `App.kt` pinta `StartupScreen` con UNKNOWN; `MainScreen` usa `startDestinationFor` una sola vez → AC1, AC7, AC8
- [x] T5 Android: `core-splashscreen`, `Theme.Municion.Starting` (día/noche) en `MainActivity`, `installSplashScreen` + keep condition → AC4, AC6
- [x] T6 iOS: `LaunchBackground`, `LaunchLogo` (redondeado, 96 pt) y `UILaunchScreen` en `Info.plist` → AC5, AC6
- [x] T7 Checks rápidos + build de simulador iOS sin parámetros → todos
- [x] T8 Simulador iOS (aprobado): instalación limpia sin sesión → arranque → login, sin Licencias; modo oscuro → AC1, AC2, AC5, AC6
- [ ] T9 Android físico (lo verifica el usuario): splash hasta el login, sin Licencias → AC4
