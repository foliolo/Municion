# Journal — Sugerencias desde la app y valorar la app

Log de solo-añadir de esta feature. Nada aquí es normativo: lo son el spec, el plan y las tareas. Aquí
vive todo lo que si no los inflaría, para que sigan siendo baratos de releer. Los agentes lo leen por
secciones, nunca entero.

Añade las entradas al final de su sección. Nunca reescribas ni borres una anterior: táchala si resultó
ser incorrecta y di por qué.

## Descubrimiento

### 2026-12-10 — define

Fuente normativa: issue #75 (AC1–AC11) más las decisiones del propietario del 2026-12-10 (SMTP de Workspace, registro
del dominio en Apple, retención, enlaces de tienda, `PlatformInfo`, despliegues y dispositivo fuera del alcance de los
agentes, trigger de 2.ª gen, límite de 1/min, sin cola sin conexión). El spec añade AC12 (sync sin cambios, por R1) y
AC13 (cuenta anónima).

#### Ficheros y puntos de inserción

- `ui/settings/AccountSettingsScreen.kt`: `AccountSettingsContent` 103-191 (recibe `navController`; `LocalUriHandler`
  116; `onPrivacyPolicy` 178-184 captura `IllegalArgumentException`); `SettingsScreenContent` 193-272 con ProfileHeader,
  Premium, Privacidad y Cuenta (11 parámetros); `PRIVACY_POLICY_URL` 274; `SettingsSection` 370-386; `SettingsRow`
  388-410 (icono con `contentDescription = null`, la etiqueta la da el texto); previews 502-595. Comentario 437-438:
  `TextFieldState` porque `value`/`onValueChange` desordenaba el texto en iOS.
- `ui/viewmodel/AccountSettingsViewModel.kt`: mensajes como `StringResource` (`purchaseMessage`, `deleteMessage`) que la
  pantalla resuelve con `getString` → patrón de D7. `AccountInfo.email` es `null` en anónimos.
- `ui/navigation/NavRoutes.kt`: `Route`, `RouteClass`, `screenRoutes` 74-87. `MunicionNavHost.kt`: formularios 67-102.
- `ui/main/ScreenChrome.kt`: `formScreens` 30; `chromeFor` da barra y FAB (si hay `hasSaveCallback`) a todo lo que no es
  auth ni lista → `FeedbackForm` no necesita rama nueva. `MunicionTopBar.kt`: `isFormScreen` 71, `getFormTitle` 159-167.
  `MunicionFAB.kt`: `SaveFAB` con `cd_save` 63-68. `MainScreen.kt`: `formSaveCallback` 70, `onFormSaved` 197-201
  (`popBackStack` y snackbar en el scope de `MainScreen`, que sobrevive al formulario).
- La guardia `ScreenRoutesTest` de PR-B (D11 de barra-sync-y-navegacion) aún no está en esta rama; `ScreenChromeTest`
  80-95 monta su propia lista de 11 rutas, así que añadir `FeedbackForm` no lo rompe.
- Formularios: `ui/forms/tirada/TiradaFormScreen.kt` 32-62 (`DisposableEffect` + `LaunchedEffect`);
  `TiradaFormViewModel.kt` con textos literales; `ui/forms/FormUiState.kt` lleva `String`.
- DI: `di/Modules.kt` (`dataModule` 67-111, `presentationModule` 122-137); `expect val platformModule`
  (`di/PlatformModule.kt`), actuals en `PlatformModule.android.kt` (usa `androidContext()`) y `PlatformModule.ios.kt`.
  Patrón de port de plataforma: `platform/CalendarManager.kt` con `AndroidCalendarManager`/`IosCalendarManager`.
- `Platform.kt` + `Platform.android.kt` + `Platform.ios.kt`: plantilla; `getPlatform()` sin llamadores (grep en `.kt` y
  `.swift`).
- `firebase/CurrentUserIdProvider.kt` (fun interface); `commonTest/fakes/FakeCrashReporter.kt`.
- `data/sync/MunicionRtdbDatasource.kt`: la única escritura del cliente 4.x es
  `users/$uid/db/{licencias,guias,compras,tiradas}/{syncId}` con `setValue`. Nada escribe `_meta` en 4.x. Sin
  `setPersistenceEnabled` en el código.
