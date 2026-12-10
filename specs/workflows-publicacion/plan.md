# Plan — Workflows de publicación con ensayo

- Spec: `specs/workflows-publicacion/spec.md`
- Estado: `implementado`

Resumen: entrada `dry_run` (por defecto sí) en los dos flujos de despliegue y en los lanes `release_from_tag`,
que comparten con los lanes locales un único camino de build estricto (R1, R2); fastlane pasa a 2.242.0
por el falso error de altool.

## Enfoque

- Flujos `.github/workflows/deploy-android.yml` y `deploy-ios.yml`:
  - `workflow_dispatch` conserva `tag` (obligatorio, solo da la versión) y añade `dry_run` (booleano, por defecto `true`).
  - El checkout usa la ref del evento (fuera `ref: inputs.tag`): un tag empujado construye el tag; un dispatch, su `--ref` (AC6).
  - Paso guardián: un dispatch con `dry_run` a `false` exige `github.ref == refs/tags/` + `tag`; si no, falla (AC7).
  - Env `RELEASE_DRY_RUN: ${{ github.event_name == 'workflow_dispatch' && inputs.dry_run }}`: vale `false` en un tag empujado (AC1, AC5).
  - `run-name` marca los ensayos; `permissions: contents: read`.
  - Secretos a fichero vía `env:` y `printf '%s'`, no interpolados en el script; cuenta de servicio con ruta absoluta.
  - iOS: fuera `FASTLANE_ITC_TEAM_ID` (no existe como secreto; con clave API no hace falta; el Appfile ya ignora el vacío).
- Lanes `release_from_tag`:
  - `dry_run` sale de la opción del lane o de `RELEASE_DRY_RUN`; es ensayo salvo que valga exactamente `false` (fallo seguro).
  - Tag estricto `vMAJOR.MINOR.PATCH` en los dos (AC8). Hoy Android no valida e iOS acepta `-rc1`, que App Store rechaza.
  - El ensayo hace todo lo de la subida real (credencial de tienda, número siguiente, firma) salvo subir, e imprime versión y build (AC12).
- Android:
  - Sin `rescue` en el cálculo del versionCode: `[].max.to_i + 1` ya da 1 con la pista vacía (AC9).
  - Falla si no existe `androidApp-release.apk`: sin firma, AGP deja `androidApp-release-unsigned.apk` (AC10).
- iOS:
  - Versión y build van en `xcargs` (`MARKETING_VERSION`, `CURRENT_PROJECT_VERSION`), no con `increment_version_number`/`increment_build_number`.
  - Tras `build_app`, `get_ipa_info_plist_value` comprueba `CFBundleShortVersionString` y `CFBundleVersion`; si no cuadran, falla (AC11).
- AC3: `bundle update fastlane` a 2.242.0. Desde 2.240.0 (fastlane#30196) se limpian los errores si altool imprime «UPLOAD SUCCEEDED with no errors».
  - `min_fastlane_version("2.240.0")` en el Fastfile de iOS, contra un fastlane global antiguo.
  - `bundle lock --add-platform x86_64-linux`: hoy `Gemfile.lock` solo lista `arm64-darwin-25` y `ruby`.
- Docs: tabla «Releases» del `CLAUDE.md` (AC4) y ADR «Publicación por tag con ensayo manual» con `./scripts/sdd/new-adr.sh`.

## Conocimiento reutilizable

- engram #5 — recetas `build-release/ci-cd-github-actions` y `build-release/fastlane-release` de kmp-recipes; citadas, no
  leídas en esta sesión (lectura limitada al worktree). `implement` las contrasta antes de tocar los flujos.
- engram #51 — `match` toma una `.p8` cruda como JSON: se conserva el alias `ASC_API_KEY_PATH` del helper actual.
- Se reutilizan tal cual `app_store_connect_api_key_token`, `prebuild_kotlin_framework` y `parse_tag` (endurecido) del Fastfile iOS.
- android-skills: ninguna aplica (no se toca código ni Gradle de Android). Pencil: sin UI.

## Evaluación de diseño

- Punto de inserción: `release_from_tag` de los dos Fastfiles y el checkout y los inputs de `deploy-*.yml`.
- Señales: duplicación (Android `internal`/`release_from_tag`; iOS `build`/`beta`/`release_from_tag` repiten match y `build_app`).
- Señales: fallos silenciosos (`rescue` → 1, APK sin firmar, versión iOS que puede no aplicarse); el checkout del tag usa su Fastfile viejo.
- Opciones:
  - A — in situ: `if dry_run` solo en `release_from_tag` · coste S · deja tres copias del build y un ensayo que no prueba los lanes locales.
  - B — refactor primero: R1 y R2, luego `dry_run` · coste S/M · riesgo: tocar `internal` y `beta`, que hoy funcionan.
  - C — A ahora y B como deuda en `journal.md`.
- Recomendación: B, porque el ensayo solo vale si ejercita el mismo camino que la subida real y los lanes locales.
- Refactors aprobados:
  - R1 Android: helpers `next_version_code`, `build_signed_apk` y `upload_apk_draft`, usados por `internal` y `release_from_tag`.
  - R2 iOS: helper `archive_release_ipa(api_key:, build_number:, version_name:)` (prebuild, match, `build_app`, verificación), usado por `build`, `beta` y `release_from_tag`.

## Decisiones

- D1 Publicación real por tag `v*`; ensayo por `workflow_dispatch` — elegida por el dueño; descartada: publicación solo manual.
- D2 En un dispatch el código sale de `--ref` y `tag` solo da la versión — descartado: checkout del tag, que impide ensayar antes de taggear.
- D3 Subida real por dispatch solo con `--ref` igual al tag — permite reintentar una plataforma sin re-taggear y no sube código sin tag.
- D4 AC3 con fastlane 2.242.0 — descartada: consultar App Store Connect tras el error; la build tarda en aparecer y no verifiqué la API de Spaceship.
- D5 Versión iOS por `xcargs` más verificación del IPA — descartado: `increment_version_number`, que no garantiza tocar `MARKETING_VERSION` del xcconfig.
- D6 Ensayo Android sin la opción `validate_only` de supply — el dueño fijó saltar la subida; queda como mejora en `journal.md`.
- D7 El ensayo no publica artefactos (IPA, APK): el repositorio es público.
- D8 El modo por defecto de los lanes es ensayo: solo `false` explícito sube.

## Áreas afectadas

- Ficheros: `.github/workflows/deploy-android.yml`, `.github/workflows/deploy-ios.yml`, `androidApp/fastlane/Fastfile`,
  `iosApp/fastlane/Fastfile`, `Gemfile.lock`, `CLAUDE.md`, `docs/decisions/` (ADR nuevo e índice).
- Nuevo: `iosApp/fastlane/test/altool_upload_result_test.rb` (Ruby, sin dependencias nuevas).
- Source sets, expect/actual, capas, DI, navegación, i18n: ninguno (no se toca Kotlin).
- UI y diseño: sin UI.
- Targets: ninguno que compilar en local; en CI, `ubuntu-latest` (Android) y `macos-26` con Xcode 26.6 (iOS).

## Estrategia de test

- `commonTest`: ninguno; no hay código Kotlin.
- AC3, TDD: el script Ruby pasa a `AltoolTransporterExecutor` de fastlane la salida del issue fastlane#30586 (línea `ERROR:` del
  fichero de reanudación y luego «UPLOAD SUCCEEDED with no errors»). Rojo con 2.237.0, verde con 2.242.0.
  Se ejecuta con `bundle exec ruby iosApp/fastlane/test/altool_upload_result_test.rb`.
