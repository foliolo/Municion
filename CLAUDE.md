# CLAUDE.md

Guía para Claude Code en este repositorio. Lo que se deduce leyendo el código no está aquí; lo que
cuesta descubrir, sí.

## Qué es

**Tu Armería** (nombre en tiendas; el repo y el código se llaman *Munición*): app para titulares de
licencias de armas en España. Gestiona licencias, guías (armas), compras de munición con el cupo
anual legal por arma, y tiradas. Package/bundle `al.ahgitdevelopment.municion` en ambas plataformas.

- **Android**: Google Play. **iOS**: App Store Connect, app id `6778791673`, equipo `3NXH5U7C5A`.
- Versiones ≤ 3.x: app Android nativa (Hilt + Room); queda en el historial hasta `v3.3.0`. **4.x**
  (desde 4.1.0 en `develop` y `master`): reescritura KMP (Android + iOS).
- Firebase: proyecto `municion-95caa` (Auth email/Google/Apple, Realtime Database, Storage,
  Crashlytics, Analytics, FCM, App Check: Play Integrity / App Attest, enforcement desactivado).
- Monetización: AdMob (banner + nativos) con consentimiento UMP; RevenueCat para el IAP
  no consumible `tu_armeria_remove_ads`.

## ⚠️ El repositorio es PÚBLICO

- `docs/` es la web de GitHub Pages (`master:/docs`): solo `index.md` y `privacy_policy.md`
  (más `docs/sdd/` y `docs/decisions/`, que `docs/_config.yml` excluye del sitio).
- La documentación interna va en `internal-docs/` (`SYNC_REDESIGN.md`, `MIGRATION_REPORT.md`,
  runbook de reglas RTDB). **Gitignored**: `internal-docs/appstore/` (credenciales demo de App
  Review), `internal-docs/affected_users.txt` (PII).
- Nunca se commitean: `local.properties`, `keystore.properties`, `androidApp/google-services.json`,
  `iosApp/iosApp/GoogleService-Info.plist`, `iosApp/fastlane/.env`, `.codex/`. En CI llegan como
  secrets de GitHub.

## Arquitectura

- `:shared` — librería KMP con toda la app (UI Compose Multiplatform incluida). Paquetes en
  `shared/src/commonMain/kotlin/al/ahgitdevelopment/municion/`: `ui/` (una carpeta por entidad +
  `navigation/`, `forms/`, `settings/`), `domain/`, `data/` (Room, sync con Firebase,
  repositorios), `di/`, `ads/`, `purchases/`, `auth/`, `firebase/`, `platform/`.
- `:androidApp` — shell Android: `MainActivity`, App Check por build type
  (`src/debug|release/.../AppCheckInstaller.kt`), fastlane.
- `iosApp/` — shell SwiftUI. Dependencias nativas por **SPM** (Firebase, GoogleSignIn,
  GoogleMobileAds, UMP); puentes Swift para anuncios, login social y consentimiento registrados en
  `iOSApp.swift`. El proyecto usa *synchronized folders*: un `.swift` nuevo entra solo en el target.
- **Datos**: Room KMP es la fuente de verdad; Firebase RTDB (GitLive) es copia y sync entre
  dispositivos mediante un outbox. Los ids de sync son deterministas (MD5/UUIDv3 con golden tests).
  Diseño completo en `internal-docs/SYNC_REDESIGN.md`.

## Configuración y secretos

- `local.properties` → `BuildConfig` (plugin gmazzo) en `al.ahgitdevelopment.municion.shared`:
  `ADMOB_*` (por plataforma, sufijos `_ANDROID`/`_IOS`), `REVENUECAT_*`, `GOOGLE_WEB_CLIENT_ID`.
- Firma Android: `keystore.properties` (alias `MunicionReleaseKeystore`).
- iOS: `iosApp/fastlane/.env` (clave API de App Store Connect + `match` con
  `apptolast/ios-certificates`). Versión en `iosApp/Configuration/Config.xcconfig`
  (`MARKETING_VERSION`, `CURRENT_PROJECT_VERSION`).
- `google-services.json`: `firebase apps:sdkconfig ANDROID <appId> --project municion-95caa`.

## Releases

| | Local | CI |
|---|---|---|
| Android | `cd androidApp && bundle exec fastlane android internal version_name:X.Y.Z` → APK firmado a la pista *internal* (borrador) | `deploy-android.yml` |
| iOS | `cd iosApp && bundle exec fastlane ios beta [version_name:X.Y.Z]` → TestFlight | `deploy-ios.yml` |