- `shared/build.gradle.kts:151`: `androidx.core.ktx` en androidMain → `PackageInfoCompat.getLongVersionCode`.
- Textos: `composeResources/values/strings.xml` = español (por defecto), `values-en/strings.xml` = inglés;
  `settings_section_*` en 328-330 (es) y 316-318 (en).
- `firebase.json`: solo `database` y `storage`; sin `.firebaserc` (siempre `--project municion-95caa`). Instancia RTDB
  por defecto `municion-95caa` en us-central1.
- `docs/privacy_policy.md`: es §2 a–g, §3 encargados (l. 45), §5 conservación (l. 57); en §3 (l. 130), §5 (l. 142).
- `.github/workflows/build.yml`: jobs `ktlint`, `android`, `ios`; ninguno de Node.

#### Reglas: herencia y rutas de escritura

- Hoy `users/$uid` tiene `.read` y `.write` (`database.rules.json:11-12`). En RTDB un permiso concedido en un padre no
  lo revoca ningún hijo, y `.validate` no se evalúa en borrados: con ese `.write`, el cliente podría editar o borrar
  `feedback` y borrar `feedbackMeta/lastAt` para saltarse el límite. De ahí R1.
- Escrituras bajo `users/$uid`: 4.x solo `db/…`; 3.3 `db/…` y `db/_meta/format_version` (`SYNC_REDESIGN.md` §4.7);
  3.2.x y anteriores sin verificar. `internal-docs/firebase_rules_deploy.md` dice que las reglas phase-1 no rompen a los
  escritores 3.2.x y solo definen hijos de `db`, lo que apunta a `db/…`, pero hay que comprobarlo con git (`v3.3.0` y
  tags anteriores) antes de tocar las reglas.
- La extensión `delete-user-data` y la función usan Admin SDK: las reglas no les afectan.
- Una actualización multiruta se valida sobre el estado final: en `feedback/$id`, `newData` ya ve el `lastAt` nuevo. Las
  claves hoja (`feedback/$key/type`…) pasan por el `.write` de `$id`, cuyo `data` aún no existe.
- Un `lastAt` suelto, sin mensaje, se permite: solo bloquea al propio usuario un minuto.
- Forma propuesta para implement:

```json
"users": { "$uid": {
  ".read": "auth != null && auth.uid === $uid",
  "db": { ".write": "auth != null && auth.uid === $uid", "…": "validaciones actuales sin cambios" },
  "feedback": {
    ".indexOn": ["createdAt"],
    "$id": {
      ".write": "auth != null && auth.uid === $uid && !data.exists() && newData.exists()",
      ".validate": "newData.hasChildren(['type','message','createdAt','locale']) && newData.parent().parent().child('feedbackMeta/lastAt').val() === now",
      "type":      { ".validate": "newData.isString() && (newData.val() === 'suggestion' || newData.val() === 'bug' || newData.val() === 'other')" },
      "message":   { ".validate": "newData.isString() && newData.val().length >= 10 && newData.val().length <= 2000" },
      "createdAt": { ".validate": "newData.val() === now" },
      "platform":  { ".validate": "newData.isString() && (newData.val() === 'android' || newData.val() === 'ios')" },
      "appVersion|appBuild|osVersion|deviceModel|locale": "isString y longitud 1–64, cada uno por separado",
      "$other":    { ".validate": false }
    }
  },
  "feedbackMeta": { "lastAt": {
    ".write": "auth != null && auth.uid === $uid && newData.exists()",
    ".validate": "newData.val() === now && (!data.exists() || data.val() < now - 60000)"
  } }
} }
```

- Tests del emulador: el `now` es real, así que los 60 s se prueban sembrando `lastAt` con
  `withSecurityRulesDisabled` (hace 61 s → se permite; hace 10 s → se rechaza).

#### GitLive 2.4.0 (fuentes del tag v2.4.0 en GitHub)

- `DatabaseReference.updateChildren(update: Map<String, Any?>, buildSettings)`, `push()`, `key` y
  `ServerValue.TIMESTAMP` (`@Serializable(with = ServerValueSerializer)`) existen. El README codifica mapas con valores
  mixtos; un `ServerValue` dentro del mapa no está comprobado → sondeo en androidHostTest.
