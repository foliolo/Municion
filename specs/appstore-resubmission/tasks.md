# Tareas — Corrección de defectos para el reenvío a App Store

- Spec: `specs/appstore-resubmission/spec.md` · Plan: `specs/appstore-resubmission/plan.md` · Log: `specs/appstore-resubmission/journal.md`
- Estado: `implementado`

Tests primero, en `shared/src/commonTest`; checks con `./scripts/sdd/gradle-signal.sh`. Tocar commonMain obliga a compilar iOS.
Strings en `values/` (es) y `values-en/`. Rama `feature/kmp-migration`, sin ramas nuevas.

## Fase 1 — Preparación
- [x] T1 Base: `:shared:testAndroidHostTest` en verde antes de tocar código; anotarlo en `journal.md`

## Fase 2 — Refactor preparatorio (preserva el comportamiento)
- [x] T2 `LicenseRemindersTest` de caracterización con `FakeCalendarManager`: dos eventos 09:00, días 0 y −30, títulos y notas de hoy → R1, AC2
- [x] T3 Port fino en `platform/CalendarManager.kt`; regla a `domain/usecase/LicenseReminders.kt` con títulos inyectados (D11) → R1
- [x] T4 `AndroidCalendarManager.kt` e `IosCalendarManager.kt` implementan el port con las consultas y el emparejamiento de hoy → R1
- [x] T5 `LicenciaFormViewModel` y `LicenciaViewModel` usan `LicenseReminders`; Koin en `dataModule`; T2 verde; commit propio → R1
- [x] T6 `DeleteAccountUseCaseTest` de caracterización con `FakeAccountGateway`: Apple reautentica, revoca y borra; anónimo borra directo → R2, AC16
- [x] T7 Port `AccountGateway`, `auth/FirebaseAccountGateway.kt` y `domain/usecase/DeleteAccountUseCase.kt` con el flujo de hoy → R2
- [x] T8 `AccountSettingsViewModel.deleteAccount` delega en el caso de uso; Koin en `dataModule`; T6 verde; commit propio → R2

## Fase 3 — Tests (rojo)
- [x] T9 `LicenseRemindersTest` (verde antes y después): si el port falla o no hay acceso, crear y borrar no lanzan → AC19
- [x] T10 `CompraFormStateTest` (verde antes y después): «Campo de tiro» no descuenta cupo ni excede → AC17
- [x] T11 `LicenseRemindersTest`: licencia tipo A (centinela) o sin fecha no crea eventos → AC5
- [x] T12 `LicenseRemindersTest`: editar deja solo los eventos nuevos y borra los del original, aunque sea tipo A → AC4
- [x] T13 `LicenseRemindersTest`: borrar una licencia conserva los avisos de otra con la misma fecha → AC7
- [x] T14 `CompraFormStateTest`: compra nueva sin tocar el lugar, o antigua con `tienda = null`, queda con «Tienda» → AC8, AC9
- [x] T15 `DeleteAccountUseCaseTest`: email reautentica con contraseña y Google con Google antes de borrar → AC13, AC14
- [x] T16 `DeleteAccountUseCaseTest`: reautenticación fallida o cancelada no borra y devuelve error → AC15
- [x] T17 `DeleteAccountUseCaseTest`: precedencia Apple, Google, contraseña (D3) → AC13, AC14, AC16

