# Journal — Corrección de defectos para el reenvío a App Store

Log de solo-añadir de esta feature. Nada aquí es normativo: lo son el spec, el plan y las tareas. Aquí
vive todo lo que si no los inflaría, para que sigan siendo baratos de releer. Los agentes lo leen por
secciones, nunca entero.

Añade las entradas al final de su sección. Nunca reescribas ni borres una anterior: táchala si resultó
ser incorrecta y di por qué.

## Descubrimiento

### 2026-12-07 — define

Rama: se queda en `feature/kmp-migration` por instrucción del usuario. Sin Jira.

**Calendario**
- `IosCalendarManager.kt:44` usa `requestAccessToEntityType`. Con SDK de iOS 17+ no pide nada y
  devuelve error (Apple TN3152).
- `Info.plist:27` solo declara `NSCalendarsUsageDescription`. En iOS 17+ eso deniega automáticamente
  cualquier petición («Accessing the event store», recuadro *Important*).
- Write-only «lets your app create new events but doesn't let it read any events [...] including
  events your app created». Borrar al eliminar y deduplicar al editar exigen acceso completo:
  confirmado.
- `insertEvent` (l.78-95) no añade `EKAlarm`. `removeEvents` (l.97-120) empareja solo por título
  en la ventana del día: borraría el aviso de otra licencia que caduque el mismo día. Android
  (`AndroidCalendarManager.kt:83-86`) empareja título + descripción.
- Regla duplicada: fechas (0 y −30 días, 09:00), títulos y descripción en los dos actuals.
- `LicenciaFormViewModel.save` (l.131) crea avisos sin borrar los del original. La guarda
  `fechaCaducidad.isNotBlank()` siempre es cierta: `LicenciaFormState.toLicencia` (l.50) rellena
  `31/12/3000`. Centinela repetido en `LicenciaFormViewModel.kt:182`.
- `LicenciaViewModel.deleteLicencia` (l.44-49) borra los avisos tras borrar la licencia (best-effort).
- `PermissionRequester.ios.kt:18` devuelve `AlwaysGrantedPermissionRequester` para CALENDAR, así
  que `CalendarPermissionPrompt` (`LicenciaFormScreen.kt:217-236`) nunca se pinta en iOS. Sus
  textos están en duro, en español.
- Android: `PRIMARY_CALENDAR_ID = 1L` fijo y sin filas de `Reminders`; queda fuera de alcance.

**Compra**
- `CompraFormScreen.kt:58-62`: `LaunchedEffect(state.isEditing, state.tienda)` pone el primer lugar
  si está vacío. `CompraFormViewModel.initialize` (l.61-77) sobrescribe el estado con `fromGuia`,
  que deja `tienda = ""`.
- Si ambas escrituras caen en el mismo frame, Compose nunca ve la clave «Tienda», la clave no
  cambia y el efecto no se relanza. El desplegable (l.198) pinta `ifBlank { first }`: se ve
  «Tienda» con el estado vacío, y `save` (l.142) falla.
- Edición: el efecto excluye `isEditing`; una compra antigua con `tienda = null` muestra «Tienda»
  y falla igual.
- `tienda` se guarda como texto localizado (`Tienda`/`Store`); `isCompraCampoTiro` acepta los dos
  idiomas. Con `null` cuenta como tienda, así que el default «Tienda» no cambia el cupo.

**Tutorial y Ajustes**
- Tutorial es un diálogo (`ui/components/TutorialDialog.kt`), no una ruta. Imágenes en
  `drawable/` y `drawable-en/` (8 + 8). Es la única fila de la sección Ayuda
  (`AccountSettingsScreen.kt:218-225`).
- La sección Privacidad (l.207-216) solo aparece si `isConsentAvailable`. El repo no usa
  `LocalUriHandler` todavía.
- URL de la política comprobada: carga «Política de privacidad», pero no menciona calendario,
  notificaciones push ni borrado de cuenta.