- Android `setValueEncoded`/`updateEncodedChildren`: `if (persistenceEnabled) await() else awaitWhileOnline(database)`.
  `awaitWhileOnline` compite la tarea con `.info/connected` (debounce 2 s) y lanza `DatabaseException` si sigue sin red;
  la escritura nativa queda en la cola del SDK y sale al reconectar si el proceso vive. La fuente de iOS dio 404: se
  asume igual. Es lo que retiene GitLive en 2.4.0 (`gradle/libs.versions.toml:53-56`).
- El SDK cierra la conexión ociosa y `.info/connected` es local: como comprobación previa daría «sin red» en falso (D9).
- engram #594: en iOS un `Boolean` se guarda como 0/1 → solo cadenas (D10). engram #605: `FirebaseDatabase` no se puede
  construir en tests → el ViewModel depende del port `FeedbackRepository`.

#### Función y correo

- Cloud Run functions: `nodejs20` deprecado el 2026-04-30 y retirado el 2026-10-30; `nodejs22` hasta 2027-04-30;
  `nodejs24` (2.ª gen) hasta 2028-04-30 → `engines.node "24"`. Local: Node 20.19.5, firebase-tools 15.18.0, Java 21.
- Docs de triggers de RTDB: la región de la función debe coincidir con la de la instancia → `us-central1`.
- `functions/`: `package.json` (`firebase-admin`, `firebase-functions`, `nodemailer`; dev `typescript`, `vitest`,
  `@firebase/rules-unit-testing`, `firebase`, `@types/nodemailer`; versiones a comprobar en npm al implementar),
  `tsconfig.json`, `.gitignore` (`lib/`, `node_modules/`), `src/{index,handleFeedback,feedbackMail}.ts`,
  `test/{feedbackMail,handleFeedback}.test.ts`, `test/rules/database.rules.test.ts` (lee `../database.rules.json`).
- Correo: From `"Tu Armería" <SMTP_USER>`, To `admin@apptolast.com`, Reply-To del usuario si existe. Asunto
  `[Tu Armería] {Sugerencia|Error|Otro}` y, con datos técnicos, ` · {appVersion} ({Android|iOS})`. Cuerpo: tipo, fecha
  en Europe/Madrid, uid, correo o «sin correo (cuenta anónima)», idioma, mensaje, datos técnicos o «no incluidos», id.
- Tope: `ref("users/{uid}/feedback").orderByChild("createdAt").startAt(createdAt - 86_400_000)` → `numChildren()`;
  envía si es 10 o menos. Reintentos desactivados: el mensaje se queda en RTDB y el error en el log.
- Workspace: la contraseña de aplicación exige verificación en dos pasos en esa cuenta; el límite diario de envío queda
  muy por encima del volumen esperado.

#### Enlaces de tienda (D5)

- Android, en orden: `market://details?id=al.ahgitdevelopment.municion`, luego
  `https://play.google.com/store/apps/details?id=al.ahgitdevelopment.municion`. En Android, `LocalUriHandler.openUri`
  convierte `ActivityNotFoundException` en `IllegalArgumentException` (la captura ya existente de la política de
  privacidad se apoya en eso); `startActivity` no necesita `<queries>`.
- iOS: `https://apps.apple.com/app/id6778791673?action=write-review` (siempre abre App Store o Safari).
- Sin Play In-App Review ni `SKStoreReviewController` desde un botón: ambas tiendas piden no hacerlo.

#### Pasos del propietario (lista del PR)

1. `firebase functions:secrets:set SMTP_USER` y `SMTP_PASSWORD` con `--project municion-95caa`.
2. Copia de las reglas desplegadas (`firebase database:get /.settings/rules --project municion-95caa`); desplegar
   reglas y función; publicar la app después.
3. Apple Developer → Sign in with Apple for Email Communication: registrar `admin@apptolast.com` o el dominio.
4. Etiquetas de privacidad de App Store Connect y seguridad de los datos de Play Console (mensajes de soporte,
   diagnóstico).
