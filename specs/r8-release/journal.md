# Journal — R8 en la build de release de Android

Log de solo-añadir de esta feature. Nada aquí es normativo: lo son el spec, el plan y las tareas. Aquí
vive todo lo que si no los inflaría, para que sigan siendo baratos de releer. Los agentes lo leen por
secciones, nunca entero.

Añade las entradas al final de su sección. Nunca reescribas ni borres una anterior: táchala si resultó
ser incorrecta y di por qué.

## Descubrimiento

### 2026-12-10 — define

**Estado de partida**

- `androidApp/build.gradle.kts:70-78`: release con `isMinifyEnabled = false`, `isShrinkResources = false`,
  `proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")` y un
  `TODO(release hardening)` en la línea 71.
- `androidApp/proguard-rules.pro`: 46 líneas (análisis abajo). `:shared` (plugin
  `com.android.kotlin.multiplatform.library`) no publica consumer rules.
- Plugin `firebase.crashlytics` 3.0.8 aplicado en `androidApp/build.gradle.kts:10`, sin bloque
  `firebaseCrashlytics {}`.
- `gradle.properties`: sin `android.enableR8.fullMode` (modo completo por defecto); configuration cache y
  build cache activos.
- Versiones relevantes: AGP 9.5.3, Kotlin 2.5.0, kotlinx-serialization 1.13.0, Room 2.8.5, Navigation CMP
  2.10.0-rc01, WorkManager 2.12.0, credentials 1.6.0, purchases-kmp 4.3.0, GitLive 2.4.0, Firebase BoM
  34.19.0, play-services-ads 25.5.0, UMP 4.0.0, Ktor 3.6.2 (OkHttp), Coil 3.6.3.
- Fastfile: `release_from_tag` (l.10-39) e `internal` (l.43-71) llaman a
  `upload_to_play_store(apk: "../androidApp/build/outputs/apk/release/androidApp-release.apk", skip_upload_aab: true, …)`
  sin `mapping`. `deploy-android.yml` ejecuta `release_from_tag` desde `androidApp/` (nunca se ha usado).