**Notificaciones**
- `MainScreen.kt:77-83` pide el permiso tras `Authenticated`, en ambas plataformas.
- En iOS, `IosPushPermissionRequester` es lo único que llama a `registerForRemoteNotifications`.
  `AppDelegate.swift` solo reacciona a callbacks; sus comentarios (l.7-16) describen el flujo
  post-login. Sin el requester, iOS no obtiene token APNs.
- Android declara `POST_NOTIFICATIONS` y tiene `MyFirebaseMessagingService`.

**Borrado de cuenta**
- `AccountSettingsViewModel.kt:136-164` solo reautentica a usuarios Apple.
- `FirebaseAuthRepository.reauthenticate(credential)` existe y no se usa.
- Los dos `SocialAuthProvider` ya obtienen el idToken de Google (iOS por bridge con accessToken,
  Android con Credential Manager); falta reautenticar con él en vez de iniciar sesión.
- El texto `settings_delete_account_message` solo menciona Apple.
- Campo de contraseña con visibilidad en `LoginScreen.kt:278`; no hay componente reutilizable.

**Testabilidad**
- `commonTest` solo tiene tests de sync. No hay tests de ViewModel.
- Repositorios y casos de uso son clases finales; `FirebaseUser` (GitLive) no se puede fakear.
  Mokkery no mockea clases finales sin configuración extra. De ahí R1 y R2.
- No hay harness de test de UI Compose; `iosTest` no enlaza `FirebaseCore` fuera de Xcode.

**Conocimiento consultado**
- engram #249: en iOS, GitLive da `FirebaseAuthException.code` numérico. Desaconseja clasificar
  `requires-recent-login` por código.
- kmp-recipes: `kotlin-test-turbine-fakes`, `i18n-compose-resources`, `push-fcm`.
- Fuentes Apple:
  https://developer.apple.com/documentation/technotes/tn3152-migrating-to-the-latest-calendar-access-levels
  https://developer.apple.com/documentation/eventkit/accessing-the-event-store

## Hallazgos

### <YYYY-MM-DD> — <título corto>

<Una medición base, un comportamiento sorprendente, un sondeo de un endpoint, un enfoque descartado y
el motivo.>

### 2026-12-07 — Base antes de tocar código (T1)

`./scripts/sdd/gradle-signal.sh :shared:testAndroidHostTest` en verde (BUILD SUCCESSFUL, 26 s) sobre
`a852d36`: 15 tests, 0 fallos — `SyncIdGeneratorTest` 4, `SyncOutboxConfigTest` 5, `TolerantParsersTest` 6.
`commonTest/.../domain/usecase/` existe pero está vacío.

### 2026-12-07 — Rojo → verde de implement (T2–T34)

- Tras la fase 3 (T9–T17): 46 tests, 12 en rojo, todos por aserción y no por compilación.
  `LicenseRemindersTest` 3 (AC5 tipo A, AC4 ×2), `CompraFormStateTest` 2 (AC8, AC9),
  `DeleteAccountUseCaseTest` 7 (AC13 ×2, AC14 ×2, AC15 ×3). Para que compilaran se añadieron firmas
  sin comportamiento: `schedule(previous)`, `withDefaultTienda` como no-op, los métodos nuevos de
  `AccountGateway` y `requiredReauthentication`. Esos commits `test(...)` (`2dad4de`, `e51b633`,
  `70eab17`) quedan en rojo a propósito; la cabeza está en verde.
- Verdes desde el principio, documentan el contrato: AC5 «sin fecha» (la fecha vacía no parsea), los
  dos tests de AC7 en la regla común y AC15/AC16 de Apple. El defecto de AC7 vivía en el adaptador de
  iOS (emparejaba solo por título). Se corrige en T22 y no tiene test fuera del dispositivo.
- En T19 se añadió `AC5 saving a type A licence does not ask for calendar access` (rojo → verde):
  `LicenseReminders` no pide acceso si no hay nada que escribir ni borrar. Así no sale el diálogo de
  iOS al guardar una licencia tipo A.
