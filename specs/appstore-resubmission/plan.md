# Plan — Corrección de defectos para el reenvío a App Store

- Spec: `specs/appstore-resubmission/spec.md`
- Estado: `implementado`

Resumen: corregir los seis defectos con dos refactors que crean costuras testeables (R1 avisos de calendario, R2 borrado de cuenta); el resto son cambios in situ y borrados.

## Enfoque

- Calendario (AC1–AC7, AC19, AC20): R1 lleva a commonMain la regla de avisos. Los actuals solo hablan con EventKit o `CalendarContract`.
- La regla común decide fechas (0 y −30 días, 09:00), títulos, notas y la exclusión de licencias sin caducidad.
- Al editar, la regla borra los avisos de la licencia original y crea los de la nueva.
- Al borrar o editar, se borran los avisos del original aunque sea tipo A: limpia los del año 3000 que Android creó antes.
- `LicenciaFormViewModel` guarda la licencia original al cargar, con el mismo patrón que `oldCompra` en `CompraFormViewModel`.
- iOS: `requestFullAccessToEventsWithCompletion` sustituye a `requestAccessToEntityType`; `ensureAccess` solo es cierto con `EKAuthorizationStatusFullAccess`.
- iOS: cada evento lleva un `EKAlarm` con desplazamiento relativo 0.
- iOS: `rememberPermissionRequester(CALENDAR)` refleja el estado real de EventKit y se reevalúa al volver a primer plano.
- Compra (AC8, AC9, AC17): el VM pone el lugar por defecto con las opciones que le pasa la pantalla.
- El desplegable de compra muestra solo el estado; desaparecen el `LaunchedEffect` y el fallback `ifBlank` de `CompraFormScreen.kt:58-62,198`.
- Tutorial (AC10): se borran `TutorialDialog`, sus 16 imágenes, sus strings y la sección Ayuda.
- Privacidad (AC11, AC18): fila «Política de privacidad» siempre visible; abre la URL con `LocalUriHandler` de Compose.
- Notificaciones (AC12): se quita el `LaunchedEffect` de `MainScreen.kt:77-83`.
- Borrado (AC13–AC16): R2. Email pide la contraseña en un diálogo; Google repite el login; Apple sigue igual.
- `SocialAuthProvider` gana `reauthenticateWithGoogle()`; cada actual reutiliza su obtención de token y llama a `reauthenticate`.
- Sin ramas por entorno de revisión, build type, launch arguments ni flags de QA: historial de rechazo 5.6.
- Rama: `feature/kmp-migration`, por instrucción del usuario. No se crea ni se cambia de rama.

## Conocimiento reutilizable

- `kmp-recipes:kotlin-test-turbine-fakes` — fakes a mano de los ports, `runTest`, nombres de test que citan el AC.
- `kmp-recipes:i18n-compose-resources` — strings en `values/` (es, por defecto) y `values-en/`.
- `kmp-recipes:push-fcm` — la petición de permiso es independiente del cableado FCM, que se conserva.
- engram #249 — en iOS, GitLive devuelve códigos de error de Auth numéricos; sustenta D2.
- Apple TN3152 y «Accessing the event store» — API nueva y clave nueva; write-only no lee eventos.
- Código existente: `oldCompra`, campo de contraseña de `LoginScreen.kt:278`, `ConfirmDialog` de Ajustes.
- Código existente: `FirebaseAuthRepository.reauthenticate(credential)`, hoy sin uso.
- `android-skills`: ninguna aplica; no hay permisos ni APIs Android nuevas.

## Evaluación de diseño

- Causa raíz / punto de inserción:
  - Calendario: `IosCalendarManager.ensureAccess` usa una API que en iOS 17+ no pide nada; la regla de avisos vive en cada actual.
  - Compra: dos escritores de `tienda` (efecto de pantalla e `initialize`); la UI muestra un valor que no está en el estado.
  - Borrado: `AccountSettingsViewModel.deleteAccount` solo reautentica Apple y depende de `FirebaseUser`, que no se puede fakear.
- Señales: duplicación (fechas y títulos en dos actuals; `31/12/3000` en dos sitios) · arreglo lejos de la causa (fallback en UI) · no testeable en commonTest.
- Opciones:
  - A — in situ: API nueva, `if` de tipo A y borrado previo en el VM; default en la UI · coste S · deja la lógica sin tests.
  - B — refactor primero: R1 y R2, luego los arreglos · coste M · riesgo: tocar el adaptador Android de calendario.
  - C — aplazar: A ahora, B registrado en `Deuda de diseño` de `journal.md`.
- Recomendación: B, porque los AC de calendario y borrado solo son testeables con esas costuras.
- Refactors aprobados:
  - R1 `CalendarManager` queda como port fino (acceso, insertar y borrar un evento); la regla pasa a `LicenseReminders` en commonMain.
  - R2 Port `AccountGateway` sobre `FirebaseAuthRepository` y `SocialAuthProvider`; el flujo de borrado pasa a `DeleteAccountUseCase`.

## Decisiones

