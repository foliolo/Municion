# ADR-0008: R8 en release con reglas junto al código y guard de nombres

- Estado: aceptada
- Fecha: 2026-12-10
- Decisores: propietario del proyecto (gates `define` y `tasks` de `specs/r8-release/`, D1–D7, 2026-12-10)

## Contexto

La 4.1.0 de Android se publicaba sin R8 (33 MB de APK) y con un `proguard-rules.pro` heredado que nunca se
había usado: conservaba Firebase y Google Play Services enteros, copiaba las reglas que ya traen las
librerías y protegía el código de `:shared` desde la app. Dos cosas dependen de nombres de clase en tiempo de
ejecución: la interfaz reconoce la pantalla actual comparando la ruta con `KClass.qualifiedName` (hasta #71),
y WorkManager guarda el nombre de los workers encolados por la versión anterior. Un fallo ahí no se ve al
compilar y no había verificación en dispositivo antes de publicar.

## Decisión

- La release activa R8 con `isMinifyEnabled = true` e `isShrinkResources = true` en `androidApp`; debug
  sigue sin R8. No se usa todavía `optimization { enable = true }`.
- Las reglas que protegen código de `:shared` son consumer rules de `:shared` (`shared/consumer-rules.pro`,
  publicadas con `optimization.consumerKeepRules`). `androidApp/proguard-rules.pro` solo lleva lo del shell
  y cada regla dice por qué existe. No se copian reglas que ya traen las librerías.
- `scripts/r8-guard.sh` lee las rutas de `NavRoutes.kt` y los `*Worker` de `shared/src/androidMain`, y falla
  si alguno sale renombrado o falta en `mapping.txt`. Las lanes de fastlane lo ejecutan tras compilar,
  antes de subir y también en el ensayo, y suben el mapping a Play con el APK. Crashlytics recibe el mapping
  desde `assembleRelease`.

## Consecuencias

### Positivas
- APK de 33,11 MB a 13,07 MB; puntuaciones del analizador de R8 del 52-53 % al 95 %.
- Una regla de `:shared` viaja con el módulo: la app no conoce sus paquetes internos.
- Un cambio que renombre una ruta o un worker para la publicación sin necesitar un móvil.
- Trazas legibles en Play y Crashlytics pese a la ofuscación.

### Negativas
- El guard solo cubre nombres de rutas y workers; la reflexión de una librería sin reglas propias solo se ve
  en runtime, y la regresión en dispositivo sigue siendo necesaria antes de publicar.
- Cada `assembleRelease` local sube su mapping a Crashlytics y necesita red.
- La `-keepnames` de rutas y la parte de rutas del guard sobran cuando #71 compare destinos con
  `NavDestination.hasRoute`; hay que retirarlas en otro cambio.

## Alternativas consideradas

- `optimization { enable = true }` — en AGP 9.3.0 no marcaba `isMinifyEnabled` en el variant (arreglado en
  9.3.3) y el plugin de Crashlytics decide la subida del mapping por la ofuscación; se revisa cuando
  Crashlytics documente el DSL nuevo.
- Todas las reglas en `androidApp/proguard-rules.pro` — acopla la app a paquetes internos de `:shared`.
- Activar R8 con las reglas heredadas — deja Firebase y GMS enteros sin reducir (38 % del código conservado
  por una sola regla).
- Build de release en CI o un test en `commonTest` como red — CI necesitaría los secretos de firma y es
  lento; `commonTest` no ve la salida de R8.