- Final: 46 tests, 0 fallos (`LicenseRemindersTest` 12, `DeleteAccountUseCaseTest` 13,
  `CompraFormStateTest` 6, sync 15).

### 2026-12-07 — Notas de implementación

- R1: «sin acceso al calendario» ya no se registra en Crashlytics (iOS lo hacía con `error(...)`). Solo
  se registran los fallos reales del port. En iOS, `insertEvent` lanza si `saveEvent` devuelve
  `false` (por ejemplo, sin calendario por defecto), y ese fallo queda registrado.
- iOS: «Permitir» abre Ajustes en cualquier estado que no sea «sin decidir» ni acceso completo
  (denegado, restringido o solo escritura).
- El requester de calendario de iOS reutiliza `CalendarManager.ensureAccess()` vía `koinInject` y
  vuelve a leer el estado en `LifecycleResumeEffect`.
- La tarjeta reutiliza `calendar_permission_title`, `calendar_permission_rationale` y `action_allow`,
  que ya existían en los dos idiomas. No se añadieron strings para ella.
- Diálogo de contraseña: «Eliminar» se desactiva con el campo vacío. Al confirmar se cierra, y un
  fallo se muestra en el snackbar de borrado (`settings_delete_error_password` / `_google` / `_apple`),
  el mismo canal que ya usaba Apple.
- `AlwaysGrantedPermissionRequester` quedó sin usos al quitar NOTIFICATIONS y se borró.
- `CompraFormScreen` carga `lugar_compra` antes de `initialize`. `stringArrayResource` es bloqueante
  en Android e iOS (`ResourceState.blocking.kt` de CMP 1.12.2), así que la lista nunca llega vacía.
- `compileKotlinIosSimulatorArm64` salía `UP-TO-DATE` porque otra sesión ejecuta Gradle sobre el
  mismo árbol. Se forzó con `--rerun`: compila.
- Queda `btn_tutorial_entrar`, un string heredado y sin usos que el plan no listaba.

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

### 2026-12-08

Revisado sobre `c445dd7`, con el diff `a852d36..HEAD`. Los commits de `compra-guia-link`
(`c67a16c..63b6887`) no se tratan como alcance de este spec. Solo se comprobó que AC8, AC9 y AC17 siguen
cumpliéndose sobre su versión de `CompraFormViewModel.initialize`.

- Checks, con `gradle-signal.sh`, todos en verde:
  - `:shared:ktlintCheck --rerun` y `:shared:compileAndroidMain`.
  - `:shared:compileKotlinIosSimulatorArm64 --rerun`: compila de nuevo, 14 s.
  - `:androidApp:assembleDebug`.
  - `:shared:testAndroidHostTest --rerun`: 73 tests y 0 fallos. Este spec aporta 31:
    `LicenseRemindersTest` 12, `DeleteAccountUseCaseTest` 13 y 6 de `CompraFormStateTest`.
- Trazabilidad por criterio:
  - AC2, AC4, AC5, AC7 y AC19 → `LicenseReminders.kt:30-50`.
  - AC3 → `IosCalendarManager.kt:61`. AC1 → `IosCalendarManager.kt:40-50` e `Info.plist:27`.
  - AC6 → `PermissionRequester.ios.kt:33-57` y `LicenciaFormScreen.kt:225`.
  - AC8 y AC9 → `CompraFormState.kt:73` y `CompraFormViewModel.kt:82`. AC17 → `CreateCompraUseCase.kt:20`.
  - AC10 y AC11 → `AccountSettingsScreen.kt:236-250` y `:274`. AC12: no queda ningún
    `requestAuthorization`, `registerForRemoteNotifications` ni `AppPermission.NOTIFICATIONS`.
  - AC13–AC16 → `DeleteAccountUseCase.kt:25-44`, `FirebaseAccountGateway.kt`,
    `AndroidSocialAuthProvider.kt:55` e `IosSocialAuthProvider.kt:51`. AC20 →
    `AndroidCalendarManager.kt:46-59`, solo en el emulador (T40).