- Tamaño de referencia: APK 4.1.0 ≈ 35 MB (issue #74). La medición propia es el paso 1 del plan.
- `tmp/` no está en `.gitignore` (sí `.artifacts/`).

**Qué depende de nombres o de reflexión en runtime**

1. Rutas (`ui/navigation/NavRoutes.kt`): 7 `data object` y 4 `data class` con args `Int?`, todas
   implementan el `sealed interface Route`. Navigation construye el string de la ruta con
   `serializer.descriptor.serialName`, que es un literal del `$serializer` generado: R8 no lo cambia. La UI
   lo compara con `X::class.qualifiedName`, que sí cambia al ofuscar: `ScreenChrome.kt:20` (`Route.routeName`)
   y `:22-23`, `MainScreen.kt:71`, `MunicionBottomBar.kt:91`, `MunicionFAB.kt:39-43`,
   `MunicionTopBar.kt:59-61,141-165`. Los `route.contains("LicenciaForm")`… usan el serialName y son seguros.
   Sin la regla de nombres, en release: Login no cuenta como pantalla de auth (banner sobre el login),
   ninguna pestaña sale marcada, no hay FAB «Añadir» ni títulos. R8 ≥ 9.1 además reempaqueta clases.
2. `navController.navigate(instancia)` → `route::class.serializer()` → búsqueda reflexiva de
   `Companion`/`INSTANCE` y `serializer()`. La cubren las reglas que trae kotlinx-serialization.
   `composable<T>` y `toRoute<T>()` usan `serializer<T>()` reificado (intrínseco del plugin, sin reflexión).
3. DTOs (`data/sync/dto/FirebaseDtos.kt`, 4 clases): se leen con `snapshot.value(XDto.serializer())`
   (`MunicionRtdbDatasource.kt:66-75`). Las entidades se escriben con `setValue(entity) { encodeDefaults = true }`
   (reificado, `:39-60`). GitLive codifica a Map con el descriptor: las claves son serialNames literales y
   ofuscar los campos no cambia el JSON.
4. Cola: `SyncOutboxEnqueuer.kt:28-43` guarda el tipo como literal (`"Licencia"`…) y el payload con
   `json.encodeToString(entity)`; `SyncOutboxDrainer.kt:77-80` lo lee con `decodeFromString<T>`. Los payloads
   escritos por la 4.1.0 se leen igual.
5. Room KMP: `@ConstructedBy` instancia el `_Impl` directamente; SQL y columnas son literales de KSP.
6. WorkManager: `SyncOutboxWorker` y `TombstoneCleanupWorker` (`shared/src/androidMain/.../data/sync/`),
   periódicos con `ExistingPeriodicWorkPolicy.KEEP`. WorkManager guarda el nombre de clase en su base, así
   que el trabajo encolado por la 4.1.0 se instancia por nombre tras actualizar. Si R8 lo renombrara, el
   sync en segundo plano moriría en silencio para quien actualice. Las reglas de WorkManager conservan las
   subclases públicas de `ListenableWorker` con su constructor; el guard lo confirma en cada release.
7. Manifest: `MunicionApplication`, `MainActivity`, `MyFirebaseMessagingService` y `FileProvider` → reglas
   de AAPT2.
8. Recursos: no hay `getIdentifier`; los Compose resources viajan como assets (el shrinker no los toca);
   `admob_app_id` (resValue) y `xml/file_paths` se referencian desde el manifest.
9. Ningún `simpleName`, `javaClass` ni `Class.forName` en `shared/src`; nada persistido con nombres de clase
   salvo lo de WorkManager.
10. Koin: DSL por constructor (`singleOf`, `viewModelOf`); las claves por `KClass` son coherentes dentro de
    una build.

**`androidApp/proguard-rules.pro` según `android-skills:r8-analyzer` (`INSPECT-RULES.md`)**

- L5-8 `-keepattributes Signature`, `*Annotation*`, `EnclosingMethod`, `InnerClasses`: no son keep rules.
  `proguard-android-optimize.txt` ya mantiene las anotaciones visibles en runtime; `Signature` solo lo usa
  la reflexión genérica y las librerías que la necesitan (Gson ≥ 2.11) lo declaran; `InnerClasses`/
  `EnclosingMethod` solo importan para reflexión sobre clases anidadas (las rutas son de primer nivel). En
  modo completo solo afectan a clases conservadas. Quitar.
- L10 `-keepattributes SourceFile,LineNumberTable`: posiblemente redundante desde AGP 8.6 (retrace de
  fichero y línea por defecto); coste de optimización nulo. Mantener.
- L11 `-keep public class * extends java.lang.Exception`: amplia (caso *Global keep rules*): conserva clase y
  nombre de toda excepción pública de la app y de las librerías (Firebase, GMS, Ktor, OkHttp,
  coroutines…). Firebase la da por opcional («keep custom exceptions»); con el mapping, Crashlytics agrupa
  y desofusca igual. Quitar.
- L16-17 `-keep class com.google.firebase.** { *; }` y `-keep class com.google.android.gms.** { *; }`:
  caso *Official libraries* / conservación de librería entera. Es previsiblemente la regla de más impacto
  del informe (play-services-ads es grande). Firebase, GMS, AdMob y UMP traen sus reglas. Quitar.
- L18 `-dontwarn com.google.android.gms.**`: oculta clases ausentes de verdad. Quitar; `-dontwarn`
  puntuales si `missing_rules.txt` los pide.
- L24 `-keep class al.ahgitdevelopment.municion.data.local.room.entities.** { *; }`: casos *Overly broad
  data model rules* y *Room database* (ideal: ninguna). El comentario («KSP DAOs reflect on field names»,
  «Realtime Database») es falso: Room genera acceso directo y GitLive usa serializers, no el
  `CustomClassMapper` de Firebase. Quitar.
- L29 `-keepnames class al.ahgitdevelopment.municion.ui.navigation.** { *; }`: necesaria en esencia (punto 1)
  pero amplia: conserva el nombre de toda clase del paquete (`MunicionNavHost`, sus lambdas de Compose…) y
  de todos sus miembros. Acotar a `-keepnames class * implements al.ahgitdevelopment.municion.ui.navigation.Route`
  (11 clases, solo el nombre) y moverla a `:shared` (R1, D2).
- L34-46 reglas «oficiales» de kotlinx.serialization: caso *Official Kotlin libraries*; idénticas a las que
  trae `kotlinx-serialization-core` (que además cubren `object` con `INSTANCE`). El analizador debería
  listarlas como `identical_rules`. Quitar la copia de la app. `RuntimeInvisible*Annotations` no se leen
  nunca en runtime.

**Reglas que ya traen las librerías**

- kotlinx-serialization: README, «By default, proguard rules are supplied with the library»; `rules/common.pro`
  conserva `Companion`, `serializer()` de companions, `INSTANCE` + `serializer()` de objects,
  `RuntimeVisibleAnnotations` y `AnnotationDefault`. Excepción: companions con nombre (no hay ninguno).
- credentials-play-services-auth: consumer rules propias desde 1.3.0-alpha03 (b/288120539); se usa 1.6.0.
  La regla manual antigua `-if class androidx.credentials.CredentialManager` ya no hace falta.
- RevenueCat: el SDK Android trae `-keep class com.revenuecat.** { *; }`, amplia a propósito (no editable).
  El módulo Amazon llegó a traer `-dontoptimize`; AGP 9 filtra las opciones globales de reglas de librería.
- Firebase, GMS, AdMob, UMP, WorkManager, Room, Navigation, Lifecycle y Compose: reglas propias.
- Ktor y OkHttp: pueden aparecer clases ausentes en `missing_rules.txt`; se resuelven con `-dontwarn`
  puntuales.

**Verificaciones externas**

- Plugin KMP, *Publish consumer keep rules*: https://developer.android.com/kotlin/multiplatform/plugin —
  `kotlin { android { optimization { consumerKeepRules.apply { publish = true; file("consumer-proguard-rules.pro") } } } }`.
- AGP 9.3: https://developer.android.com/build/releases/agp-9-3-0-release-notes — tarea
  `analyzeReleaseR8Config`; source set `src/VARIANTE/keepRules/*.keep` válido también para consumer rules
  KMP, pero sin ejemplo de directorio para el plugin KMP (no se usa). 9.3.3 arregla que
  `optimization { enable = true }` no fijaba `isMinifyEnabled` en el `ApplicationVariant`; 9.3.0-alpha04
  arregla que el source set `keepRules` de KMP se ignoraba sin `publish = true`.
- Firebase: https://firebase.google.com/docs/crashlytics/android/get-deobfuscated-reports — el plugin
  detecta la ofuscación y sube el mapping; las reglas de `SourceFile,LineNumberTable` y de excepciones solo
  son requisito con ProGuard/DexGuard, la de excepciones es «Optional». No documenta el nombre de la tarea
  ni si cuelga de `assemble` (lo comprueba D5). La v3 quitó `mappingFile`: el mapping fusionado se pasa solo.
- fastlane: `supply/lib/supply/uploader.rb` — `upload_mapping(apk_version_codes)` también corre con APK
  (producto cartesiano mappings × version codes). https://docs.fastlane.tools/advanced/fastlane/ — las
  acciones corren en la raíz del proyecto (`androidApp/`), el código del Fastfile y `sh` en `./fastlane`.
- engram: sin observaciones sobre R8 ni keep rules en ningún proyecto. kmp-recipes
  `build-release/fastlane-release` no cubre mapping.

**Callejones y pendientes de define**

- Define corrió sin shell: no se ha medido el APK, ni ejecutado el analizador, ni `spec-lint`.
- `optimization { enable = true }`: descartado (D1); revisar cuando Crashlytics documente el DSL nuevo.

**Trazabilidad con los criterios del issue #74**: AC1 → AC1; AC2 → AC2 (Play) y AC3 (Crashlytics);
AC3 → AC4, AC5, AC6 y AC7 (guard); AC4 → AC8; AC5 → AC9.

## Hallazgos

<Una medición base, un comportamiento sorprendente, un sondeo de un endpoint, un enfoque descartado y
el motivo. Entradas con `### AAAA-MM-DD — título`.>

### 2026-12-10 — implement: línea base del APK (T3, AC9)

- Commit base `a05b683` (sin R8; solo cambia `.gitignore`), `:androidApp:assembleRelease` firmado, versionCode 48.
- `androidApp-release.apk`: **33 108 285 bytes (33,11 MB; 31,57 MiB)**, 665 entradas.
- 6 `classes*.dex`: 81 208 964 bytes sin comprimir, 25 133 325 comprimidos dentro del APK.
- `res/` + `resources.arsc`: 448 entradas, 1 818 935 bytes sin comprimir (1 703 250 comprimidos).
- `lib/` (nativas, sin comprimir): 5 005 136 bytes; `assets/` (Compose resources): 31 ficheros, 1 225 110 bytes.
- Copia en `tmp/r8-baseline/androidApp-release.apk` (no versionada) para comparar.

### 2026-12-10 — implement: la tarea del analizador no existe sin minify (T2)

- Con `isMinifyEnabled = false`, `./gradlew :androidApp:tasks --all` no lista ninguna tarea de R8 ni
  `analyzeReleaseR8Config` (solo `injectCrashlyticsMappingFileId*` y `analyze*Dependencies`). Se vuelve a
  mirar tras activar minify (T8).

### 2026-12-10 — implement: guard `scripts/r8-guard.sh` (T4-T7, AC7)

- Fixtures y runner en `tmp/r8-guard/` (no versionados, D7): `intact.txt` (11 rutas y 2 workers con su
  nombre, más ruido: `$$serializer`, `$Companion`, `LoginKt`, líneas de miembro), `route-renamed.txt`
  (`Compras -> o3.a`), `worker-missing.txt` (sin `TombstoneCleanupWorker`) y un mapping inexistente.
- `tmp/r8-guard/run-tests.sh` comprueba además que el fallo lo da el guard (no un 127 por script ausente)
  y nombra la clase culpable; que corre desde `/` y desde `androidApp/fastlane/` con ruta relativa; y, con
  una copia del script en un árbol falso, que falla si no lee ninguna ruta o ningún worker.
- Rojo: 8/8 en fallo con rc=127 (el script no existía). Verde: 8/8 tras crearlo.
- Diseño: rutas = clases de primer nivel de `NavRoutes.kt` cuyo supertipo cita `Route` (en la línea de la
  declaración o en la `) : Route` que cierra el constructor); workers = `class *Worker` de primer nivel en
  `shared/src/androidMain`. Una línea de clase del mapping es `original -> ofuscado:`; ausente = quitada o
  fusionada por R8. Exit 0 / 1 (renombrada o ausente) / 2 (sin mapping o nada que comprobar).
  Compatible con el bash 3.2 de macOS (probado con `/bin/bash`).

### 2026-12-10 — implement: R8 con las reglas de partida (T8-T11, AC1, AC3, AC9)

- T2 resuelto: con minify activo aparecen `analyzeReleaseR8Config`, `minifyReleaseWithR8` y
  `uploadCrashlyticsMappingFileRelease`. Ruta A de la skill.
- `:androidApp:assembleRelease` en verde a la primera (2 min 49 s): sin `missing_rules.txt`, no hace falta
  ningún `-dontwarn` (con las reglas de partida, que aún llevan `-dontwarn com.google.android.gms.**`).
- `outputs/mapping/release/`: `mapping.txt` (104 MB), `usage.txt`, `configuration.txt`, `seeds.txt`,
  `resources.txt`, `mapping.prt` y además `configanalyzer.{pb,html}` (AGP 9.5 los deja también ahí).
- **APK intermedio: 14 397 596 bytes (14,40 MB; 13,73 MiB)**, −56,5 % frente a la base. 2 dex: 16 711 160
  bytes sin comprimir (7 169 000 comprimidos); `res/` + `resources.arsc`: 92 entradas, 1 022 828 bytes;
  305 entradas en total.
- AC3 / D5: `--dry-run` lista `:androidApp:uploadCrashlyticsMappingFileRelease` y el build de T9 la ejecutó
  sin error tras `assembleRelease`. No hace falta `mappingFileUploadEnabled`. Esta build local subió su
  mapping a Crashlytics (aceptado, Q3).
- Guard con el mapping real: `OK — 11 routes and 2 workers keep their names` (aún con la `-keepnames` de
  paquete de `proguard-rules.pro`).

### 2026-12-10 — implement: primer informe del analizador (T12, AC6)

`:androidApp:analyzeReleaseR8Config` (50 s) → `convert_pb_to_json.py` → `analyze.py`, venv en
`tmp/venv-r8` (protobuf 7.37.0). Clases en el build: 61 065; vivas: 34 878.

**Puntuaciones**: optimización 52,61 % · ofuscación 52,74 % · reducción 52,80 %.

**Reglas propias** (`androidApp/proguard-rules.pro`; clases / campos / métodos que conservan):

| Línea | Regla | Conserva | Acción (R1) |
|---|---|---|---|
| 17 | `-keep class com.google.android.gms.** { *; }` | 38,27 % · 13 158 / 34 706 / 61 989 | Quitar: GMS, AdMob, UMP y Billing traen sus reglas (26 de ellas quedan subsumidas por esta) |
| 16 | `-keep class com.google.firebase.** { *; }` | 5,73 % · 1 633 / 5 152 / 9 675 | Quitar: Firebase trae sus reglas (`ComponentRegistrar` subsumida) |
| 11 | `-keep public class * extends java.lang.Exception` | 0,16 % · 467 / 0 / 0 | Quitar: global; el mapping ya desofusca |
| 24 | `-keep class …room.entities.** { *; }` | 0,16 % · 19 / 127 / 316 | Quitar: Room KMP y los serializers generados no reflejan |
| 29 | `-keepnames class …ui.navigation.** { *; }` | 22 / 35 / 146 | Acotar a `implements Route` y mover a `:shared` |
| 37 | `-if @Serializable … Companion` | 0 / 269 / 0 | Quitar: idéntica a `kotlinx-serialization-core-jvm:1.13.0` (l.3) |
| 41 | `-if @Serializable … serializer(...)` | 0 / 0 / 291 | Quitar: la cubre la librería (`kotlinx-serialization-r8.pro`) |

`-keepattributes` (l.5-8, 34-35) y `-dontwarn` (l.18) no son keep rules: el analizador no los mide.

**Reglas de librerías de más impacto** (no editables): `com.google.android.recaptcha.**` (recaptcha 18.6.1,
1,68 %), enums de `com.revenuecat.**` (purchases 11.5.0, 0,39 %), enums de AGP (0,28 %),
`com.google.android.play.core.integrity.**` y `okhttp3.**` (recaptcha, 0,18 % y 0,14 %), `CREATOR` de
`Parcelable` (AGP, 0,12 %; idéntica en `play-services-basement`).

### 2026-12-10 — implement: R1, reglas junto al código que protegen (T13-T20, AC4-AC6, AC9)

- Caracterización (T13-T14), con el mapping de T9 copiado en `tmp/r8-antes/`: guard en verde; `seeds.txt`
  conserva `INSTANCE` + `serializer()` de los 7 `data object` y `Companion` + `Companion.serializer()` de las
  4 `data class` (script `tmp/r8-guard/seeds-check.sh`); los constructores `(Context, WorkerParameters)` de
  los dos workers están en `seeds.txt`.
- Cambio: `shared/consumer-rules.pro` con `-keepnames class * implements …ui.navigation.Route`, publicado con
  `optimization { consumerKeepRules.apply { publish = true; file("consumer-rules.pro") } }` (API de AGP 9.5.3
  comprobada con `javap`: `KmpOptimization.getConsumerKeepRules()`, `ConsumerKeepRules.publish`,
  `ConfigurableFiles.file`). `androidApp/proguard-rules.pro` queda en una regla:
  `-keepattributes SourceFile,LineNumberTable`, con su motivo.
- Build (3 min 42 s) en verde **sin ningún `-dontwarn`**: no hay `missing_rules.txt` aun sin
  `-dontwarn com.google.android.gms.**`.
- `configuration.txt` incluye la regla desde
  `shared/build/intermediates/consumer_proguard_dir/androidMain/exportAndroidMainConsumerProguardFiles/lib0/proguard.txt`.
- Después (T17): guard en verde; las 13 líneas de clase de rutas y workers del mapping son idénticas a las de
  `tmp/r8-antes/`; `seeds-check` en verde; constructores de los workers en `seeds.txt`;
  `MunicionDatabase_Impl -> MunicionDatabase_Impl` (lo conserva la regla de Room).
- **APK final: 13 072 234 bytes (13,07 MB; 12,47 MiB)**: −60,5 % frente a la base (33 108 285) y −9,2 %
  frente al intermedio (14 397 596). 2 dex: 11 876 468 bytes sin comprimir (5 886 181 comprimidos);
  `res/` + `resources.arsc`: 41 entradas, 968 374 bytes; 254 entradas en total. Recursos en la tabla
  (`aapt2 dump resources`): 1 680 → 391.
- Recursos que el shrinker quitó y se revisaron: siguen `admob_app_id`, `xml/file_paths`, `google_app_id`,
  `google_api_key`, `firebase_database_url`, `google_storage_bucket`, `gcm_defaultSenderId`, `project_id` y
  `com.google.firebase.crashlytics.mapping_file_id`. Desaparecen `default_web_client_id` (el login con
  Google usa `BuildConfig.GOOGLE_WEB_CLIENT_ID`) y `google_crash_reporting_api_key` (Firebase Crash
  Reporting, retirado); ningún código del proyecto los lee y ya faltaban en el APK intermedio.
- T19 (AC5): `tmp/r8-guard/keys-check.sh` saca los nombres serializados (el `@SerialName` si lo hay, si no
  el de la propiedad) de `FirebaseDtos.kt` y de las entidades `@Serializable` (Licencia, Guia, Compra,
  Tirada) y los busca como literales en los dex: **46/46** en la base, el intermedio y el final. Primer
  intento fallido por dos motivos del script, no de la app: `strings` pega el byte de longitud ULEB128
  (12 = `\f`) a cadenas de 12 caracteres, y `Tirada.localizacion` se serializa como `rango` (en la base
  aparecía `localizacion` solo por el nombre del campo sin ofuscar).
- T20 (AC7): con una copia del mapping real con `Settings -> o3.z`, guard rc=1 nombrando la ruta; con
  `SyncOutboxWorker` quitado, rc=1 nombrando el worker; con el real, rc=0.

### 2026-12-10 — implement: segundo informe del analizador (T18, AC6)

**Puntuaciones**: optimización 52,61 % → **94,98 %** · ofuscación 52,74 % → **95,12 %** · reducción
52,80 % → **95,13 %**.

**Reglas propias**: solo `-keepnames class * implements al.ahgitdevelopment.municion.ui.navigation.Route`
(consumer rule de `:shared`): 11 clases, 0 campos, 0 métodos; solo el nombre. Necesaria hasta #71 (ver
*Deuda de diseño*). `-keepattributes SourceFile,LineNumberTable` no es una keep rule. Ninguna regla propia en
`subsumed_rules` ni en `identical_rules`: sin acciones «Quitar» ni «Acotar» pendientes.

