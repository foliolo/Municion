# Plan — Sugerencias desde la app y valorar la app

- Spec: `specs/sugerencias-y-valoracion/spec.md`
- Estado: `aprobado`

Resumen: Formulario desde Ajustes que escribe `feedback/{key}` y `feedbackMeta/lastAt` en `users/{uid}` en una sola
actualización; reglas por rama (R1), función de 2.ª gen que manda el correo por SMTP de Workspace y `PlatformInfo` (R2).

## Enfoque

Dominio y datos (`commonMain`; forma exacta de reglas y función en `journal.md`):
- `domain/usecase/Feedback.kt`, junto a `AccountGateway`: `FeedbackType` (`suggestion|bug|other`), `TechnicalInfo`,
  `Feedback(type, message, technical: TechnicalInfo?, locale)`, el port `FeedbackRepository` (`newKey(uid)`,
  `suspend send(uid, key, feedback): Result<Unit>`) y las reglas puras `validateFeedback(type, message)` (recorta; 10–2000
  con `String.length`, la medida de las reglas) y `technicalInfoOf(device, include)` (recorta al límite de las reglas).
- `data/repository/RtdbFeedbackRepository.kt` (`singleOf … bind FeedbackRepository::class`): `newKey` con `push().key`;
  `send` hace `updateChildren` en `users/$uid` con `feedbackUpdate(key, feedback, serverTime)`, puro: rutas hoja con
  cadenas y `ServerValue.TIMESTAMP` en `createdAt` y `feedbackMeta/lastAt`. Sin outbox de sync.

Plataforma (R2, D4):
- `platform/PlatformInfo.kt`: `PlatformInfo { deviceInfo(): DeviceInfo; localeTag(): String }`, `DeviceInfo(platform,
  appVersion, appBuild, osVersion, deviceModel)`, `enum class AppPlatform { ANDROID, IOS }`.
- `AndroidPlatformInfo(context)` (`PackageManager`, `PackageInfoCompat`, `Build`) e `IosPlatformInfo` (`NSBundle`,
  `UIDevice`, `uname`, D6), cada uno en su `platformModule`. Se borran `Platform.kt` y sus dos actuals.

Formulario (`ui/forms/feedback/`):
- `@Serializable data object FeedbackForm : Route` en `NavRoutes.kt` y `screenRoutes`; en `formScreens` (barra y FAB de
  guardar por `hasSaveCallback`); título en `MunicionTopBar.getFormTitle`; `composable<FeedbackForm>` en `MunicionNavHost`
  con `onFormSaved`, `snackbarHostState` y `onRegisterSaveCallback`.
- `FeedbackFormViewModel(repository, platformInfo, currentUserId, crashReporter)`: `state` (tipo, casilla, errores
  `StringResource`, `deviceInfo` visible) y `uiState` (`Idle`, `Sending`, `Sent`, `Error(StringResource)`, D7).
  `send(message)` valida, ignora el doble toque, reutiliza la clave del primer intento (D9) y registra los fallos.
- `FeedbackFormScreen`, patrón de `TiradaFormScreen`: `DisposableEffect` registra `{ viewModel.send(text) }`; `Sent` →
  `onSaved(getString(feedback_thanks))`; `Error` → snackbar. Mensaje en `TextFieldState` (D8).
- `FeedbackFormContent` sin estado: `SingleChoiceSegmentedButtonRow`, campo multilínea con contador y error, casilla con
  los cinco valores. Previews: vacío, con errores, enviando.

Ajustes (`ui/settings/AccountSettingsScreen.kt`):
- `SettingsScreenContent` (194-272) recibe `onSendFeedback` y `onRateApp`; sección `settings_section_help` entre
  Privacidad y Cuenta con dos `SettingsRow`. Sus dos previews muestran la sección.
- `ui/settings/StoreReview.kt` (D5): `storeReviewUris(AppPlatform)` y `openFirstUri(uris, open)`, que salta la URI que
  lance `IllegalArgumentException`, como `onPrivacyPolicy` (178-184). `AccountSettingsViewModel` recibe `PlatformInfo`.

Reglas (`database.rules.json`, R1, D3):
- `users/$uid` conserva `.read`; su `.write` baja a `db`, con las validaciones de hoy intactas, y a
  `settings/ads_removed` (3.x, `isBoolean()`); las rutas de 1.x/2.x fuera de `db/` dejan de aceptarse (change 2026-12-10).
- `feedback/$id`: `.write` solo crear (`!data.exists() && newData.exists()`); `.validate` exige campos obligatorios,
  tipos y longitudes, `createdAt === now`, `lastAt === now` en `newData` y `$other: false`; `.indexOn` en `createdAt`.
- `feedbackMeta/lastAt`: `.write` con `newData.exists()`; `.validate` `=== now` y anterior ausente o `< now - 60000`.