- Diseño:
  - Sin `shortcut:`, sin ramas por entorno, build type ni launch arguments (5.6) y sin tests borrados
    ni debilitados.
  - Strings emparejadas en `values/` y `values-en/`, y `@Preview` de la tarjeta, del diálogo y de
    Ajustes.
- Observación 1, no bloqueante: `LicenseReminders.update` pide acceso aunque solo vaya a borrar. En iOS,
  con el permiso sin decidir, borrar una licencia o editar una de tipo A muestra el diálogo de acceso
  completo sin crear ningún aviso.
- Observación 2, no bloqueante: `btn_tutorial_entrar` sigue sin usos en los dos `strings.xml`.
- AC20 y las implementaciones de plataforma de AC14 no tienen test en `commonTest`, igual que los AC de
  `Excepciones`. Se cubren en el dispositivo.
- Pendiente de T39 en el dispositivo, que necesita aprobación:
  - AC14 (Google, en iOS y en Android) y AC16 (Apple), sin cuentas en el simulador.
  - AC6, rama «denegado → Ajustes»: no consta en el journal.
  - AC18 depende de la región y AC9 necesita datos de 3.x.
- No se añaden tareas. Veredicto: convergido. `spec.md`, `plan.md` y `tasks.md` pasan a `implementado`.
  T39 queda abierta porque no está completa.

## Excepciones

### 2026-12-07 — AC de UI y plataforma sin test en commonTest

AC1, AC3, AC6, AC10, AC11, AC12 y AC18 no tienen test en `commonTest`. El proyecto no tiene harness
de test de UI Compose, y `iosTest` no enlaza `FirebaseCore` fuera de Xcode. Se verifican en el
simulador iOS (aprobado por el usuario para este reenvío) y con `@Preview`. Lo desbloquearía un
harness de UI test en el host Android, o que `iosTest` enlazara.

## Gate define — 2026-12-07

Aprobado por el usuario con todas las recomendaciones: Q1 sí (sin petición automática de notificaciones
también en Android), Q2 sí («Permitir» abre Ajustes si ya se denegó), Q3 reautenticar siempre antes de
borrar, diseño B (R1 + R2). La actualización de `docs/privacy_policy.md` (calendario, borrado de cuenta) va
fuera de este spec, junto con los metadatos.

## Hallazgo en simulador — 2026-12-07

Con la build firmada en local (entitlements activos), borrar una licencia en iOS 27.2 SÍ muestra el diálogo
de sistema «Allow Full Access / Don't Allow» aunque solo exista `NSCalendarsUsageDescription` y se use el
`requestAccessToEntityType` deprecado. La hipótesis «el prompt nunca aparece» (AC1) queda matizada: el fallo
puede estar en el momento en que se pide (solo al borrar, no al guardar) y no en la ausencia total del prompt.
Los AC siguen siendo válidos; verificar en la tarea de simulador qué ocurre al GUARDAR una licencia nueva.

## Gate tasks — 2026-12-07

Aprobado por el usuario, con T40 (emulador Android para AC20) incluido.

## Hallazgo en simulador (2) — 2026-12-07

Tras reinstalar (permiso de calendario sin decidir), GUARDAR una licencia en iOS 27.2 muestra el diálogo de sistema
«would like full access to your Calendar» con el texto de `NSCalendarsUsageDescription`. Es decir, AC1 ya se cumple
hoy con el API deprecado: el calendario NO estaba roto en silencio. Siguen siendo defectos reales AC3 (sin alarma),
AC4 (duplicados al editar) y AC5 (eventos en el año 3000). La respuesta a Apple no debe afirmar que el calendario
«no funcionaba». La migración a `requestFullAccessToEvents` + `NSCalendarsFullAccessUsageDescription` sigue siendo la
forma correcta (el API viejo está deprecado) pero no arregla un fallo visible.