**Reglas de librerías de más impacto** (no editables): `com.google.android.recaptcha.**` (recaptcha 18.6.1,
1,83 %), campos de subclases de `…internal.ads.zzihc` (play-services-ads 25.5.0, 0,61 %), enums de
`com.revenuecat.**` (purchases 11.5.0, 0,42 %), enums de AGP (0,29 %),
`com.google.android.play.core.integrity.**` (recaptcha, 0,19 %), `…internal.measurement.zzadu`
(play-services-measurement 23.2.0, 0,18 %), `…internal.consent_sdk.zzqm` (UMP 4.0.0, 0,16 %), `okhttp3.**` y
`com.google.android.gms.tasks.**` (recaptcha, 0,15 % y 0,13 %). Subsumidas e idénticas: solo entre reglas
de librerías y de AGP (recaptcha, Compose, `@Keep`, `Parcelable`, kotlinx-serialization). Fuera de alcance
(spec): reducir las reglas que traen las librerías.

### 2026-12-10 — implement: Fastfile (T21-T23, AC2, AC7)

- `RELEASE_MAPPING` y `R8_GUARD` desde `ROOT_DIR`, como `RELEASE_APK`. `build_signed_apk` borra APK y mapping
  previos (`FileUtils.rm_f([RELEASE_APK, RELEASE_MAPPING])`), y tras comprobar el APK llama a
  `sh(R8_GUARD, RELEASE_MAPPING)`: un exit ≠ 0 levanta error en fastlane y la lane para antes de
  `upload_apk_draft`, también en el ensayo de `release_from_tag`.
