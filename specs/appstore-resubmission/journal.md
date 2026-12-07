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
