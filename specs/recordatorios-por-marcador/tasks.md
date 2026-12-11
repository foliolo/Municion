# Tareas — Recordatorios identificados por un marcador estable

- Spec: `specs/recordatorios-por-marcador/spec.md` · Plan: `specs/recordatorios-por-marcador/plan.md` · Log: `specs/recordatorios-por-marcador/journal.md`
- Estado: `implementado`

Rutas bajo `shared/src/{source set}/kotlin/al/ahgitdevelopment/municion/`. Checks con `./scripts/sdd/gradle-signal.sh`.
Tests con prefijo `#89 ACn` o `#89 Rn`; los 15 tests actuales de `LicenseRemindersTest` no se tocan.

## Fase 1 — Preparación

- [x] T1 `:shared:testAndroidHostTest` en verde antes de tocar código; resultado en `journal.md`

## Fase 2 — Refactor preparatorio (preserva el comportamiento)

- [x] T2 Caracterización en `androidHostTest/platform/CalendarReminderTest`: `#89 R1` fija la ventana del día (00:00–23:59:59, zona fija); compila tras T5 → R1
- [x] T3 `commonMain/platform/CalendarManager.kt`: `ReminderMatch` con la regla de hoy (día, título, notas); el port borra por `ReminderMatch` → R1
- [x] T4 `LicenseReminders` borra por `ReminderMatch`; `FakeCalendarManager` e `IosCalendarManager` filtran con `match.matches` → R1
- [x] T5 `androidMain`: `reminderDeleteSelection(match, zone)` junto a `reminderColumns`; T2 y los 15 tests verdes; commit propio → R1
- [x] T6 Caracterización en `commonTest/ui/forms/licencia/LicenciaFormStateTest`: `#89 R2` `toLicencia` y `fromLicencia` conservan el `syncId` → R2
- [x] T7 `LicenciaFormStateTest`: `#89 R2` `withSyncId` genera uno si está en blanco y conserva el existente (rojo) → R2
- [x] T8 `withSyncId(generate)`; `LicenciaFormViewModel.save()` lo aplica antes de subir la foto y `uploadPendingImage` usa ese `syncId`; commit propio → R2, AC1

## Fase 3 — Tests (rojo, salvo los marcados «verde hoy»)

- [x] T9 `commonTest/platform/ReminderMatchTest`: `#89 AC4` el marcador cuenta en cualquier posición; el de otra licencia, no → AC4
- [x] T10 `ReminderMatchTest`: `#89 AC4` las notas antiguas exactas cuentan; con texto extra o `null`, no; sin marcador, solo ellas → AC4
- [x] T11 `LicenseRemindersTest`: `#89 AC5` notas = descripción + `\n[tuarmeria:s-1]`; es el test dorado de D7 → AC5
- [x] T12 `LicenseRemindersTest`: `#89 AC1` crear con títulos en español, editar y borrar en inglés; solo quedan los avisos nuevos → AC1
- [x] T13 `LicenseRemindersTest`: `#89 AC2` avisos sin marcador y con título en español se borran con títulos en inglés → AC2
- [x] T14 `LicenseRemindersTest`: `#89 AC3` sin acceso, un calendario con avisos queda idéntico tras editar y borrar (verde hoy) → AC3
- [x] T15 `LicenseRemindersTest`: `#89 AC6` un evento del usuario y los avisos de otra licencia, el mismo día, siguen (verde hoy) → AC6
- [x] T16 `LicenseRemindersTest`: `#89 AC7` con `syncId`, dos avisos a las 9:00, días 0 y −30, títulos actuales (verde hoy) → AC7
- [x] T17 `CalendarReminderTest`: `#89 AC4` `reminderDeleteSelection` con marcador (LIKE o notas exactas) y sin él (solo notas exactas) → AC4
- [x] T18 `CalendarReminderTest`: `#89 AC4` el argumento de LIKE escapa `%`, `_` y `\` con `\` (D5) → AC4

## Fase 4 — Implementación (verde, luego refactor)

- [x] T19 `ReminderMatch(day, marker, legacyNotes)` con `matches(notes)` y KDoc en el port; el fake lo usa; T9–T10 verdes → AC4
- [x] T20 `LicenseReminders`: `reminderMarker`, notas con marcador, borrado sin títulos, fechas en una función privada; T11–T16 verdes → AC1, AC2, AC5, AC7
- [x] T21 `AndroidCalendarManager`: selección del plan en `reminderDeleteSelection`, KDoc de la clase sin «título»; T17–T18 verdes → AC1, AC2, AC4
- [x] T22 `IosCalendarManager.deleteEvents`: mismo predicado del día y `match.matches(it.notes)` → AC1, AC2, AC4
- [x] T23 KDoc de `Licencia.getDescripcionCalendario`: clave de los avisos antiguos, no se traduce (aviso para #64) → AC2

## Fase 5 — Validación

- [x] T24 `:shared:ktlintFormat`, luego `:shared:ktlintCheck` y `:shared:testAndroidHostTest` en verde
- [x] T25 Compilan `:shared:compileAndroidMain`, `:shared:compileKotlinIosSimulatorArm64` (`--rerun` si sale UP-TO-DATE) y `:androidApp:assembleDebug`
- [x] T26 `./scripts/sdd/spec-lint.sh recordatorios-por-marcador` sin errores ni avisos
- [x] T27 Sin strings ni composables nuevos (el marcador no es UI); sin ADR (D8); sin código de solo-QA (App Store 5.6)
- [ ] T28 Emulador Android con solo `WRITE_CALENDAR` y simulador iOS: crear, cambiar idioma, editar y borrar (necesita aprobación) → AC1, AC2

---
Presupuesto: 60 líneas, una línea por tarea. Esto es una checklist, no un log: la narrativa va a
`journal.md`.