- `upload_apk_draft` pasa `mapping: RELEASE_MAPPING` (fastlane 2.242.0, `supply/options.rb`: opción
  `mapping`, comprueba que el fichero existe; sirve a las dos lanes).
- `ruby -c` en verde; `bundle exec fastlane lanes` (sin `CI`) lista `release_from_tag` e `internal`; guard en
  verde lanzado desde `androidApp/fastlane/` con la ruta que calcula el Fastfile. Ninguna lane ejecutada.

### 2026-12-10 — implement: validación (T24-T27)

- En verde: `:shared:ktlintCheck`, `:shared:testAndroidHostTest` (desde la build cache: sus entradas no
  cambian), `:androidApp:assembleDebug`, `:androidApp:assembleRelease` (6 min 33 s; mismo
  `configuration.txt` y mismo tamaño, 13 072 234 bytes; guard en verde) y
  `:shared:compileKotlinIosSimulatorArm64` (UP-TO-DATE: el bloque `optimization` solo afecta al target android).
- T26: sin UI, sin strings ni `@Preview`.
- T27: ADR-0008 con `scripts/sdd/new-adr.sh`, tras la 0007 de #82. En otras ramas existen 0004 y 0006 (y
  no hay 0005 en ninguna rama local): si una ADR posterior a la 0007 entra antes en `develop`, renumerar.
  El script regeneró el índice y, de paso, puso 0002 y 0003 en `aceptada`, que es lo que dicen sus ficheros.