## T39 en curso — 2026-12-07 (simulador iPhone 17 Pro Max, iOS 27.2, build Debug firmada en local)

Verificado: AC12 (sin aviso de notificaciones en instalación limpia ni al relanzar), AC10 y AC11 (Ajustes sin Ayuda
ni Tutorial; «Política de privacidad» abre Safari), AC6 y AC1 (tarjeta → «Permitir» → diálogo con el texto nuevo →
la tarjeta desaparece), AC2 (dos eventos a las 09:00, caducidad y 30 días antes, notas con el número de licencia),
AC3 (alarma a la hora del evento; iOS añade además su alarma por defecto, `default_alarm=1`), AC4 (al editar quedan
solo los eventos nuevos), AC7 (al borrar se van sus eventos), AC5 (tipo A no crea eventos), AC8 (compra nueva sin
tocar el lugar se guarda; nota: se guarda el texto localizado, «Store» en inglés), AC15 email (contraseña errónea →
«Could not verify your password…», cuenta intacta).

Defecto encontrado → T41: en el diálogo de contraseña del borrado, tras el primer carácter el cursor vuelve al inicio
(teclear «a», «b», «c» con pausas deja «bca»). Un revisor no podría borrar su cuenta (5.1.1(v)). Causa: campo
`value`/`onValueChange` con `String` dentro de `AlertDialog`; al habilitarse «Eliminar» se recompone y en iOS se
pierde la selección. Arreglo: `OutlinedSecureTextField` + `rememberTextFieldState()`. Sin test de host posible (es
comportamiento del campo en iOS): se verifica en simulador.
T41 verificado en simulador: «a», «b», «c» → «abc»; con la contraseña correcta la cuenta de prueba se borra de
Firebase Auth y la app vuelve al login (AC13). Pendientes de T39 sin credenciales en el simulador: AC14 (Google),
AC16 (Apple); AC18 depende de la región (no hay formulario de consentimiento en este simulador); AC9 sin datos 3.x.

## T40 — emulador Android (Pixel 8 Pro, Android 37), 2026-12-08

- AC12: tras iniciar sesión no aparece la petición de notificaciones (POST_NOTIFICATIONS sin conceder).
- AC20: la tarjeta aparece; «Allow» abre el diálogo del sistema; al conceder WRITE_CALENDAR la tarjeta desaparece.
  Una licencia tipo B crea dos eventos a las 09:00 (caducidad y 30 días antes).
- Defecto → T42: al EDITAR, `AndroidCalendarManager.deleteEvents` hacía `query` + borrado por id. La consulta exige
  READ_CALENDAR y la app solo pide WRITE_CALENDAR, así que lanzaba `SecurityException`. `LicenseReminders` abortaba
  antes de insertar y el error quedaba silenciado: quedaban los eventos viejos y no se creaban los nuevos. Era una
  regresión de este spec (antes al menos se duplicaban). Arreglo: un único `delete(CONTENT_URI, selection, args)`.
- Tras T42: dos ediciones seguidas dejan solo el último par; borrar la licencia borra sus eventos; tipo A no crea eventos.

## Arreglos tras converge — 2026-12-08

- Punto 1 de converge: `LicenseReminders` solo llama a `ensureAccess()` (que puede mostrar el diálogo) cuando hay avisos que crear; para solo borrar usa el nuevo `CalendarManager.hasAccess()`, que no pregunta. Tests: `AC5 deleting a licence does not ask for calendar access`, `AC5 editing a licence into type A does not ask for calendar access` y `AC4 deleting a licence with access already granted still removes its reminders` (rojo: 3 fallos de aserción con 76 tests; verde: 76/76).
- Punto 2: eliminada la string `btn_tutorial_entrar` (es/en), sin usos.
- ADR-0002 (acceso completo al calendario) y ADR-0003 (reautenticar siempre antes de borrar) en `docs/decisions/`.