- D1 Acceso completo al calendario — descartadas: write-only, que no lee ni borra eventos propios (AC4, AC7); EventKitUI, que confirma cada evento.
- D2 Reautenticar siempre antes de borrar (Q3) — descartada: solo tras `requires-recent-login`: dos caminos, y en iOS el código es numérico (#249).
- D3 Precedencia de reautenticación: Apple, Google, contraseña. El usuario anónimo borra sin reautenticar, como hoy.
- D4 Info.plist: `NSCalendarsFullAccessUsageDescription` sustituye a `NSCalendarsUsageDescription` (target 18.6); el texto dice que la app crea y borra avisos.
- D5 Notificaciones: se quita la petición en ambas plataformas (Q1), junto con `AppPermission.NOTIFICATIONS` e `IosPushPermissionRequester`, que quedan muertos.
- D6 Se conservan `AppDelegate` (solo cambian comentarios), `MyFirebaseMessagingService`, `UIBackgroundModes` y el permiso del manifiesto.
- D7 Ajustes: sección Privacidad siempre visible; «Opciones de privacidad» solo con consentimiento; la sección Ayuda desaparece.
- D8 Los eventos se emparejan por día, título y notas en ambas plataformas; solo por título (iOS hoy) borra avisos ajenos.
- D9 Una sola constante para `31/12/3000`, hoy repetida en `LicenciaFormState.kt:50` y `LicenciaFormViewModel.kt:182`.
- D10 iOS con acceso denegado: «Permitir» abre Ajustes con `UIApplicationOpenSettingsURLString` (Q2).
- D11 Los títulos de los avisos llegan inyectados a `LicenseReminders`, para testear sin cargar recursos.
- D12 Los fallos del calendario siguen sin bloquear el guardado ni el borrado de la licencia (AC19).

## Áreas afectadas

- Módulos y paquetes: `:shared` (`platform/`, `auth/`, `domain/usecase/`, `ui/forms/`, `ui/settings/`, `ui/main/`, `ui/viewmodel/`, `ui/components/`).
- Fuera de `:shared`: `iosApp/iosApp/Info.plist` y comentarios de `iosApp/iosApp/AppDelegate.swift`.
- Source sets:
  - commonMain: `LicenseReminders`, `AccountGateway` y `FirebaseAccountGateway`, `DeleteAccountUseCase`, VMs, pantallas, strings.
  - androidMain: `AndroidCalendarManager` reducido al port; `AndroidSocialAuthProvider.reauthenticateWithGoogle`.
  - iosMain: `IosCalendarManager` (API nueva, alarma, port); requester de calendario; `IosSocialAuthProvider.reauthenticateWithGoogle`.
- expect/actual y ports: sin `expect` nuevos. Ports: `CalendarManager` (firma nueva), `AccountGateway` (nuevo), `SocialAuthProvider` (+1 método).
- Capas: domain (`LicenseReminders`, `DeleteAccountUseCase`) · data/auth (`FirebaseAccountGateway`) · presentation (cuatro VMs y sus pantallas).
- DI (Koin): `dataModule` registra `LicenseReminders`, `FirebaseAccountGateway bind AccountGateway` y `DeleteAccountUseCase`.
- DI (Koin): `platformModule` sigue registrando los `CalendarManager` de cada plataforma.
- Navegación: ninguna; Tutorial es un diálogo, no una ruta.
- UI y diseño: el proyecto no usa Pencil. `@Preview` de la tarjeta de calendario, el diálogo de contraseña y Ajustes.
- i18n nuevas: política de privacidad, diálogo de contraseña, errores de reautenticación y textos de la tarjeta de calendario.
- i18n cambiadas: `settings_delete_account_message` deja de hablar solo de Apple.
- i18n borradas: `tutorial`, `tutorial_description` y `settings_section_help`.
- Borrados: `ui/components/TutorialDialog.kt`, `drawable/tutorial_01..08.jpg` y `drawable-en/tutorial_01..08.jpg`.
- Targets: Android e iOS; hay cambios en commonMain, androidMain e iosMain.

## Estrategia de test

- `commonTest`:
  - `LicenseRemindersTest` con `CalendarManager` falso y títulos fijos: AC2, AC4, AC5, AC7, AC19.
  - `CompraFormStateTest` sobre la función pura del lugar por defecto: AC8, AC9, AC17.
  - `DeleteAccountUseCaseTest` con `AccountGateway` falso: AC13, AC14, AC15, AC16 y la precedencia de D3.- Tests de plataforma: ninguno; `iosTest` no enlaza `FirebaseCore` fuera de Xcode.
- No hay harness de test de UI Compose. AC1, AC3, AC6, AC10, AC11, AC12 y AC18 se verifican en simulador y `@Preview`.
- Esa excepción a «cada AC tiene un test» se registra en `Excepciones` de `journal.md`.
- Dispositivo: simulador iOS, aprobado por el usuario para este reenvío; incluye borrar una cuenta de email y otra de Google.
- Dispositivo: AC20 en emulador Android, con aprobación expresa para esa ejecución.
- Checks rápidos con `./scripts/sdd/gradle-signal.sh`: `:shared:testAndroidHostTest`, `:shared:compileAndroidMain`.
- Checks rápidos: `:shared:compileKotlinIosSimulatorArm64`, `:androidApp:assembleDebug`, `:shared:ktlintCheck`.

## Riesgos

- Revisión cuestiona el acceso completo al calendario → texto de Info.plist que nombra crear y borrar; explicarlo en las notas de revisión.
- La política publicada no menciona calendario ni borrado de cuenta → actualizar `docs/privacy_policy.md` junto a los metadatos.
- R1 toca el adaptador Android de calendario → mismas consultas `CalendarContract`; regla cubierta en commonTest; AC20 en emulador.
- Google reautentica con otra cuenta → Firebase lo rechaza; AC15 cubre el mensaje y la cuenta intacta.
- Sin la petición, iOS no registra APNs → las campañas de consola no llegan a iOS; aceptado, no hay función visible.
- Usuario de email que no recuerda su contraseña → la restablece desde el login; el diálogo lo indica.
- API de JVM en commonMain rompe iOS → compilar iOS en cada tarea que toque commonMain.

---
Presupuesto: 150 líneas, de las que la evaluación de diseño 15 o menos. Notas de descubrimiento,
sondeos, inventarios de ficheros y callejones sin salida van a `journal.md`.