- T28 pendiente para el PR: la regresión en dispositivo (AC8) y la subida real del mapping a Play (AC2)
  quedan como No comprobado (ver *Excepciones*).

### 2026-12-10 — implement: test del guard versionado (AC7)

- Las fixtures pasan de `tmp/r8-guard/` (ignorado) a `scripts/test/r8-guard/fixtures/`: `intact.txt`,
  `route-renamed.txt` y `worker-missing.txt`, extractos sintéticos de 30-31 líneas con el formato de R8 (nunca
  un `mapping.txt` real). El runner pasa a `scripts/test/r8-guard-test.sh`: resuelve rutas desde su
  directorio, crea el árbol falso con `mktemp -d` y sale ≠0 si algún caso no se comporta como espera.
- Casos: la intacta pasa; ruta renombrada, worker ausente, mapping inexistente, ninguna ruta leída y ningún
  worker leído fallan nombrando la causa; pasa lanzado desde `/` y desde `androidApp/fastlane/` con ruta
  relativa. `R8_GUARD` permite cambiar el guard bajo prueba.
- Resultado: 8/8 PASS con `/bin/bash` 3.2, desde la raíz y desde `/tmp`. Mutaciones: con un guard que siempre
  pasa (`R8_GUARD=/usr/bin/true`) fallan 5 casos y el test sale con 1; con uno que siempre falla, 8; con el
  guard ausente, 8. El rojo original (8/8 con exit 127, script inexistente) está en la entrada de T4-T7.