- **Publicar**: empujar un tag `vX.Y.Z` (solo números; `-rc1` no vale) lanza los dos flujos, que suben el
  APK borrador a *internal* y la build a TestFlight con esa versión. El número (versionCode / build) es
  el último de la tienda + 1.
- **Ensayar antes del tag**: `gh workflow run deploy-android.yml --ref <rama> -f tag=vX.Y.Z` (ídem
  `deploy-ios.yml`). A mano, `dry_run` vale `true` por defecto: compila el código de `--ref`, firma e
  imprime versión y número, sin subir nada. Si GitHub rechaza la rama (puede pasar mientras el flujo no haya corrido nunca),
  ensaya desde `develop` tras el merge.
- **Reintentar una plataforma**: `gh workflow run deploy-ios.yml --ref vX.Y.Z -f tag=vX.Y.Z -f dry_run=false`.
  Una subida real a mano solo se acepta con `--ref` igual al tag; si no, el flujo falla antes de compilar.
- Lanes: `release_from_tag` es ensayo salvo `dry_run:false` o `RELEASE_DRY_RUN=false`; `internal` y `beta`
  suben siempre. fastlane ≥ 2.240.0 (`Gemfile.lock`): las versiones anteriores dan por fallida una subida
  a TestFlight correcta.
- Decisión: `docs/decisions/0007-publicacion-por-tag-con-ensayo-manual.md`.

## Trampas conocidas

- **App Store 5.6**: en un binario de release no puede haber código oculto ni de solo-QA (modos
  demo, lectura de launch arguments o variables de entorno, interruptores en runtime). Gatearlo en
  runtime no basta: si se compila, Apple lo ve. Ya provocó un rechazo 5.6.
- El framework iOS que embebe Xcode se compila con `-PappBuildType=release` en Release (Run Script
  del target). Esa propiedad decide en compilación qué ids de AdMob entran en `BuildConfig`: sin ella
  el binario lleva los ids de test de Google y la app sirve anuncios de test.
- `buildConfig { packageName(...) }` de `:shared` debe ser `al.ahgitdevelopment.municion.shared`:
  si coincide con el namespace de `:androidApp`, `mergeDexRelease` falla (solo en release).
- Simulador iOS: se firma *ad hoc* (`CODE_SIGN_IDENTITY[sdk=iphonesimulator*] = "-"` y
  `DEVELOPMENT_TEAM[sdk=iphonesimulator*]` en los ajustes del target en el pbxproj, que pisan el
  xcconfig). No desactives la firma del simulador: sin entitlements no hay llavero y Firebase Auth
  falla sin mostrar error (17995).
- Navegación en iOS: no compares rutas por `qualifiedName`/strings (falló el FAB de guardar); usa
  el patrón `hasSaveCallback`.

## Glosario

Guía = permiso de un arma concreta · Compra = compra de munición · Licencia = licencia de armas ·
Tirada = competición/sesión de tiro · Cupo = munición anual permitida por arma · Gastado =
munición consumida del cupo · Calibre.

## SDD (sdd-flow)

@.claude/sdd/reglas.md

Specs en `specs/<slug>/`, decisiones en `docs/decisions/`. Scripts en `scripts/sdd/`.

## Guardarraíles KMP (build · test · convenciones)

### Qué es este proyecto

App KMP Android + iOS con toda la lógica y la UI en `:shared`; `:androidApp` e `iosApp/` son
shells. iOS enlaza el SDK nativo de Firebase y el de anuncios por SPM, no por cinterop propio.

### Stack (hechos)

- Módulos: `:shared` (KMP), `:androidApp`, más `iosApp/` (Xcode). Targets de `:shared`: `android`
  (plugin `com.android.kotlin.multiplatform.library`), `iosArm64`, `iosSimulatorArm64`.
- Kotlin `2.5.0`, Compose Multiplatform `1.12.2`, AGP `9.5.3`, Gradle `9.8.2`; Android
  `minSdk 26` / `targetSdk 37`; iOS: deployment target `18.6` (target de Xcode).
- Koin (BOM `4.2.2`) · Navigation Compose MP con rutas `@Serializable` por id (`toRoute`), sin NavTypes propios · Room
  KMP + `sqlite-bundled` · multiplatform-settings · Coil 3 (motor Ktor) · GitLive Firebase ·
  RevenueCat `purchases-kmp` · FileKit (cámara/galería).
