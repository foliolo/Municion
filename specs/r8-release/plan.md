# Plan — R8 en la build de release de Android

- Spec: `specs/r8-release/spec.md`
- Estado: `implementado`

Resumen: minify + shrink en release con el DSL clásico; reglas propias mínimas (la de nombres de rutas pasa a
consumer rule de `:shared`, R1); mapping a Play desde fastlane; analizador de R8 y guard sobre `mapping.txt`;
APK medido antes y después.

## Enfoque

1. Línea base: `./scripts/sdd/gradle-signal.sh :androidApp:assembleRelease` en el commit base; tamaño de
   `androidApp/build/outputs/apk/release/androidApp-release.apk` y de sus `classes*.dex` a `journal.md`.
2. Release de `androidApp/build.gradle.kts`: `isMinifyEnabled = true`, `isShrinkResources = true`, sin el `TODO`.
3. Build con las reglas actuales: tamaño intermedio, `missing_rules.txt` si R8 falla, primer informe.
4. R1 (ver *Reglas*); segundo build e informe; comparar puntuaciones y tamaños.
5. Guard `scripts/r8-guard.sh` (D4): rojo con un mapping alterado en `tmp/`, luego verde con el real.
6. Fastfile (helpers de #82): `mapping:` en `upload_apk_draft` y el guard en `build_signed_apk` (D3, D4).
7. Evidencia estática (ver *Estrategia de test*), ADR y checklist de dispositivo en el PR (AC8).

### Método del analizador (`android-skills:r8-analyzer`, ruta A: AGP 9.5.3 ≥ 9.3)

- `./scripts/sdd/gradle-signal.sh :androidApp:analyzeReleaseR8Config` → `androidApp/build/reports/r8/`.
- Venv en `tmp/` con `protobuf>=6.33.4`; `$SKILL_DIR` = directorio de la skill instalada:
  `python3 $SKILL_DIR/scripts/convert_pb_to_json.py androidApp/build/reports/r8 tmp/keepradius/keepruleradius.json`
  y `python3 $SKILL_DIR/scripts/analyze.py tmp/keepradius/keepruleradius.json` → `analysis_result.txt`.
- Informe con el formato de la skill (puntuaciones, reglas de más impacto, subsumidas, idénticas) a `journal.md`.
- Paso 1 de la skill: AGP al día, modo completo, resource shrinking optimizado (AGP 9) y
  `proguard-android-optimize.txt` en uso; único hallazgo: minify y shrink apagados.

### Reglas (resultado de R1)

`androidApp/proguard-rules.pro` contra `INSPECT-RULES.md` de la skill (detalle en `journal.md`):

- L5-8 `-keepattributes Signature, *Annotation*, EnclosingMethod, InnerClasses` → quitar: los pone el
  fichero por defecto o la librería que los necesita.
- L10 `-keepattributes SourceFile,LineNumberTable` → mantener: coste nulo, trazas con línea.
- L11 `-keep public class * extends java.lang.Exception` → quitar: conserva las excepciones de todas las
  librerías; Firebase la marca opcional y el mapping ya desofusca.
- L16-17 `-keep class com.google.firebase.** { *; }` y `com.google.android.gms.**` → quitar: Firebase, GMS,
  AdMob y UMP traen sus reglas; hoy quedan enteras sin reducir.
- L18 `-dontwarn com.google.android.gms.**` → quitar; solo `-dontwarn` puntuales de `missing_rules.txt`,
  con la librería de origen en comentario.
- L24 `-keep class …room.entities.** { *; }` → quitar: Room KMP (`@ConstructedBy`) y los serializers
  generados no reflejan; el comentario («los DAO reflejan campos») es falso.
- L29 `-keepnames class …ui.navigation.** { *; }` → acotar a las rutas y mover a `:shared`.
- L34-46 reglas de kotlinx.serialization → quitar: idénticas a las de `kotlinx-serialization-core` 1.13.0.
- Nueva en `shared/consumer-rules.pro`: `-keepnames class * implements al.ahgitdevelopment.municion.ui.navigation.Route`,
  con comentario: el cromo compara rutas por nombre de clase hasta #71.
- DSL en `shared/build.gradle.kts` (doc oficial del plugin KMP, *Publish consumer keep rules*):
  `kotlin { android { optimization { consumerKeepRules.apply { publish = true; file("consumer-rules.pro") } } } }`.
- La regla debe aparecer en `androidApp/build/outputs/mapping/release/configuration.txt`.

## Conocimiento reutilizable

- `android-skills:r8-analyzer` — método (ruta A), `CONFIGURATION.md`, `INSPECT-RULES.md`; según
  `sdd-flow:kmp-platform-code`, solo toca `androidApp` y su build.
- kmp-recipes `build-release/fastlane-release` — base de las lanes; no cubre el mapping.
- engram: nada sobre R8 ni keep rules en ningún proyecto (búsquedas «R8 proguard minify release», «keep rules
  serialization navigation routes»). Memoria del proyecto: rutas por `qualifiedName`, riesgo latente en iOS.
- Docs verificadas (enlaces en `journal.md`): plugin KMP, AGP 9.3, Firebase, fastlane.

## Evaluación de diseño

- Punto de inserción: release de `androidApp/build.gradle.kts:70-78` y `androidApp/proguard-rules.pro`.
- Señales:
  - pelea con el diseño: la UI compara el serialName de la ruta con `KClass.qualifiedName` (`ScreenChrome.kt:20`,
    `MunicionFAB.kt:40-43`, `MunicionTopBar.kt:61,141-165`, `MunicionBottomBar.kt:91`); solo coinciden sin ofuscar;
  - capa equivocada: la regla que protege código de `:shared` vive en `:androidApp`;
  - reglas de paquete que duplican las de librerías, con motivos erróneos; `TODO` en la línea 71.
- Opciones:
  - A — activar con las reglas actuales · S · deja Firebase y GMS enteros sin reducir.
  - B — R1 y además rutas por `NavDestination.hasRoute` sin keepnames · M · cambia el cromo en dos plataformas.
  - C — R1 ahora; las rutas por `hasRoute` las hace #71 (`fix/ui-sync-y-navegacion`) este sprint; la `-keepnames` queda.
- Recomendación: C, porque R1 es el núcleo del ticket y B toca UI sin verificación en dispositivo este sprint.
- Refactors aprobados: R1 reglas junto al código que las protege (rutas como consumer rule de `:shared`, acotada a `Route`) y `proguard-rules.pro` sin duplicados de librerías.

## Decisiones

- D1 DSL: `isMinifyEnabled`/`isShrinkResources`. Descartado `optimization { enable = true }`: en AGP 9.3.0 no
  marcaba `isMinifyEnabled` en el variant (arreglado en 9.3.3) y Crashlytics decide la subida por la ofuscación.
- D2 Reglas que protegen código de `:shared`: consumer rules de `:shared`; en `:androidApp`, solo las del
  shell. Descartado todo en `proguard-rules.pro`: acopla la app a paquetes internos de `:shared`.
- D3 Mapping a Play: `mapping:` en `upload_apk_draft` (única llamada a `upload_to_play_store` tras #82), con ruta
  desde `ROOT_DIR` como `RELEASE_APK`; `supply` lo sube por version code del APK. Descartado esperar al AAB (#73).
- D4 Guard: sí. `scripts/r8-guard.sh` (mapping opcional; por defecto el de release) falla si una ruta de
  `NavRoutes.kt` o un `*Worker` de `androidMain` sale renombrado o falta. `build_signed_apk` borra el mapping
  previo y llama al guard tras comprobar el APK, también en el ensayo. Descartados: build de release en CI
  (lento, secretos, terreno de #66) y `commonTest` (no ve la salida de R8).
- D5 Crashlytics: sin bloque `firebaseCrashlytics {}`; el plugin 3.0.8 sube el mapping de variantes ofuscadas.
  Si `./gradlew :androidApp:assembleRelease --dry-run` no muestra su tarea de subida, se añade
  `mappingFileUploadEnabled = true` en release.
- D6 Workers: sin regla propia; su nombre persiste en WorkManager (`ExistingPeriodicWorkPolicy.KEEP` desde
  4.1.0); lo conservan las reglas de WorkManager y lo comprueba el guard.
- D7 `tmp/` (salida del analizador) entra en `.gitignore`.

## Áreas afectadas

- `androidApp/build.gradle.kts` (release), `androidApp/proguard-rules.pro`, `androidApp/fastlane/Fastfile`.
- `shared/build.gradle.kts` (bloque `optimization` del target android) y `shared/consumer-rules.pro` (nuevo).
- `scripts/r8-guard.sh` y `scripts/test/r8-guard-test.sh` (nuevos), `.gitignore`, ADR con `new-adr.sh` (numerar tras rebasar).
- Source sets, expect/actual, capas, DI, navegación, UI e i18n: sin cambios.
- Targets: Android release y debug; iOS solo recompila (cambia `shared/build.gradle.kts`).

## Estrategia de test

- `commonTest`: nada nuevo, no cambia lógica; los tests existentes siguen en verde.
- AC1: `assembleRelease` en verde; existen `mapping.txt`, `usage.txt` y `configuration.txt`; el APK baja.
- AC2: Fastfile revisado y el fichero existe tras el build; la subida real queda sin comprobar (lane a tienda).
- AC3: la tarea de subida de Crashlytics aparece en `--dry-run` y termina sin error en el build.
- AC4: guard en verde (rutas); `seeds.txt` (o `configuration.txt` + mapping) muestra `Companion`/`INSTANCE`
  y `serializer()` de cada ruta, que `navigate(ruta)` busca por reflexión.
- AC5: guard en verde (workers); los nombres de campo de DTOs y entidades salen como literales en el dex
  (`unzip -p` del APK + `strings`): el JSON de RTDB y de la cola no cambia.
- AC6: segundo informe sin acciones «Quitar» ni «Acotar» sobre reglas propias; puntuaciones en `journal.md`.
- AC7: `scripts/test/r8-guard-test.sh` (fixtures sintéticas versionadas); guard en rojo con copia alterada del
  mapping real (en `tmp/`), en verde con el real; llamado antes de cada subida.
- AC8: dispositivo no aprobado este sprint (No comprobado); checklist abajo, copiada al PR.
- AC9: tamaños de los pasos 1, 3 y 4 en `journal.md` y en el PR.
- Checks rápidos: `:androidApp:assembleDebug`, `:shared:testAndroidHostTest`, `:shared:compileKotlinIosSimulatorArm64`, `:shared:ktlintCheck`.

### Checklist de regresión en dispositivo (AC8, para el owner)

APK de release firmado, instalado encima de la 4.1.0 de Play con sesión y datos:

1. Arranca sin crash; sesión y listas intactas.
2. Cromo: en cada pestaña, título, pestaña marcada y FAB «Añadir»; en formularios y Ajustes, barra de
   formulario y FAB de guardar; en Login, sin banner.
3. Logout y login con email; login con Google (y Apple si aparece).
4. Crear, editar y borrar licencia, guía, compra (enlazada a guía, cupo anual) y tirada.
5. Sync ida y vuelta con otro dispositivo; botón de sincronizar.
6. Modo avión, crear una compra, volver a la red: llega a Firebase sin abrir la app.
7. Fotos de cámara y galería; se ven en el otro dispositivo.
8. Añadir la caducidad de una licencia al calendario, permiso incluido.
9. Consentimiento UMP; banner y nativo cargan (sin pulsarlos).
10. Comprar «Quitar anuncios» con cuenta de prueba; reinstalar y restaurar.
11. Notificación push enviada desde la consola de Firebase.
12. Formulario abierto + «No conservar actividades»: vuelve al mismo formulario.
13. Tras publicar: Play Console muestra el mapping del version code y Crashlytics da trazas desofuscadas.

## Riesgos

- Reflexión no cubierta en una librería (GitLive, RevenueCat, Credential Manager) → solo se ve en runtime;
  no se publica sin AC8; el informe lista las reglas de cada librería.
- R8 falla por clases ausentes → `missing_rules.txt`; `-dontwarn` puntuales con su librería.
- La consumer rule no llega a la app → se ve en `configuration.txt`; si falta, va a `proguard-rules.pro`.
- Cada build de release local sube un mapping a Crashlytics y necesita red → inocuo; sin red puede fallar.
- #71 deja de comparar rutas por nombre de clase → la consumer rule y la parte de rutas del guard quedan
  inocuas; se retiran en otro cambio. El comentario de la regla no debe citar `ScreenChrome.kt:20`.
- Pantalla nueva comparada por nombre de clase → la regla cubre toda `Route` y el guard lee `NavRoutes.kt`.
