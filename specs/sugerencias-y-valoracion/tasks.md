# Tareas — Sugerencias desde la app y valorar la app

- Spec: `specs/sugerencias-y-valoracion/spec.md` · Plan: `specs/sugerencias-y-valoracion/plan.md` · Log: `specs/sugerencias-y-valoracion/journal.md`
- Estado: `implementado` (gates de define y tasks preaprobados por el propietario el 2026-12-10; transmitido por el orquestador; converge añadió T39–T40)

Kotlin: tests en `commonTest`, código en `commonMain` salvo que se diga; rutas relativas a `al/ahgitdevelopment/municion/`.
Tests con `sugerencias-y-valoracion AC#` en el nombre, también en vitest. Gradle con `./scripts/sdd/gradle-signal.sh`.
Reglas solo en el emulador: `firebase emulators:exec --only database --project demo-municion`, nunca `municion-95caa`.

## Fase 1 — Preparación
- [x] T1 `functions/`: `package.json` (`engines.node` 24, versiones comprobadas en npm; `build`, `test` sin reglas, `test:rules`), lockfile, `tsconfig.json`, `.gitignore`, vitest (D11); `firebase.json` con `emulators.database`, conserva `database` y `storage`
- [x] T2 Sondeo en `androidHostTest`: un mapa con una cadena y `ServerValue.TIMESTAMP`, codificado como lo hace `updateChildren` de GitLive 2.4.0, da `{".sv":"timestamp"}`; resultado en el journal; si no, para y `change` → AC4
- [x] T3 Strings en `composeResources/values/` (español) y `values-en/` (inglés): sección, filas, título, tipos, campo, contador `%1$d/%2$d`, casilla, errores, fallo de envío, gracias y `cd_*` (D14) → AC10

## Fase 2 — Refactor preparatorio (R1, R2; cada uno en su commit)
- [x] T4 Inventario de solo lectura con `git grep` de las escrituras a RTDB en `fffab61` (3.3.0, sin tag `v3.3.0`) y tags 3.x anteriores; resultado en el journal; `settings/ads_removed` (3.x) recibe su `.write`; 1.x/2.x fuera de `db/` no (change 2026-12-10) → R1
- [x] T5 `functions/test/rules/database.rules.test.ts` (lee `../database.rules.json`), verde con las reglas de hoy: propias en `db/{licencias,guias,compras,tiradas}/{k}`, `db/_meta/format_version` y `settings/ads_removed` booleano sí; ajenas no; leer lo ajeno no; `cupo` 0 no → AC12, R1
- [x] T6 `database.rules.json`: el `.write` de `users/$uid` baja a `db` con las validaciones intactas; T5 verde; tests nuevos: escritura propia fuera de `db` y rutas 1.x/2.x rechazadas; commit `refactor(rules)` → R1, AC12
- [x] T7 `platform/PlatformInfo.kt` (`PlatformInfo`, `DeviceInfo`, `AppPlatform`); `AndroidPlatformInfo(context)` en `androidMain` e `IosPlatformInfo` (`NSBundle`, `UIDevice`, `uname`, D6) en `iosMain`, cada uno en su `platformModule` → R2, AC3
- [x] T8 Fuera `Platform.kt` y sus dos actuals (sin llamadores: sin test de caracterización); verdes `:shared:compileAndroidMain` y `:shared:compileKotlinIosSimulatorArm64`; commit `refactor(platform)` → R2

## Fase 3 — Tests (rojo)
- [x] T9 `domain/usecase/FeedbackTest`: `validateFeedback` sin tipo y con 9, 10, 2000 y 2001 caracteres tras recortar; `technicalInfoOf` da los cinco valores recortados a los límites de las reglas o `null` → AC2, AC3
- [x] T10 `data/repository/FeedbackUpdateTest`: claves `feedback/{key}/…` y `feedbackMeta/lastAt` relativas a `users/{uid}`; solo cadenas y el mismo centinela en `createdAt` y `lastAt`; sin técnicos, sin sus claves → AC3, AC4, AC8
- [x] T11 `fakes/FakeFeedbackRepository` (claves, llamadas, fallo programable) y `fakes/FakePlatformInfo` → AC4, AC5
- [x] T12 `ui/forms/feedback/FeedbackFormViewModelTest`: inválido no llama al repositorio y deja los errores; `state` enseña los cinco valores; casilla desmarcada envía sin técnicos → AC2, AC3
- [x] T13 `FeedbackFormViewModelTest`: éxito da `Sent`; fallo o sin usuario da `Error`, registrado en `FakeCrashReporter`; el reintento repite la clave; el doble toque envía una vez → AC4, AC5
- [x] T14 `ui/settings/StoreReviewTest`: URIs de D5 por plataforma; si la primera lanza `IllegalArgumentException`, se abre la segunda → AC9
- [x] T15 `ui/main/ScreenChromeTest`, test nuevo sin tocar los demás: `screenOf` reconoce `FeedbackForm` y `chromeFor` le da barra y guardar → AC1
- [x] T16 `functions/test/feedbackMail.test.ts`: asunto con y sin técnicos; cuerpo de AC6 con fecha en Europe/Madrid; `replyTo`; anónimo sin `replyTo` y avisado; cabeceras sin saltos de línea → AC6, AC13
- [x] T17 `functions/test/handleFeedback.test.ts`, dependencias falsas: envía a admin@apptolast.com; el 10.º en 24 h envía y el 11.º no; un fallo de `send` llega a `logger.error` → AC6, AC7
- [x] T18 `database.rules.test.ts`: envío multiruta válido con `serverTimestamp()`, con y sin técnicos → AC3, AC4
- [x] T19 `database.rules.test.ts`: rechaza cuenta ajena, leer lo ajeno, cada campo inválido o extra, editar, borrar, borrar `lastAt` y el segundo envío (`lastAt` sembrado hace 10 s; hace 61 s pasa) → AC7