- En `tmp/` quedan solo las salidas por ejecución: venv y `keepradius/` del analizador, copias de APK y
  mapping, y los scripts de una vez `seeds-check.sh` y `keys-check.sh` (leen salidas reales de R8).

### 2026-12-10 — implement: tareas de converge T30-T31 y hallazgos 2-3 (AC7)

- T30: las fixtures se reparten en `scripts/test/r8-guard/fixtures/checkout/` (fuentes sintéticas con la
  misma estructura que el repo: `NavRoutes.kt` con `Home`, `ItemForm`, `Profile` y una clase que no es ruta,
  `ChromeSpec`; `Workers.kt` con `UploadWorker`, `internal PurgeWorker` y, sin pedir, `abstract BaseWorker`
  y `WorkerScheduler`) y `fixtures/mappings/` (extractos sintéticos). Los casos de mapping copian el guard a
  un checkout temporal hecho con esas fuentes. Caso nuevo: fuentes reales y mapping vacío → exit 1 nombrando
  al menos una ruta y un worker (exit 2 sería no haber leído nada).
  - Evidencia: en una copia con una ruta más en el `NavRoutes.kt` real (`Calendario`), el test anterior
    (`HEAD` de entonces) da 3 fallos («intact», «another cwd», «relative mapping»); el nuevo, todo verde.
- Hallazgo 2 (TDD): fixture `@Serializable data object Profile : Route` tras `ChromeSpec` y caso
  `annotated-route-renamed.txt`. Rojo: 4 fallos; el guard no veía la declaración y atribuía su `: Route` a la
  clase anterior (`ChromeSpec was renamed to o3.d`). Arreglo: la expresión de declaración admite
  anotaciones delante (`^(@Nombre(args)? +)*`). Verde: 11/11. Con el `NavRoutes.kt` de #71 sigue leyendo 11
  rutas; con el mapping real, OK.
- T31: paso «Test the R8 guard» (`scripts/test/r8-guard-test.sh`) tras `ktlintCheck` en el job `ktlint` de
  `.github/workflows/build.yml`; sin build ni secretos. YAML cargado con Ruby (`YAML.load_file`): el job
  tiene los 5 pasos.
- Hallazgo 3: el comentario de `/tmp/` en `.gitignore` dice ahora «per-run build copies».
- Resultado final del test: 11/11 PASS con `/bin/bash` 3.2 y awk BWK de macOS; un guard que siempre pasa
  (`R8_GUARD=/usr/bin/true`) lo pone en rojo. El runner de Ubuntu usa otro awk (mawk o gawk): el guard
  solo usa awk POSIX (`match`, `sub`, `substr`, clases entre corchetes), pero no se ha ejecutado allí.