## Fase 4 — Implementación (verde, luego refactor)
- [x] T18 Una constante para `31/12/3000` en `LicenciaFormState.kt:50`, `LicenciaFormViewModel.kt:182` y `LicenseReminders` (D9) → AC5
- [x] T19 `LicenseReminders`: excluye licencias sin caducidad, reemplaza los avisos del original, borra por día, título y notas; T11–T13 verdes → AC4, AC5, AC7
- [x] T20 `LicenciaFormViewModel` guarda la licencia original al cargar, como `oldCompra`, y la pasa a `LicenseReminders` → AC4
- [x] T21 `IosCalendarManager.kt`: `requestFullAccessToEventsWithCompletion`; acceso solo con `EKAuthorizationStatusFullAccess` (D1) → AC1
- [x] T22 `IosCalendarManager.kt`: `EKAlarm` relativo 0 en cada evento; borra emparejando día, título y notas (D8) → AC3, AC7
- [x] T23 `iosApp/iosApp/Info.plist`: `NSCalendarsFullAccessUsageDescription` sustituye a `NSCalendarsUsageDescription`; texto de crear y borrar avisos (D4) → AC1
- [x] T24 `PermissionRequester.ios.kt`: CALENDAR refleja EventKit, se reevalúa en primer plano; si se denegó, abre Ajustes (D10) → AC1, AC6
- [x] T25 `LicenciaFormScreen.kt:217-236`: textos de la tarjeta a recursos; `@Preview` de la tarjeta → AC6
- [x] T26 `CompraFormState`: función pura del lugar por defecto; `CompraFormViewModel.initialize` la aplica; T14 verde → AC8, AC9
- [x] T27 `CompraFormScreen.kt`: pasa las opciones al VM; quita el `LaunchedEffect` (l.58-62) y el `ifBlank` (l.198) → AC8, AC9
- [x] T28 Borrar `TutorialDialog.kt`, `tutorial_01..08.jpg` de `drawable/` y `drawable-en/`, sus strings y la sección Ayuda → AC10
- [x] T29 `AccountSettingsScreen.kt`: Privacidad siempre visible, «Política de privacidad» con `LocalUriHandler`; consentimiento como hoy (D7) → AC11, AC18
- [x] T30 Quitar la petición de `MainScreen.kt:77-83`, `AppPermission.NOTIFICATIONS` e `IosPushPermissionRequester`; comentarios de `AppDelegate.swift` (D5, D6) → AC12
- [x] T31 `SocialAuthProvider.reauthenticateWithGoogle()`; los actuals reutilizan su token de Google y llaman a `reauthenticate` → AC14
- [x] T32 `FirebaseAccountGateway`: reautentica con contraseña vía `FirebaseAuthRepository.reauthenticate` y con Google vía T31 → AC13, AC14
- [x] T33 `DeleteAccountUseCase`: reautentica siempre antes de borrar (D2, D3); T15–T17 verdes → AC13, AC14, AC15
- [x] T34 Diálogo de contraseña (patrón `LoginScreen.kt:278`) con aviso de restablecerla, errores, `settings_delete_account_message`; `@Preview` → AC13, AC15

## Fase 5 — Validación
- [x] T35 `:shared:ktlintFormat`, luego `:shared:ktlintCheck` y `:shared:testAndroidHostTest` en verde
- [x] T36 Compilan `:shared:compileAndroidMain`, `:shared:compileKotlinIosSimulatorArm64` y `:androidApp:assembleDebug`
- [x] T37 Strings nuevas en `values/` y `values-en/`, ninguna borrada sigue referenciada; `@Preview` de tarjeta, diálogo y Ajustes
- [x] T38 El diff no añade ramas por entorno, build type, launch arguments ni flags de QA (App Store 5.6)
- [x] T41 (hallado en T39) El campo de contraseña del borrado reordena lo tecleado en iOS ("abc"→"bca"): OutlinedSecureTextField + TextFieldState → AC13
- [ ] T39 Simulador iOS (necesita aprobación), con borrado de cuentas email, Google y Apple → AC1, AC2, AC3, AC4, AC5, AC6, AC7, AC8, AC9, AC10, AC11, AC12, AC13, AC14, AC15, AC16, AC18, AC19
- [x] T40 Emulador Android (necesita aprobación): tarjeta de calendario y avisos como hoy → AC20
- [x] T42 (hallado en T40) Android: `deleteEvents` consultaba el calendario (necesita READ_CALENDAR) y al editar no se creaban los eventos nuevos → borrado por selección con WRITE_CALENDAR → AC4, AC20