5. Envío real en Android e iOS y correo recibido (AC6, AC9): requiere su aprobación para el dispositivo.

#### ADR 0005 (esquema para implement)

Contexto: sin canal de contacto y repositorio público. Decisión: mensajes en `users/{uid}/feedback` (create-only) y
función de 2.ª gen con SMTP de Workspace (D1–D3, R1). Alternativas: `mailto:` desde el cliente (depende de una app de
correo y no deja registro), servicio transaccional, Firestore, contador para el tope. Consecuencias: cambia el modelo de
permisos bajo `users/$uid`; retención (Q3); pasos manuales; primer backend de servidor del proyecto.

## Hallazgos

### <YYYY-MM-DD> — <título corto>

<Una medición base, un comportamiento sorprendente, un sondeo de un endpoint, un enfoque descartado y
el motivo.>

### 2026-12-10 — tasks

- La rama está rebasada sobre la final de PR-B (`fix/ui-sync-y-navegacion`): `androidHostTest/.../ScreenRoutesTest`
  ya existe y falla si `FeedbackForm` no entra en `screenRoutes` (T23). Supera lo que dice el descubrimiento (l. 33-34).
- `ScreenChromeTest` fija `everyScreen.size == 11` en su propia lista: AC1 va en un test nuevo (T15), sin tocar ese.
- No hay tag `v3.3.0`: la release 3.3.0 es el commit `fffab61` (inventario de T4).
- `firebase-common-internal` ya está en `androidHostTest` (`shared/build.gradle.kts:145`): el sondeo T2 no añade dependencias.

### 2026-12-10 — implement: Node 24 y sondeo de `ServerValue`

- Node: `firebase-admin` 14 pide Node ≥22, `vitest` 5 ≥22.12 y `@firebase/rules-unit-testing` 6 ≥24.12, así que todo
  `functions/` se instala y ejecuta con `nvm exec 24 …` (v24.12.0, ya instalada; el alias `default` sigue en 20).
  Versiones de npm el 2026-12-10: firebase-admin 14.6.0, firebase-functions 7.4.0, nodemailer 10.6.6, typescript 7.0.2,
  vitest 5.1.2, rules-unit-testing 6.0.0, firebase 13.5.0, @types/node 24.19.5, @types/nodemailer 8.0.2.
- T2: `encodeAsObject(mapOf(…, "feedback/k1/createdAt" to ServerValue.TIMESTAMP)).android` da
  `{".sv": "timestamp"}` en el host Android (`FeedbackEncodingTest`): `FirebaseMapSerializer` elige el serializador de
  cada valor y `ServerValueSerializer` entrega el valor nativo. En iOS no hay sondeo posible (los tests de iOS no enlazan):
  el mismo código común codifica con el serializador de la clase; queda en riesgo hasta el envío real.

### 2026-12-10 — T4: inventario de escrituras a RTDB en 1.x–3.x (para en gate de `change`)

`git grep` de `setValue|updateChildren|removeValue|runTransaction` y de rutas `.child("…")` en `fffab61` (3.3.0,
2026-05-13), `v3.2.3`, `v3.2.1`, `v3.1.0-old`, `v2.0.0/2.0.1/2.0.4-old` y `1.1.0`:

- `db/…`: todas las versiones (colecciones enteras con `setValue` en ≤3.2.1, por entidad en 3.3) y
  `db/_meta/format_version` (3.2.3 y 3.3.0, `FirebaseFormatMigrator`). R1 las conserva.
- **Fuera de `db/` en 3.x**: `users/{uid}/settings/ads_removed = true` en 3.2.1, 3.2.3 y 3.3.0
  (`BillingRepository.savePurchaseToRoom`, tras comprar «quitar anuncios»; `syncAdsStatus` lo lee al sincronizar).
  Escritura sin esperar resultado: si la regla la rechaza solo se registra en el log y la compra sigue en Room y en Play;
  se pierde el reflejo entre dispositivos 3.x. 4.x no lo lee (RevenueCat).
- Fuera de `db/` en 2.x (≤ 2024-02) y 1.1.0 (2017): campos de perfil directamente bajo `users/{uid}` y
  `settings/ads` (1.1.0). Detalle y valoración en el chat con el propietario, no aquí.