## Deuda de diseño

### 2026-12-10 — La UI reconoce la pantalla por el nombre de clase de la ruta

- Qué y dónde: el cromo compara el string de ruta de Navigation (serialName) con `KClass.qualifiedName`
  (`ScreenChrome.kt:20`, `MunicionFAB.kt:39-43`, `MunicionTopBar.kt:59-61,141-165`,
  `MunicionBottomBar.kt:91`, `MainScreen.kt:71`). Solo coinciden porque nadie renombra las clases; en Android
  release lo sostiene una regla `-keepnames` (R1) y ya era un riesgo latente en iOS.
- Arreglo: reconocer el destino con `NavDestination.hasRoute(KClass)` (compara el hash del serializer) y que
  `chromeFor` reciba el destino o una clave tipada; después, borrar la consumer rule y la parte de rutas del
  guard.
- Por qué espera: cambia el cromo en Android e iOS y este sprint no hay verificación en dispositivo
  (opción C del plan).
- Disparador: issue aparte, a proponer al owner; o el primer fallo de cromo en iOS; o la próxima pantalla
  nueva con cromo propio.

### 2026-12-10 — Actualización (paso tasks): la aborda #71

- ~~Disparador: issue aparte~~: no se crea issue; #71 (`fix/ui-sync-y-navegacion`, este sprint) cambia el
  reconocimiento de pantalla a `hasRoute`.
- Este cambio conserva la `-keepnames` de `Route` y la parte de rutas del guard: inocuas tras #71. Retirarlas
  queda para después de mergear ambos, en otro cambio.

## Cambios tras la aprobación

<Lo escribe el paso `change`: qué se movió, por qué y qué documentos se actualizaron.>

### 2026-12-10 — tasks: rebase sobre #82 y relación con #71 (no material)