## Fase 4 — Implementación (verde; `:shared:testAndroidHostTest` tras cada tarea de Kotlin)
- [x] T20 `domain/usecase/Feedback.kt`: tipos, port `FeedbackRepository`, `validateFeedback` y `technicalInfoOf`; T9 verde → AC2, AC3
- [x] T21 `data/repository/RtdbFeedbackRepository.kt`: `feedbackUpdate` (T10 verde), `newKey` con `push().key`, `send` con `updateChildren`; `singleOf … bind` en `dataModule`; el sondeo de T2 pasa a `feedbackUpdate` → AC4, AC5, AC8
- [x] T22 `ui/forms/feedback/FeedbackFormViewModel.kt` y `FeedbackUiState` (D7, D9); `viewModelOf` en `presentationModule`; T12–T13 verdes → AC2, AC3, AC4, AC5
- [x] T23 `FeedbackForm` en `NavRoutes.kt` y `screenRoutes`, `formScreens` y `getFormTitle`; T15 y `ScreenRoutesTest` verdes → AC1
- [x] T24 `FeedbackFormContent.kt` sin estado: segmentado, campo multilínea con contador y error, casilla con los cinco valores, etiquetas de accesibilidad; previews vacío, con errores y enviando → AC2, AC3, AC10
- [x] T25 `FeedbackFormScreen.kt` (patrón de `TiradaFormScreen`, `TextFieldState` con `rememberSaveable`, D8) y `composable<FeedbackForm>` en `MunicionNavHost` con `onFormSaved` → AC4, AC5
- [x] T26 `ui/settings/StoreReview.kt` (T14 verde); `AccountSettingsScreen.kt`: sección `settings_section_help` entre Privacidad y Cuenta, filas a `FeedbackForm` y `openFirstUri`; `AccountSettingsViewModel` con `PlatformInfo`; previews con la sección → AC1, AC9, AC10
- [x] T27 `database.rules.json`: `feedback` y `feedbackMeta/lastAt` con la forma del journal (Reglas: herencia y rutas); T5, T6, T18 y T19 verdes → AC4, AC7, AC12
- [x] T28 `functions/src/feedbackMail.ts` y `handleFeedback.ts`; T16–T17 verdes → AC6, AC7, AC13
- [x] T29 `functions/src/index.ts`: `onValueCreated` en `us-central1`, secretos `SMTP_USER`/`SMTP_PASSWORD`, `maxInstances` bajo, sin reintentos, Admin SDK y `nodemailer` (D1); `functions` en `firebase.json`; `npm run build` verde → AC6, AC13
- [x] T30 `.github/workflows/build.yml`: job `functions` de D13 (Node 24, Java 21, `npm ci`, build, unit y reglas con `--project demo-municion`) → AC7, AC12
- [x] T31 `docs/privacy_policy.md` es/en: §2 mensajes de soporte, §3 Google Workspace como encargado, §5 conservación (Q3) → AC11
- [x] T32 ADR 0005 con `./scripts/sdd/new-adr.sh` (esquema en el journal) y su fila en `docs/decisions/README.md` → R1, AC6, AC7
- [x] T33 `internal-docs/firebase_rules_deploy.md` con el orden de D12; pasos del propietario y etiquetas de App Store y Play listos para el PR → AC11

## Fase 5 — Validación
- [x] T34 `:shared:ktlintFormat`, luego `:shared:ktlintCheck` y `:shared:testAndroidHostTest` en verde
- [x] T35 Compilan `:shared:compileAndroidMain`, `:shared:compileKotlinIosSimulatorArm64` y `:androidApp:assembleDebug`
- [x] T36 `cd functions && npm ci && npm run lint --if-present && npm test`, `npm run build` y las reglas (`… "npm --prefix functions run test:rules"`) en verde
- [x] T37 Mismas claves en `values/` y `values-en/`; `@Preview` en `MunicionTheme` para cada composable sin estado nuevo
- [x] T38 `./scripts/sdd/spec-lint.sh sugerencias-y-valoracion` sin errores ni avisos

## Fase 6 — Huecos de converge (2026-12-10; «No comprobado» pasa al journal)
- [x] T39 Primero `FeedbackFormViewModelTest`: si el envío falla pero `feedback/{key}` ya está en el servidor (`FakeFeedbackRepository`), termina en `Sent`; luego `FeedbackRepository.isStored(uid, key)` (lectura única con tiempo límite) y su uso tras un fallo en `FeedbackFormViewModel` → AC5
- [x] T40 `functions/.gitignore` ignora `.secret.local`; el test de rutas 1.x/2.x de `database.rules.test.ts` usa rutas genéricas (`profile`, `settings/ads`) en vez de los nombres de campo antiguos; reglas en verde → AC6, AC12