- Con R1 tal cual, todas las anteriores fuera de `db/` pasarían a rechazarse. Según T4 y el riesgo del plan, se para en
  un gate de `change` antes de T5/T6; las reglas no se han tocado.

### 2026-12-10 — implement: cierre

- Errores del formulario: `FeedbackFormState.errors` lleva los errores del dominio (`FeedbackErrors`) y
  `FeedbackFormContent` los traduce con `stringResource`, porque los textos llevan los límites 10/2000 como argumento;
  el fallo de envío sí es `FeedbackUiState.Error(StringResource)` (D7).
- Un valor técnico o un idioma en blanco se envía como `unknown` (`feedbackField`): las reglas exigen 1–64 caracteres y
  un envío así fallaría siempre.
- El FAB compartido muestra «Enviar mensaje» (icono de enviar, `cd_send_feedback`) en `FeedbackForm`, no «Guardar».
- En el simulador de iOS `uname` da `arm64`; en un iPhone da el identificador (`iPhone16,1`). Sin comprobar en
  dispositivo.
- Reglas en local: `nvm exec 24 node <firebase de Node 20> emulators:exec --only database --project demo-municion
  "npm --prefix functions run test:rules"`. El CLI avisa de credenciales caducadas al arrancar; con el proyecto demo no
  se usa ninguna. En CI va con `npx firebase-tools@15.18.0`.
- `AnnualQuotaTest` (`cupo-anual-y-orden AC3 the mirror does not change the effective spent ammunition`) falló una vez
  y pasó en las demás ejecuciones: compara dos `Guia` cuyo `updatedAt` sale del reloj con 1 ms de diferencia. Es
  anterior a esta feature y no se ha tocado; queda para quien mantenga ese spec.
- Checks finales: ktlint, 29 clases de `testAndroidHostTest`, `compileAndroidMain`, `compileKotlinIosSimulatorArm64` y
  `assembleDebug` (con `--rerun-tasks`) en verde; `functions`: `npm ci`, 15 tests unitarios, `npm run build` y 54
  tests de reglas en el emulador, en verde.

### 2026-12-10 — implement: huecos de converge (T39–T40 y menores)

- T39: `FeedbackRepository.isStored(uid, key)`. Tras un envío fallido, si `feedback/{key}` ya está en el servidor, el
  formulario termina en `Sent` sin registrar error. En RTDB solo se lee con `.info/connected` a `true` y con 5 s de
  límite: sin conexión, la caché local guarda la propia escritura fallida y la daría por guardada (AC5 pide error).
  Cualquier fallo o espera cuenta como «no guardado». Sin comprobar en dispositivo.
- T40: `functions/.gitignore` ignora `.secret.local` y `*.local`. El test de rutas de clientes antiguos fuera de `db/`
  usa rutas genéricas; la regla rechaza cualquier ruta fuera de las ramas permitidas, así que prueban lo mismo.
- Menores: el tope diario cuenta hasta el `createdAt` del propio mensaje (`countBetween`, `endAt`), para que un
  disparador retrasado no cuente los posteriores; `feedback_send_error` nombra las dos causas (conexión o haber enviado
  otro hace menos de un minuto); el título «Tipo de mensaje» es un encabezado y deja de repetirse como descripción del
  grupo.
- Checks: ktlint, 190 tests de host, `compileAndroidMain`, `compileKotlinIosSimulatorArm64 --rerun` y `assembleDebug`
  en verde; `functions`: `npm ci`, 15 tests y build en verde; reglas en el emulador (`demo-municion`): 54 en verde.

## Deuda de diseño

### 2026-12-10 — `FormUiState` lleva texto literal

`ui/forms/FormUiState.kt` transporta `String` y los cuatro formularios escriben mensajes en español en el ViewModel. El
formulario de sugerencias usa su propio estado con `StringResource` (D7). Disparador: #64 (externalizar textos); entonces
`FormUiState` puede pasar a `StringResource` y absorber `FeedbackUiState`.

### 2026-12-10 — Una ruta de formulario nueva toca cuatro sitios