Correo (`functions/`, TypeScript, D1, D2, D11):
- `src/index.ts`: `onValueCreated("/users/{uid}/feedback/{id}")` en `us-central1`, con los secretos; delega.
- `src/handleFeedback.ts`, dependencias inyectadas (`countSince`, `userEmail`, `send`): tope de D2; `logger.error`
  sin catch mudo. `src/feedbackMail.ts`, puro: asunto `[Tu Armería] Sugerencia · 4.2.0 (Android)` (sin versión si no
  hay datos técnicos), cuerpo en texto plano, `replyTo` si hay correo (AC13), sin saltos de línea en cabeceras.
- `firebase.json`: añade `functions` y `emulators.database`; conserva `database` y `storage`.

Documentos: ADR 0005 «Canal de sugerencias y envío de correo» (D1, D2, D3, R1, retención) y su fila en el índice;
`docs/privacy_policy.md` es/en: §2 mensajes de soporte, §3 Google Workspace como encargado, §5 conservación (Q3);
`internal-docs/firebase_rules_deploy.md`: orden de D12. CI: D13.

## Conocimiento reutilizable

- Engram #605 (repositorios sin costura sobre GitLive) → port con fake; #594 (booleanos 0/1 en iOS) → solo cadenas (D10).
- kmp-recipes `backend/cloud-functions-counters`: trigger 2.ª gen, `setGlobalOptions`, «no silencies el catch»; se
  adapta a RTDB, TypeScript y Node 24. `testing/kotlin-test-turbine-fakes`, `architecture/navigation-type-safe-routes`,
  `ui/i18n-compose-resources`. `sdd-flow:kmp-platform-code` para R2. android-skills: ninguna aplica.
- Tal cual: `SettingsSection`/`SettingsRow`, FAB de guardar, `onFormSaved`, `FakeCrashReporter`, `CurrentUserIdProvider`.

## Evaluación de diseño

