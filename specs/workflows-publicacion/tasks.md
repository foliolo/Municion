# Tareas — Workflows de publicación con ensayo

- Spec: `specs/workflows-publicacion/spec.md` · Plan: `specs/workflows-publicacion/plan.md` · Log: `specs/workflows-publicacion/journal.md`
- Estado: `implementado`

Sin Kotlin: no aplican `commonTest`, ktlint, strings ni `@Preview`. Ninguna tarea sube nada ni pide una subida real.
Lanes en local: solo con tag inválido, sin `.env`, sin credenciales y sin `CI` en el entorno.

## Fase 1 — Preparación

- [x] T1 Leer las recetas `build-release/ci-cd-github-actions` y `build-release/fastlane-release` (engram #5); diferencias a `journal.md`
- [x] T2 Línea base a `journal.md`: `ruby -v`, `bundle exec fastlane --version` (2.237.0) y `actionlint --version` si existe

## Fase 2 — Refactor preparatorio (preserva el comportamiento; un commit por R#)

- [x] T3 Caracterización a `journal.md`: `bundle exec fastlane lanes` en `androidApp/` e `iosApp/` y parámetros de gradle, supply, match, gym y pilot por lane → R1, R2
- [x] T4 Android: `next_version_code` (con su `rescue` de hoy), `build_signed_apk` y `upload_apk_draft`; los usan `internal` y `release_from_tag` → R1
- [x] T5 iOS: `archive_release_ipa(api_key:, build_number:, version_name:)` con `increment_*` si llegan, prebuild, match y `build_app`; lo usan `build`, `beta` y `release_from_tag` → R2
- [x] T6 `ruby -c` de los dos Fastfiles, `fastlane lanes` y parámetros iguales a T3; commit `refactor(fastlane): …` por R# → R1, R2

## Fase 3 — Tests (rojo)

- [x] T7 `iosApp/fastlane/test/altool_upload_result_test.rb` sin minitest (no está en `Gemfile.lock`): la salida de fastlane#30586 cuenta como éxito; rojo con 2.237.0 → AC3
- [x] T8 iOS en rojo: `RELEASE_TAG=v4.2.0-rc1 APP_STORE_CONNECT_API_KEY_ID= bundle exec fastlane ios release_from_tag` falla por la clave, no por el tag → AC8

## Fase 4 — Implementación (verde, luego refactor)

- [x] T9 `bundle update fastlane` a 2.242.0 y `bundle lock --add-platform x86_64-linux`; T7 en verde → AC3
- [x] T10 `min_fastlane_version("2.240.0")` en `iosApp/fastlane/Fastfile` → AC3
- [x] T11 Los dos `release_from_tag`: tag estricto `vMAJOR.MINOR.PATCH` antes de `setup_ci` y de cualquier red; T8 en verde → AC8
- [x] T12 Los dos `release_from_tag`: `dry_run` de la opción o de `RELEASE_DRY_RUN`; solo `false` exacto sube (D8) → AC1, AC5
- [x] T13 El ensayo hace credencial, número siguiente y firma, salta la subida e imprime versión y build → AC2, AC12
- [x] T14 Android: `next_version_code` sin `rescue`; `[].max.to_i + 1` ya da 1 con la pista vacía → AC9
- [x] T15 Android: `build_signed_apk` falla si no existe `androidApp-release.apk` → AC10
- [x] T16 iOS: `archive_release_ipa` pasa versión y build por `xcargs`, sin `increment_*` (D5) → AC11
- [x] T17 iOS: tras `build_app`, `get_ipa_info_plist_value` compara `CFBundleShortVersionString` y `CFBundleVersion`; si no cuadran, falla → AC11
- [x] T18 `internal` y `beta` siguen subiendo sin `dry_run`; parámetros iguales a T3 salvo T14–T17 → AC13
- [x] T19 `deploy-*.yml`: input `dry_run` (booleano, por defecto `true`), `run-name` de ensayo y `permissions: contents: read` → AC2, AC5
- [x] T20 `deploy-*.yml`: checkout sin `ref:`, con la ref del evento → AC6
- [x] T21 `deploy-*.yml`: `RELEASE_DRY_RUN: ${{ github.event_name == 'workflow_dispatch' && inputs.dry_run }}` → AC1, AC5
- [x] T22 `deploy-*.yml`: guardián antes de compilar; un dispatch con `dry_run` a `false` exige `github.ref` igual a `refs/tags/` + `tag` → AC7
- [x] T23 `deploy-*.yml`: secretos a fichero con `env:` y `printf '%s'`, cuenta de servicio con ruta absoluta, fuera `FASTLANE_ITC_TEAM_ID` → AC1, AC2
- [x] T24 `CLAUDE.md` «Releases»: tag, ensayo por `gh workflow run` con `dry_run` y comandos locales vigentes → AC4

## Fase 5 — Validación

- [x] T25 `ruby -c` de los dos Fastfiles; `bundle exec fastlane lanes` en `androidApp/` e `iosApp/`; `fastlane --version` da 2.242.0; T7 en verde
- [x] T26 `actionlint` de los dos flujos si está instalado; si no, `ruby -ryaml -e 'YAML.load_file(ARGV[0])'` de cada uno
- [x] T27 Sin credenciales: `RELEASE_TAG=4.2` en Android y `v4.2.0-rc1` en iOS fallan al validar el tag; Android solo tras T11 y T14 → AC8
- [x] T28 Revisión de AC5–AC7 (expresiones, guardián) y AC9–AC13 (lanes); resultado a `journal.md`
- [x] T29 ADR 0007 «Publicación por tag con ensayo manual» con `./scripts/sdd/new-adr.sh` (salió 0004, tomado en el sprint: renombrado) e índice
- [x] T30 `./scripts/sdd/spec-lint.sh workflows-publicacion` sin errores

## No comprobado (lo ejecuta el dueño; no son tareas del agente)

- AC2: `gh workflow run deploy-android.yml --ref feature/66-workflows-publicacion -f tag=v4.2.0 -f dry_run=true`
- AC2: `gh workflow run deploy-ios.yml --ref feature/66-workflows-publicacion -f tag=v4.2.0 -f dry_run=true`; pasos en `plan.md` § «Ensayo en CI (AC2)»
- AC1: la primera publicación por tag · AC13: la próxima subida local con `internal` y `beta`