`screenRoutes` (`NavRoutes.kt`), `formScreens` (`ScreenChrome.kt`), `getFormTitle` (`MunicionTopBar.kt`) y el
`composable` del NavHost. Esperó porque es el diseño recién aprobado de PR-B. Disparador: la próxima ruta de formulario;
candidato a derivar clase de pantalla y título de la propia ruta.

### 2026-12-10 — `SettingsScreenContent` llega a 13 parámetros

Dos lambdas más (`onSendFeedback`, `onRateApp`). Disparador: la próxima fila de Ajustes; agrupar las acciones en un
objeto.

## Cambios tras la aprobación

### <YYYY-MM-DD> — <qué cambió>

<Lo escribe el paso `change`: qué se movió, por qué y qué documentos se actualizaron.>

### 2026-12-10 — R1 conserva `settings/ads_removed` (gate de T4)

- Qué: decisión del propietario (transmitida por el orquestador) tras el inventario de T4. Opción A:
  `users/$uid/settings/ads_removed` recibe un `.write` propio de dueño con `.validate` `newData.isBoolean()`; como hoy,
  el borrado sigue permitido (`.validate` no se evalúa al borrar). Las rutas de 1.x/2.x fuera de `db/` dejan de
  aceptarse con R1.
- Por qué: 3.2.1–3.3.0 escriben ese indicador tras la compra y lo leen al sincronizar; 1.x/2.x no se siguen soportando.
- Documentos: plan (Reglas y R1), tasks (T4, T5, T6). T5 cubre `ads_removed` con las reglas de hoy; T6 añade un test que
  rechaza las rutas de 1.x/2.x. No es un cambio material: el spec no se mueve.

### 2026-12-10 — `feedbackMeta/lastId`: un mensaje por escritura (T27)

- Qué: la actualización del cliente añade `feedbackMeta/lastId = {key}`; el `.validate` de `feedback/$id` exige
  `lastId === $id`, y `lastId` solo se escribe como cadena junto a un `lastAt === now`.
- Por qué: con la forma del descubrimiento, dos mensajes en la misma actualización compartían el `lastAt` nuevo y
  pasaban los dos (test de T19 en rojo con esas reglas), contra AC7 («dos en menos de un minuto»). Las reglas de RTDB no
  cuentan hijos; nombrar el mensaje en `lastId` deja pasar uno solo por escritura.
- Documentos: plan (Reglas y D3); tests en `FeedbackUpdateTest` y `database.rules.test.ts`. No material: el spec y los
  AC no cambian; el campo es una cadena (D10) y se borra con la cuenta (AC8).

## Hallazgos de converge

### <YYYY-MM-DD>

<Lo escribe el paso `converge`: qué criterios se verificaron y contra qué ficheros, qué dijeron los
checks y qué huecos se añadieron a `tasks.md`.>

### 2026-12-10 — converge: dos huecos, T39–T40

Diff revisado: `git diff fix/ui-sync-y-navegacion...HEAD` (27 commits, 56 ficheros). Rutas Kotlin relativas a
`shared/src/commonMain/kotlin/al/ahgitdevelopment/municion/`. Todos los AC tienen al menos un test que los cita, salvo
AC10 y AC11, que se verifican leyendo, y la parte real de AC6 y AC9 (despliegue y dispositivo).

Criterios contra el código y los tests:
- AC1: sección en `ui/settings/AccountSettingsScreen.kt:264-277`, entre Privacidad (`:248`) y Cuenta (`:279`);
  acciones en `:193-194`. Ruta: `ui/navigation/NavRoutes.kt:72,91`, `formScreens` en `ui/main/ScreenChrome.kt`,
  `getFormTitle` en `ui/components/MunicionTopBar.kt`, `ui/navigation/MunicionNavHost.kt:104`. Tests: `ScreenChromeTest`
  (AC1) y `ScreenRoutesTest`.
- AC2: `domain/usecase/Feedback.kt:56-70` (recorta; 10–2000); contador y errores traducidos en
  `ui/forms/feedback/FeedbackFormContent.kt:110-176`. Tests: `FeedbackTest` (5) y `FeedbackFormViewModelTest` (2).