- Punto de inserción: `SettingsScreenContent`, una ruta de formulario, `database.rules.json` bajo `users/$uid` y `functions/`.
- Señales: pelea con el diseño — el `.write` de `users/$uid` concede todo lo de debajo (en RTDB los permisos se heredan y
  un borrado no pasa `.validate`): no hay forma de imponer «solo crear» ni el límite por minuto · código muerto
  (`getPlatform()`, sin llamadores) donde va `PlatformInfo` · sin costura para tests sobre GitLive (#605).
- Opciones:
  - A — in situ: dejar el `.write` y validar con `.validate` · coste S · deja editar, borrar y saltarse el límite.
  - B — R1 y R2 primero, luego la feature · coste M · riesgo: romper escrituras antiguas fuera de `db/`.
  - C — A ahora, B como deuda.
- Recomendación: B, porque AC7 es imposible sin R1 y R2 solo sustituye código muerto.
- Refactors aprobados:
  - R1 Reglas por rama: el `.write` de `users/$uid` baja a `users/$uid/db` y `settings/ads_removed`; `feedback` y
    `feedbackMeta/lastAt` con reglas propias. Las escrituras de sync no cambian (AC12; tests de regresión en el emulador antes de tocar nada).
  - R2 El port `PlatformInfo` sustituye a la plantilla `Platform.kt` y sus dos actuals.
- Deuda (C): `FormUiState` con texto literal (#64); cuatro sitios por cada ruta de formulario nueva (journal).

## Decisiones

- D1 Correo: `nodemailer` a `smtp.gmail.com:465` con la cuenta de Workspace y contraseña de aplicación en `defineSecret`
  (`SMTP_USER`, `SMTP_PASSWORD`). From = `SMTP_USER`, To = `admin@apptolast.com`, Reply-To = correo de Auth (Admin SDK).
  Descartado un servicio transaccional: otro encargado y otra cuenta.
- D2 Tope sin contador: la función cuenta los mensajes del usuario con `createdAt` de las últimas 24 h y envía si son 10
  o menos. Fiable porque el cliente no edita ni borra (R1) y `createdAt` es del servidor. Descartados: nodo fuera de
  `users/{uid}` (sobrevive al borrado, AC8) y contador en `feedbackMeta` (estado duplicado y transacción).
- D3 Límite por minuto: `lastAt` va en la misma actualización, el mensaje exige `lastAt === now` y `lastAt` no se borra.
- D4 `PlatformInfo` como interfaz con implementación en `platformModule` (patrón de `CalendarManager`, pauta de
  `sdd-flow:kmp-platform-code`); descartado `expect fun`: sin fake para el ViewModel y Context por service locator.
- D5 Valorar: Android `market://details?id=al.ahgitdevelopment.municion` y, si falla, la ficha web de Play; iOS
  `https://apps.apple.com/app/id6778791673?action=write-review`. Sin `expect` extra: `PlatformInfo` da la plataforma.
- D6 Modelo: iOS, identificador de `uname` (`iPhone16,1`; `UIDevice.model` solo dice «iPhone»); Android, fabricante y modelo.
- D7 `FeedbackUiState` propio con `StringResource`, como `AccountSettingsViewModel`; descartado `FormUiState`: su texto
  es literal (#64) y AC2/AC10 piden traducción.
- D8 Mensaje en `TextFieldState` con `rememberSaveable` en la pantalla: `value`/`onValueChange` movía el cursor en iOS
  (`AccountSettingsScreen.kt:437-438`). El ViewModel lo recibe en `send`; tipo y casilla siguen en su estado.
- D9 Sin conexión: GitLive 2.4.0 sin persistencia lanza a los ~2 s (`awaitWhileOnline`), pero el SDK guarda la escritura
  y la entrega al volver la red (Q6). La clave fija hace que un reintento choque con «solo crear» y no duplique.
  Descartados `.info/connected` (da «sin red» con la conexión ociosa) y `purgeOutstandingWrites` (cancela la sync).
- D10 Solo cadenas, más los dos `TIMESTAMP`; el booleano de la casilla no se guarda (#594).
- D11 Función: Node 24 (`nodejs20` se retiró el 2026-10-30; en local hay 20.19.5, así que nada de Node 22+),
  `us-central1` como la instancia, `maxInstances` bajo, sin reintentos (un fallo SMTP deja mensaje y log), vitest.
- D12 Despliegue (propietario): copia de las reglas desplegadas, reglas, secretos y función, y por último la app.
- D13 CI: job `functions` en `build.yml` (Node 24, Java 21, `npm ci`, build, unit y reglas con `emulators:exec`).
- D14 Textos en `values/` (español, por defecto) y `values-en/`, como el proyecto; contador `%1$d/%2$d`.

## Áreas afectadas

- `:shared`: `domain/usecase/`, `data/repository/`, `platform/`, `di/` y los dos `PlatformModule`, `ui/forms/feedback/`,
  `ui/settings/`, `ui/navigation/`, `ui/main/ScreenChrome.kt`, `ui/components/MunicionTopBar.kt`, `composeResources`.
- Source sets: `commonMain`/`commonTest`; `androidMain`/`iosMain` solo `PlatformInfo`; sin `expect` nuevos. Targets: ambos.
- Raíz: `database.rules.json`, `firebase.json`, `functions/` (nuevo), `build.yml`, `docs/`, `internal-docs/`. Navegación:
  `FeedbackForm`. UI: pantalla y sección nuevas; el proyecto no usa Pencil.

## Estrategia de test

- `commonTest/domain/usecase/FeedbackTest`: AC2 (9, 10, 2000 y 2001 caracteres tras recortar; sin tipo), AC3 (casilla →
  cinco campos o `null`; recorte a los límites).
- `commonTest/data/repository/FeedbackUpdateTest`: AC4 (`feedback/$key/…` y `feedbackMeta/lastAt` con el mismo
  centinela), AC3 (sin técnicos no hay sus claves), AC8 (todo relativo a `users/{uid}`), D10.
- `commonTest/ui/forms/feedback/FeedbackFormViewModelTest` (fakes de repositorio y `PlatformInfo`): AC2 (inválido no
  llama al repositorio), AC4 (`Sent`), AC5 (fallo → `Error`; el reintento repite la clave), doble toque.
- `commonTest/ui/settings/StoreReviewTest`: AC9 (URIs por plataforma; si la primera lanza, se abre la segunda).
- `ScreenChromeTest`: AC1 (`FeedbackForm` se reconoce, con barra y FAB de guardar).
- androidHostTest, sondeo: `encode` de `firebase-common-internal` sobre `feedbackUpdate` da el centinela `.sv`.
- `functions/` (`npm test`): `feedbackMail` AC6 y AC13 (asunto, cuerpo, `replyTo`, saltos de línea); `handleFeedback`
  AC7 (el 10.º en 24 h envía, el 11.º no) y AC6 (destinatario).
- Reglas: `firebase emulators:exec --only database --project demo-municion "npm --prefix functions run test:rules"`.
  Primero, en verde con las reglas de hoy: AC12/R1 (escrituras propias en `db/*` y `_meta`, ajenas no, `cupo` 0
  rechazado). Después AC7 (cada rechazo; `lastAt` sembrado sin reglas para los 60 s) y AC4 (envío válido).
- En converge, leyendo: AC10, AC11 y AC8 (extensión `delete-user-data` con `users/{UID}`, comprobada el 2026-12-09).
- Dispositivo, no aprobado: envío real en Android e iOS con el correo recibido (AC6), «Valorar» (AC9), lector de pantalla.
- Checks: los cinco rápidos de los guardarraíles con `gradle-signal.sh` (ambos targets) y `npm --prefix functions run build`.

## Riesgos

- R1 rechaza escrituras de clientes antiguos fuera de `db/` → inventario con `git grep` en `v3.3.0` y anteriores antes
  de tocar las reglas; si aparece otra ruta, recibe su `.write` y se para en un gate de `change`.
- La app sale antes que reglas y función → mensajes sin validar ni correo; D12 y la lista del PR fijan el orden.
- Escritura retenida sin conexión (D9) → puede llegar tras un error visible, sin duplicados; en iOS sin verificar.
- La contraseña de aplicación exige verificación en dos pasos en Workspace → paso del propietario; sin ella no hay correo.
- App Check sin imponer → un script con token válido escribe como el cliente; R1, D2 y D3 lo acotan.
