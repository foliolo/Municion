# Tareas — R8 en la build de release de Android

- Spec: `specs/r8-release/spec.md` · Plan: `specs/r8-release/plan.md` · Log: `specs/r8-release/journal.md`
- Estado: `implementado`

Ordenadas por dependencia. Builds de release aprobados; dispositivo no. Gradle con `./scripts/sdd/gradle-signal.sh`
salvo T2 y T11, que leen la salida. Medidas e informes van a `journal.md`.

## Fase 1 — Preparación

- [x] T1 Añadir `tmp/` a `.gitignore` (D7)
- [x] T2 Nombre real de la tarea del analizador: `./gradlew :androidApp:tasks --all | grep -i r8`; sin ella, otra ruta de la skill
- [x] T3 Línea base: `:androidApp:assembleRelease` sin cambios; tamaño del APK y de sus `classes*.dex` → AC9

## Fase 2 — Tests (rojo): guard

- [x] T4 Fixtures sintéticas en `scripts/test/r8-guard/fixtures/`: 11 rutas y 2 workers intactos, una ruta renombrada, un worker ausente → AC7
- [x] T5 `scripts/test/r8-guard-test.sh`: 0 con la intacta; ≠0 con cada fallo, sin mapping y sin rutas o workers; rojo sin guard → AC7

## Fase 3 — Implementación (verde)

- [x] T6 Crear `scripts/r8-guard.sh [mapping]` (D4): rutas de `NavRoutes.kt`, `*Worker` de `androidMain`; T5 en verde → AC4, AC5, AC7
- [x] T7 El guard falla si no lee ninguna ruta o worker; resuelve rutas desde su directorio, no desde el cwd → AC7
- [x] T8 Release de `androidApp/build.gradle.kts`: `isMinifyEnabled = true`, `isShrinkResources = true`, sin `TODO` (D1) → AC1
- [x] T9 `:androidApp:assembleRelease` con las reglas actuales; si R8 falla, `-dontwarn` puntuales de `missing_rules.txt` → AC1
- [x] T10 Existen `mapping.txt`, `usage.txt` y `configuration.txt` en `outputs/mapping/release/`; tamaño intermedio → AC1, AC9
- [x] T11 `./gradlew :androidApp:assembleRelease --dry-run` lista la subida a Crashlytics y T9 la completó; si no, D5 → AC3
- [x] T12 Primer informe del analizador (plan, *Método*) → AC6

## Fase 4 — Refactor R1 (preserva el comportamiento; commit propio)

- [x] T13 Caracterización: guard en verde con el mapping de T9; `mapping.txt` y `seeds.txt` copiados a `tmp/r8-antes/` → R1
- [x] T14 `seeds.txt` (o el mapping) de T9 conserva `Companion`/`INSTANCE` y `serializer()` de cada ruta → R1, AC4
- [x] T15 `shared/consumer-rules.pro` con la `-keepnames` de `Route` y su motivo; `consumerKeepRules` en `shared/build.gradle.kts` → R1
- [x] T16 `androidApp/proguard-rules.pro` según *Reglas* del plan; cada regla que queda dice por qué existe → R1, AC6
- [x] T17 `:androidApp:assembleRelease`; regla de `Route` en `configuration.txt`; guard verde; rutas y workers como en `tmp/r8-antes/` → R1, AC4, AC5
- [x] T18 Segundo informe sin «Quitar» ni «Acotar» sobre reglas propias; puntuaciones y tamaño final → AC6, AC9
- [x] T19 Claves de DTOs y entidades como literales en el dex (`unzip -p` + `strings`); `MunicionDatabase_Impl` sin renombrar → AC5
- [x] T20 Guard en rojo con una copia del mapping real con una ruta renombrada; en verde con el real → AC7

## Fase 5 — Fastlane

- [x] T21 `Fastfile`: `RELEASE_MAPPING` desde `ROOT_DIR`; `build_signed_apk` lo borra antes del build y llama al guard tras el APK → AC7
- [x] T22 `Fastfile`: `mapping: RELEASE_MAPPING` en `upload_apk_draft`, que sirve a las dos lanes (D3) → AC2
- [x] T23 `ruby -c androidApp/fastlane/Fastfile` en verde; guard verde lanzado desde `androidApp/fastlane/`; sin ejecutar lanes → AC2, AC7

## Fase 6 — Validación

- [x] T24 En verde: `:shared:ktlintCheck`, `:shared:testAndroidHostTest`, `:androidApp:assembleDebug`, `:androidApp:assembleRelease`
- [x] T25 `:shared:compileKotlinIosSimulatorArm64` en verde (cambió `shared/build.gradle.kts`)
- [x] T26 Strings y `@Preview`: no aplica, el cambio no toca UI
- [x] T27 ADR con `scripts/sdd/new-adr.sh` (D1, D2, D4), numerado tras el último rebase
- [ ] T28 Regresión en dispositivo (necesita aprobación, no concedida): checklist del plan al PR como No comprobado, con la subida real de AC2 → AC8
- [x] T29 `./scripts/sdd/spec-lint.sh r8-release` en verde; `Estado:` de los cuatro documentos al día
- [x] T30 `r8-guard-test.sh`: casos de mapping sobre el checkout falso con fuentes propias en `fixtures/`; uno nuevo, fuentes reales y mapping vacío, exige leer rutas y workers → AC7
- [x] T31 Paso `scripts/test/r8-guard-test.sh` en el job `ktlint` de `.github/workflows/build.yml` (sin build ni secretos), tras T30 → AC7

---
Presupuesto: 60 líneas, una línea por tarea. Esto es una checklist, no un log: la narrativa va a
`journal.md`.