- AC3: `Feedback.kt:73-90`, `ui/forms/feedback/FeedbackFormViewModel.kt:81`; la casilla enseña los cinco valores
  (`FeedbackFormContent.kt:179-211`) y `data/repository/RtdbFeedbackRepository.kt:54-60` solo los escribe con ella.
  Tests: `FeedbackTest`, `FeedbackUpdateTest`, `FeedbackFormViewModelTest` y reglas con y sin técnicos.
- AC4: `RtdbFeedbackRepository.kt:28,43-64` (una `updateChildren`, el mismo centinela en `createdAt` y `lastAt`);
  `ui/forms/feedback/FeedbackFormScreen.kt:42` → `ui/main/MainScreen.kt:196-199` (vuelve y muestra las gracias). Tests:
  `FeedbackUpdateTest`, `FeedbackEncodingTest` (androidHostTest), `FeedbackFormViewModelTest` y reglas «sending feedback».
- AC5: `FeedbackFormViewModel.kt:64-101` (doble toque, clave del primer intento en `:76`, fallo → `Error`); el texto
  vive en `TextFieldState` (`FeedbackFormScreen.kt:26`) y el error solo abre un snackbar (`:43-46`). Tests:
  `FeedbackFormViewModelTest` (6). Hueco 1 → T39.
- AC6, AC13: `functions/src/feedbackMail.ts:38-72`, `functions/src/handleFeedback.ts:36-55` y `functions/src/index.ts:21-50`
  (`onValueCreated` en `us-central1`, secretos por `defineSecret`, `retry: false`, `Reply-To` del Admin SDK de Auth; sin
  correo, sin `Reply-To` y avisado en el cuerpo). Tests: `feedbackMail.test.ts` (9) y `handleFeedback.test.ts` (6).
  «En menos de un minuto» y el correo real: no comprobados (sin desplegar).
- AC7: `database.rules.json:67-95`; tope en `handleFeedback.ts:39-43` (`count > 10` con el mensaje nuevo incluido: el
  10.º envía, el 11.º no). Tests: 31 de reglas (30 de «rejected feedback» y el del minuto) y los de `handleFeedback`.
- AC8: todo bajo `users/{uid}` (`FeedbackUpdateTest` AC8). Borrar la cuenta solo borra el usuario de Auth
  (`auth/FirebaseAuthRepository.kt:86-89`, `domain/usecase/DeleteAccountUseCase.kt:14-20`); la extensión
  `delete-user-data` (Admin SDK, no pasa por las reglas) borra `users/{UID}`. Ningún cliente borra `users/{uid}`, así
  que R1 no rompe el borrado. La configuración de la extensión no está en el repo: no se ha releído (comprobada el
  2026-12-09).
- AC9: `ui/settings/StoreReview.kt:13-38`, `AccountSettingsScreen.kt:194`, `AccountSettingsViewModel` con
  `PlatformInfo`. Tests: `StoreReviewTest` (5).
- AC10: las claves nuevas están en `values/` (español) y `values-en/` (inglés); `cd_send_feedback` en el FAB
  (`ui/components/MunicionFAB.kt:54-55`), `cd_feedback_counter`, casilla `toggleable` con rol; previews vacío, con
  errores y enviando (`FeedbackFormContent.kt:240-294`) y la sección en las dos previews de Ajustes.
- AC11: `docs/privacy_policy.md` es/en: §2 h), §3 (Cloud Functions y Google Workspace como encargados) y §5 (en la
  cuenta mientras exista; el correo, 24 meses como máximo). Etiquetas de las tiendas: paso 8 de
  `internal-docs/firebase_rules_deploy.md`, para el cuerpo del PR.
- AC12, R1: `database.rules.json:13-14` (`.write` en `db`) y `:60-65` (`settings/ads_removed`); el `.read` de
  `users/$uid` sigue igual (`:11`). Escrituras de 4.x: solo `data/sync/MunicionRtdbDatasource.kt:31-60`
  (`users/$uid/db/…`) y la del formulario. Nuevo `git grep` en `v3.2.1`, `v3.2.3` y `fffab61`: `db/…`,
  `db/_meta/format_version` y `settings/ads_removed`, como el inventario de T4. Tests: 20 de regresión y de R1.
