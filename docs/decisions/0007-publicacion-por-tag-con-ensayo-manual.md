# ADR-0007: Publicación por tag con ensayo manual

- Estado: aceptada
- Fecha: 2026-12-10
- Decisores: propietario del proyecto (gate `define` de `specs/workflows-publicacion/`, Q1 y D1–D8, 2026-12-10)

## Contexto

Los flujos `deploy-android.yml` y `deploy-ios.yml` publicaban al empujar un tag `v*`, pero nunca se habían
ejecutado: la 4.1.0 se subió a mano con fastlane. Nadie sabía si funcionaban con los secretos reales y no
había forma de probarlos sin publicar. Además, fastlane 2.237.0 daba por fallida una subida correcta a
TestFlight (una línea `ERROR:` espuria de altool), y los lanes tenían fallos silenciosos: versionCode 1 si la
credencial de Play fallaba, APK sin firmar dado por bueno y versión de iOS que podía no aplicarse.

## Decisión

- Se publica empujando un tag `vMAJOR.MINOR.PATCH` (solo números). Los dos flujos suben con esa versión:
  APK borrador a la pista *internal* de Play y build a TestFlight.
- Un `workflow_dispatch` es un ensayo por defecto (`dry_run: true`): compila el código de su `--ref`, pide la
  credencial de la tienda, calcula el número siguiente, firma e imprime versión y número, sin subir nada. El
  input `tag` solo da la versión.
- Una subida real a mano (`dry_run: false`) solo se acepta si `--ref` es el propio tag; si no, el flujo falla
  antes de compilar. Sirve para reintentar una plataforma sin volver a taggear.
- Los lanes `release_from_tag` son ensayo salvo un `false` explícito (opción `dry_run` o `RELEASE_DRY_RUN`),
  y comparten con `internal` y `beta` un único camino de compilación que falla en vez de seguir con datos
  malos.
- fastlane 2.242.0 (mínimo 2.240.0 en el Fastfile de iOS), que ya no tumba la subida por esa línea de altool.

## Consecuencias

### Positivas
- Antes de crear un tag se ensaya el mismo camino que la publicación, con los secretos reales.
- Un ensayo nunca sube nada por omisión: hace falta marcar `false` a propósito.
- El resultado de una subida a TestFlight vuelve a ser fiable, en local y en CI.

### Negativas
- El ensayo no prueba la subida en sí: la primera publicación por tag será la primera subida desde CI.
- El ensayo de Android no comprueba que la clave sea la de Play, solo que el APK salga firmado.
- `deploy-*.yml` debe existir en la rama por defecto para poder lanzarlo a mano, y GitHub puede rechazar el
  dispatch contra otra rama hasta que el flujo haya corrido una vez.

## Alternativas consideradas

- Publicar solo a mano — el dueño prefiere que el tag publique, con el ensayo antes como red.
- Checkout del tag en el dispatch — impide ensayar antes de taggear y ejecuta el Fastfile del tag.
- Consultar App Store Connect tras un error de subida — la build tarda en aparecer; el arreglo de fastlane
  cubre el caso exacto.
- `validate_only` de supply en el ensayo de Android — validaría más, pero toca una edición de Play; queda
  como mejora.