- La rama se rebasó sobre `feature/66-workflows-publicacion` (PR #82). El Fastfile ya no tiene dos llamadas a
  `upload_to_play_store`: ambas lanes usan `build_signed_apk` y `upload_apk_draft`, con rutas absolutas desde
  `ROOT_DIR`. La descripción del Fastfile en *Descubrimiento* (l.28-30) es anterior a #82.
- plan.md: paso 6, D3 y D4 apuntan a esos helpers (una edición cada uno). El guard va en `build_signed_apk`, tras
  comprobar el APK, y antes se borra el mapping previo: un mapping viejo no puede pasar el guard, y el ensayo
  (`dry_run`) también lo ejecuta. AC7 se cumple igual (para antes de subir).
- plan.md: opción C y *Riesgos* citan #71; el comentario de la consumer rule ya no cita `ScreenChrome.kt:20`,
  que #71 cambia.
- Spec y criterios sin cambios. Aprobación previa del owner para define y tasks (2026-12-10).

### 2026-12-10 — implement: el test del guard se versiona (no material)

- Petición del coordinador antes de converge: con las fixtures en `tmp/` (ignorado) el test del guard no
  quedaba en el repositorio ni se podía repetir. T4 y T5 apuntan ahora a `scripts/test/`; plan.md, *Áreas
  afectadas* y la línea de AC7 de *Estrategia de test*, lo nombran. D7 sigue igual: `tmp/` es para la salida
  del analizador y los artefactos por ejecución. Spec y criterios sin cambios.

## Hallazgos de converge

<Lo escribe el paso `converge`: qué criterios se verificaron y contra qué ficheros, qué dijeron los
checks y qué huecos se añadieron a `tasks.md`.>

### 2026-12-10 — converge

Diff: `git diff origin/feature/66-workflows-publicacion...HEAD` (8 commits; base = punta de PR #82, `134f4e3`).

Checks, todos en verde:

- `./scripts/sdd/gradle-signal.sh :shared:ktlintCheck :shared:testAndroidHostTest :androidApp:assembleDebug`
  (al día); `:shared:testAndroidHostTest --rerun`: 98 tests, 0 fallos.
- `:androidApp:assembleRelease` (2 min 34 s): corrieron `minifyReleaseWithR8` y
  `uploadCrashlyticsMappingFileRelease`; APK de 13 072 234 B.
- `:shared:compileKotlinIosSimulatorArm64` (cambió `shared/build.gradle.kts`).
- `scripts/r8-guard.sh` (11 rutas, 2 workers) · `scripts/test/r8-guard-test.sh` (8 de 8) ·
  `ruby -c androidApp/fastlane/Fastfile` · `bundle exec fastlane lanes` sin `CI` (`release_from_tag`,
  `internal`; ninguna lane ejecutada) · `./scripts/sdd/spec-lint.sh r8-release`.

Evidencia por criterio:

- AC1 — `androidApp/build.gradle.kts:71-74`; `outputs/mapping/release/` tiene `mapping.txt`, `usage.txt`,
  `configuration.txt` y `resources.txt`.
- AC2 — `Fastfile:59`, `mapping:` en `upload_apk_draft`, que usan las dos lanes. supply 2.242.0
  (`uploader.rb:380-385`) sube el mapping por cada version code de APK subido; su `verify_block` exige que el
  fichero exista. Subida real sin comprobar (ver *Excepciones*).
- AC3 — `uploadCrashlyticsMappingFileRelease` corre tras `assembleRelease` sin configurar nada (D5 no hizo
  falta). En CI también: `deploy-android.yml:71-74` restaura `google-services.json`.
- AC4 — `shared/consumer-rules.pro:10` llega a `configuration.txt`, en la sección «Local project :::shared
  (… `exportAndroidMainConsumerProguardFiles` …)»; guard en verde; `seeds.txt` conserva `INSTANCE` o
  `Companion` y `serializer()` de las 11 rutas. El guard también lee bien el `NavRoutes.kt` de #71
  (`fix/ui-sync-y-navegacion`, con `RouteClass` y `screenRoutes`): 11 rutas, OK.
- AC5 — guard en verde (workers); las claves de `FirebaseDtos.kt` salen como literales en los `classes*.dex`;
  `MunicionDatabase_Impl` sin renombrar. Toda clase que el manifest fusionado nombra en un `meta-data`
  (registrars de Firebase, inicializadores de `androidx.startup`, `CredentialProviderPlayServicesImpl`)
  conserva su nombre en el mapping: lo que protegían las reglas de paquete de Firebase y GMS lo cubren las
  reglas de cada librería.
- AC6 — `androidApp/proguard-rules.pro` queda con una regla (`-keepattributes SourceFile,LineNumberTable`, con
  su motivo) y `shared/consumer-rules.pro` con una `-keepnames` acotada a `Route`. Lo borrado está cubierto:
  `kotlinx-serialization-core-jvm` 1.13.0 trae un superconjunto de las reglas quitadas, y `Signature`,
  `InnerClasses` y `EnclosingMethod` los conserva `proguard-android-optimize.txt` (`configuration.txt:14-20`).
- AC7 — `Fastfile:40` borra APK y mapping; `Fastfile:51` llama al guard tras comprobar el APK, antes de
  cualquier subida y también en el ensayo. `sh` con argumentos separados (sin shell); una salida distinta de
  0 para la lane. Gradle regenera el `mapping.txt` borrado: lo escribe `mergeReleaseComposeMapping`, no
  `minifyReleaseWithR8`, y puede salir `UP-TO-DATE` o `FROM-CACHE` con la fecha antigua del fichero; tras
  borrarlo volvió idéntico.
- AC8 — sin comprobar (ver *Excepciones*).
- AC9 — 33,11 MB → 13,07 MB (ADR-0008); el build de converge da 13 072 234 B.

Revisión de diseño:

- R1 hecho como se aprobó; D1-D7 respetadas. El índice de ADR pasa 0002 y 0003 a «aceptada»: lo regenera
  `new-adr.sh` a partir de los ficheros, que ya lo decían.
- Hallazgo 1 (debería): `scripts/test/r8-guard-test.sh` no corre en CI y depende de las fuentes reales. Con
  una ruta nueva en `NavRoutes.kt` (probado con `Calendario` en un checkout falso), el guard la busca en
  `intact.txt` y el caso «intact mapping passes» se pone en rojo; sin CI nadie lo ve y el test se pudre.
  Tareas T30 (desacoplar) y T31 (paso en `build.yml`). T31 añade `.github/workflows/build.yml` a las áreas
  afectadas; `plan.md` está en su presupuesto (150 líneas), así que queda anotado aquí (no material).
- Hallazgo 2 (estaría bien): el parser del guard ignora una ruta declarada en una sola línea con su
  anotación (`@Serializable data object X : Route`): probado, lee 11 y da OK. Hoy no hay ninguna así, la
  consumer rule la protegería igual y la parte de rutas se retira tras #71. Sin tarea.
- Hallazgo 3 (estaría bien): el comentario de `/tmp/` en `.gitignore` cita «guard fixtures», que ya viven en
  `scripts/test/r8-guard/fixtures/`. Sin tarea.
- Riesgo: `mapping.txt` pesa 127,6 MB y supply lo sube con `timeout` de 300 s por defecto; el límite de la
  API (`edits.deobfuscationfiles.upload`) es 2 GB. Con una subida lenta en local, `SUPPLY_TIMEOUT`.
- Estado: `tasks.md` pasa a `en-curso` (T30 y T31 abiertas); spec y plan siguen en `implementado`.

## Excepciones

- 2026-12-10 — AC8 (regresión en dispositivo real) no aprobada este sprint. Checklist en `plan.md`, sección
  *Checklist de regresión en dispositivo*. Con aprobación para esa ejecución (skill `verify-on-device`):
  `SDD_DEVICE_APPROVED=1 adb install -r androidApp/build/outputs/apk/release/androidApp-release.apk`
  (con `ANDROID_SERIAL` si hay varios dispositivos), encima de la 4.1.0 instalada desde Play.
- 2026-12-10 — AC2, subida real a Play: requiere lanzar una lane que sube a la tienda (aprobación explícita
  aparte). Se comprobará en la próxima publicación (punto 13 de la checklist).