- R2: `platform/PlatformInfo.kt`; `AndroidPlatformInfo` (`PackageInfoCompat.getLongVersionCode`, `PackageInfoFlags`
  desde API 33) e `IosPlatformInfo` (`NSBundle`, `UIDevice`, `uname`), cada uno en su `platformModule`; `Platform.kt` y
  sus actuals, fuera.

Checks: `gradle-signal.sh :shared:ktlintCheck :shared:testAndroidHostTest :shared:compileAndroidMain
:androidApp:assembleDebug` ✅ (188 tests, 0 fallos; `FeedbackTest` 10, `FeedbackUpdateTest` 6,
`FeedbackFormViewModelTest` 11, `StoreReviewTest` 5, `ScreenChromeTest` 11, `ScreenRoutesTest` 1,
`FeedbackEncodingTest` 1) · `:shared:compileKotlinIosSimulatorArm64 --rerun` ✅ (6 avisos anteriores, ninguno en
ficheros nuevos) · `functions` con `nvm exec 24`: `npm ci` (0 vulnerabilidades), `npm test` (15) y `npm run build` ✅ ·
reglas en el emulador con `--project demo-municion` ✅ (54) · `spec-lint` ✅.

Revisión de diseño: sin `runBlocking`/`GlobalScope`, sin colores ni tipografía fijos, sin `shortcut:` ni código
generado tocado; ningún test borrado ni debilitado (`ScreenChromeTest` solo gana uno). Sin secretos en el repo; la
función solo registra uid, id, recuento y error, nunca el texto ni el correo del usuario. `MunicionFAB` distingue
`FeedbackForm` para el icono de enviar: un sitio más de la deuda «una ruta de formulario nueva toca cuatro sitios».

Hallazgos (numeración del informe):
1. T39 (AC5). Si un envío «falla» pero el SDK lo entrega después (vuelve la red, o la reconexión tarda más de los ~2 s
   de GitLive), cada reintento con la misma clave choca con «solo crear» y el formulario repite «No se pudo enviar…
   Comprueba la conexión» sin salida, aunque el mensaje y el correo ya llegaron. Arreglo: tras un fallo, comprobar si
   `feedback/{key}` existe y terminar en `Sent`.
2. T40 (repositorio público). `functions/.gitignore` no ignora `.secret.local`, donde el emulador de Functions lee los
   secretos (la contraseña de aplicación). Y el test de rutas 1.x/2.x de `database.rules.test.ts` usa nombres de campo
   antiguos que conviene no destacar; mejor rutas genéricas (detalle en el chat con el propietario).
3. Estaría bien: `functions/src/index.ts:40` cuenta sin `endAt(createdAt)`; un disparador retrasado contaría mensajes
   posteriores al suyo.
4. Estaría bien: `feedback_send_error` solo habla de la conexión; un segundo mensaje antes de un minuto lo rechaza el
   servidor y el texto despista.
5. Estaría bien: `FeedbackFormContent.kt:122-125` pone en el grupo el mismo «Tipo de mensaje» que el título visible;
   probable doble lectura con el lector de pantalla (sin comprobar).

Movido desde `tasks.md`, porque es narrativa y no tareas: «No comprobado (pasos del propietario, no son tareas):
desplegar reglas y función · secretos en Secret Manager · relay de correo de Apple · etiquetas de privacidad de las
tiendas · envío real en Android e iOS con correo recibido (AC6, AC9) · lector de pantalla.» A eso se suma la
codificación de `ServerValue.TIMESTAMP` en iOS, que solo prueba un envío real.

Estado: `tasks.md` pasa a `en-curso` hasta cerrar T39–T40; spec y plan siguen en `implementado`.

## Excepciones

### 2026-12-10 — define

- Dispositivo no aprobado (decisión del propietario): envío real en Android e iOS con el correo recibido (AC6),
  «Valorar la app» en ambas tiendas (AC9) y lector de pantalla (AC10). Lo desbloquea su aprobación para cada ejecución
  (skill `verify-on-device`).
- Despliegues fuera del alcance de los agentes: reglas, secretos y función los hace el propietario (D12). Hasta entonces,
  AC6 y AC7 en producción quedan No comprobados; los cubren los tests locales y el emulador `demo-municion`.