- Source set intermedio: `iosMain` (jerarquía por defecto). Sin `mobileMain`.
- Hay versiones retenidas a propósito (CMP, GitLive, AGP/Gradle): el motivo está comentado en
  `gradle/libs.versions.toml`. Léelo antes de subirlas.

### Comandos (usa los reales — nunca inventes uno)

Los agentes ejecutan Gradle con `./scripts/sdd/gradle-signal.sh <tarea>`: mismas tareas, mismo código de
salida, pero imprime solo los errores, los tests fallidos y la ruta al log completo.

**Checks rápidos — se ejecutan libremente, de más barato a más caro:**

| Propósito | Comando |
|---|---|
| Compilar común + Android | `./gradlew :shared:compileAndroidMain` |
| Compilar iOS (si cambió commonMain) | `./gradlew :shared:compileKotlinIosSimulatorArm64` |
| Tests rápidos (host JVM/Android) | `./gradlew :shared:testAndroidHostTest` |
| Tests de todos los targets | ⚠️ `:shared:allTests` / `iosSimulatorArm64Test` **no enlazan**: el binario de test iOS no encuentra `FirebaseCore` (solo existe vía SPM en Xcode). Usa `testAndroidHostTest` + compilar iOS |
| App Android completa | `./gradlew :androidApp:assembleDebug` |
| Lint | `./gradlew :shared:ktlintCheck` · autoformato `./gradlew :shared:ktlintFormat` |
| Análisis estático | no configurado (sin detekt) |

**Checks caros — pregunta al usuario antes, cada vez** (regla de oro 8):

- Tests instrumentados: no hay (no existe `androidTest`).
- Emulador/simulador, instalar o manejar la app: `adb`, `emulator`, `xcrun simctl`, `xcodebuild … test`,
  `./gradlew install*`
- Builds de release (paridad con CI, lentos): `./gradlew :androidApp:assembleRelease` ·
  `cd iosApp && bundle exec fastlane build` · cualquier lane que suba a una tienda (`internal`,
  `beta`, `upload_store_assets`) necesita además aprobación explícita.

CI (`build.yml`, push a `develop` y PR a `develop`): `:shared:ktlintCheck`,
`:androidApp:assembleDebug` + `:shared:testAndroidHostTest`, y compilación del framework iOS en macOS.

### Aviso multi-target

El código de `commonMain` compila en todos los targets. Compilar solo Android no demuestra nada sobre
iOS ni web: un API de JVM (`java.*`, `String.format`, `System.currentTimeMillis`) en `commonMain` rompe
iOS sin que Android se queje.

- Si un cambio toca `commonMain` o un source set intermedio, compila **todos** los targets antes de
  darlo por hecho.
- Un `expect` nuevo necesita su `actual` en cada target, incluidos los que no estás probando.
- Si el comportamiento esperado difiere por plataforma y no está documentado, pregunta en vez de adivinar.

### Stack de test

- `kotlin.test` + `Turbine` + `kotlinx-coroutines-test` + **Mokkery** (mocks por plugin de
  compilador; no MockK ni Kotest). Preferir fakes escritos a mano cuando sean sencillos.
- Los tests viven en `shared/src/commonTest` (hoy solo sync: parsers, outbox, ids) y se ejecutan en
  el host Android (`testAndroidHostTest`). `androidHostTest` e `iosTest` existen pero están vacíos.
- Cada `AC#` del spec tiene al menos un test cuyo nombre (en backticks) lo cita.

### expect/actual y arquitectura

- Declaración común en `Foo.kt`; actuals en `Foo.android.kt` / `Foo.ios.kt`. Flag
  `-Xexpect-actual-classes` activado.
- Clean Architecture por capas (domain/data/presentation), state hoisting, `StateFlow` en el ViewModel.
  Sin `runBlocking`/`GlobalScope` en producción.
- Koin: módulos `dataModule`, `presentationModule` y `platformModule` (expect/actual) en `di/`.
  Constructor injection.
- `@Preview` de `androidx.compose.ui.tooling.preview` en commonMain, envueltas en `MunicionTheme`.
  Hoy casi no hay previews: añádelas en lo que toques.
- No se usa Pencil.

### Depuración (verifica barato primero)

No uses por defecto la reproducción en dispositivo para responder una pregunta sobre la UI. En orden:
leer el composable, el ViewModel y el estado entre ellos → un test en `commonTest` que reproduce la
lógica → una `@Preview` para una duda puramente visual → preguntar al usuario, que tiene la app abierta →
solo entonces, **con su aprobación para esa ejecución**, manejar el dispositivo (skill
`verify-on-device`).