- AC8, barato y sin red: `RELEASE_TAG=4.2 bundle exec fastlane android release_from_tag` y el equivalente iOS fallan al validar el tag.
- Estáticos: `actionlint` si está instalado (si no, cargar los YAML con Ruby); `ruby -c` de los dos Fastfiles;
  `bundle exec fastlane lanes` en `androidApp/` y en `iosApp/`; `bundle exec fastlane --version` muestra 2.242.0.
- Revisión de código: AC5–AC7 (expresiones y guardián), AC9–AC13 (lanes).
- Builds de release locales y subidas: no se ejecutan (checks caros); AC1 se valida con la primera publicación por tag.
- Dispositivo: ninguno.

## Ensayo en CI (AC2) — lo ejecuta el dueño

1. Con el PR abierto, desde la rama: `gh workflow run deploy-android.yml --ref feature/66-workflows-publicacion -f tag=v4.2.0 -f dry_run=true`.
2. Igual para iOS: `gh workflow run deploy-ios.yml --ref feature/66-workflows-publicacion -f tag=v4.2.0 -f dry_run=true`.
3. Seguirlos con `gh run list --workflow deploy-android.yml --limit 1` y `gh run watch`.
4. Comprobar: los dos en verde; Android imprime versionCode de 49 o más (el borrador 4.1.0 es 48) y APK firmado.
5. Comprobar: iOS imprime versión 4.2.0 y build igual al último de TestFlight más 1; nada nuevo en Play Console ni TestFlight.
6. Si GitHub rechaza el dispatch en la rama, hacer merge y repetir con `--ref develop`.
   - Motivo: la doc dice que el dispatch contra otra ref vale «once a workflow has run at least once», y estos nunca han corrido.
7. Nunca `--ref develop` antes del merge: esa versión no conoce `dry_run` ni el guardián.

Hechos de GitHub verificados: el dispatch exige el fichero en la rama por defecto (`develop` ya lo tiene). El run usa la versión
del fichero de `--ref` («Branch or tag name which contains the version of the workflow file», manual de `gh workflow run`).

## Riesgos

- fastlane 2.242.0 trae más cambios (#30345: sube el binario que construyó gym) → `internal` y `beta` se prueban en la próxima subida local; `Gemfile.lock` es reversible.
- Ruby local más antigua de lo que pide fastlane 2.242.0 → `bundle update` lo avisa; CI usa Ruby 3.3.
- El ensayo no prueba la subida en sí → la primera publicación por tag es la primera subida desde CI; vigilarla.
- Un flujo publica y el otro falla con el mismo tag → reintentar solo el fallido con `--ref v4.2.0 -f dry_run=false` (D3).
- Si Play no devolviera los borradores, el versionCode saldría repetido → el ensayo lo muestra (AC12) antes de taggear.
- `xcargs` pone la versión también a los paquetes SPM → inocuo; la verificación del IPA cubre el caso contrario.
- La imagen `macos-26` puede retirar Xcode 26.6 → el ensayo lo detecta; se cambia la ruta en los dos flujos.
- Otra rama abierta puede tomar el mismo número de ADR → se asigna con `new-adr.sh` justo antes del PR.
