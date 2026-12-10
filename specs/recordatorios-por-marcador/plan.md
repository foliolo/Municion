# Plan — Recordatorios identificados por un marcador estable

- Spec: `specs/recordatorios-por-marcador/spec.md`
- Estado: `implementado`

Resumen: Cada aviso lleva en sus notas el marcador `[tuarmeria:{syncId}]` y se borra por marcador o por sus notas
antiguas exactas, dentro de su día. Antes, R1 deja la regla de identificación en un solo sitio de commonMain y R2 da
`syncId` a la licencia nueva antes de guardarla.

## Enfoque

- `platform/CalendarManager.kt`: nuevo `ReminderMatch(day: LocalDate, marker: String?, legacyNotes: String)` con
  `fun matches(notes: String?): Boolean`: las notas contienen `marker`, o son exactamente `legacyNotes`.
- El port cambia `deleteEvents(event: ReminderEvent)` por `deleteEvents(match: ReminderMatch)`; KDoc con la regla.
  `insertEvent` y `ReminderEvent` no cambian.
- `domain/usecase/LicenseReminders.kt`:
  - `reminderMarker(syncId: String): String?` devuelve `[tuarmeria:{syncId}]`, o `null` con `syncId` en blanco (D6).
  - Notas al crear: `getDescripcionCalendario()` + `\n` + marcador; sin marcador, las de hoy.
  - Borrar (`schedule` con `previous` y `cancel`): dos `ReminderMatch`, día de caducidad y 30 días antes, con el
    marcador y `legacyNotes = getDescripcionCalendario()` de esa licencia. Borrar deja de leer los títulos.
  - Las fechas de crear y borrar salen de una sola función privada, para que no diverjan.
- iOS `IosCalendarManager.deleteEvents`: el mismo predicado del día; filtra con `match.matches(it.notes)`.
- Android `AndroidCalendarManager.deleteEvents`: un solo `contentResolver.delete` con la selección que devuelve la
  función pura `reminderDeleteSelection(match, zone)`, junto a `reminderColumns`:
  - con marcador: `DTSTART >= ? AND DTSTART <= ? AND (DESCRIPTION LIKE ? ESCAPE '\' OR DESCRIPTION = ?)`;
  - sin marcador: `DTSTART >= ? AND DTSTART <= ? AND DESCRIPTION = ?`.
  - Sin consulta previa: basta `WRITE_CALENDAR` (engram #585).
- Argumento de LIKE: `%` + marcador con `\`, `%` y `_` escapados con `\` + `%` (D5).
- `FakeCalendarManager.deleteEvents`: borra los eventos del día de `match.day` que cumplen `match.matches`.
- R2: `LicenciaFormState.withSyncId(generate: () -> String)`. `LicenciaFormViewModel.save()` lo aplica al empezar,
  antes de subir la foto; `uploadPendingImage` usa ese `syncId`. `LicenciaRepository` lo conserva (`ifBlank`).
- `Licencia.getDescripcionCalendario` no cambia. Su KDoc dirá que es la clave de los avisos antiguos y que no se
  traduce: #64 no debe usar ahí `license_type_fallback`.

## Conocimiento reutilizable

- engram #585: con solo `WRITE_CALENDAR`, borrado por selección y nunca consulta previa. Se mantiene tal cual.
- engram #605: los repositorios no se instancian en test; por eso R2 se prueba con una función pura del estado.
- Tal cual: `SyncIdGenerator.newSyncId`, `Licencia.syncId`, `FakeCalendarManager`, `FakeCrashReporter`,
  `LicenseRemindersTest`, y el patrón `reminderColumns` + `CalendarReminderTest` de #70 para la función de Android.
- kmp-recipes y android-skills: ninguna aplica (sin integración ni permisos nuevos). Este agente no puede cargar skills.

## Evaluación de diseño

- Causa raíz: el aviso se identifica por su texto visible, con título traducido, en `deleteEvents` de los dos actuals.
- Señales: duplicación (la regla vive en SQL, en el filtro de EventKit y en el fake) · identidad que depende del
  idioma · el `syncId` de una licencia nueva no llega a los avisos (solo se fija si hay foto).
- Opciones:
  - A — in situ: marcador en las notas y tres reglas nuevas · coste S · deja la regla triplicada y el fake sin garantía.
  - B — refactor primero: R1 y R2, luego el marcador en un solo sitio · coste M · riesgo bajo: un port, dos actuals.
  - C — A ahora, B registrado como deuda.
- Recomendación: B, porque la regla duplicada es justo lo que cambia, y sin R2 AC1 falla en licencias nuevas.
- Refactors aprobados:
  - R1 Regla única `ReminderMatch` en commonMain; el port borra por `ReminderMatch`; iOS y el fake la usan; Android la
    traduce con `reminderDeleteSelection`. Primero con la semántica de hoy: día, título y notas.
  - R2 El formulario fija el `syncId` al empezar a guardar (`LicenciaFormState.withSyncId`); foto, repositorio y
    avisos usan el mismo.

## Decisiones

- D1 Marcador `[tuarmeria:{syncId}]` en su propia línea al final de las notas. Descartadas: un campo oculto por
  plataforma (`CUSTOM_APP_URI` en Android, `URL` en iOS), porque son dos mecanismos, `URL` también se ve, y
  `CUSTOM_APP_URI` ofrece abrir la app con una URI que no maneja; guardar el id del evento en Room, porque pide
  migración y se pierde al reinstalar. El `syncId` es un UUID opaco: no añade datos a lo que ya muestran las notas.
- D2 Búsqueda dentro del día de cada aviso, en ambas plataformas, con las fechas de `previous` al editar y de la
  licencia al borrar. Descartada: buscar el marcador en todas las fechas en Android, porque EventKit limita cada
  búsqueda a cuatro años, y un contrato distinto por plataforma deja al fake sin un modelo único.
- D3 Compatibilidad (AC2): notas exactamente iguales a `getDescripcionCalendario()`, sin mirar el título. Descartada:
  título + notas de hoy (lo que propone el ticket), porque con otro idioma repite el bug en los avisos antiguos.
  Borra todo lo que borraba la regla de hoy, y más.
- D4 Un solo borrado con «marcador O notas antiguas». Descartado: «marcador y, si no hay, notas antiguas», porque son
  dos llamadas que dependen del recuento. Un aviso nuevo nunca tiene las notas antiguas exactas: lleva el marcador.
- D5 LIKE con `ESCAPE '\'` y el marcador escapado: la regla no depende de que el `syncId` sea un UUID. El LIKE de
  SQLite ignora mayúsculas ASCII; solo amplía a la misma licencia.
- D6 `syncId` en blanco: sin marcador, se crea y se borra como hoy. En producción no ocurre: R2 en el alta y el índice
  único de `sync_id` en la base de datos.
- D7 El formato del marcador queda congelado con un test dorado: cambiarlo dejaría huérfanos los avisos existentes.
- D8 Sin ADR: la decisión es local al calendario; el plan y el test dorado bastan.
- A1 Supuesto: «versión anterior» es 4.1.0. No se ha revisado si la app nativa (3.x, historial hasta `v3.3.0`) creaba
  avisos ni con qué notas.

## Áreas afectadas

- Módulos y paquetes: `:shared` — `platform/`, `domain/usecase/`, `ui/forms/licencia/`, y
  `data/local/room/entities/Licencia.kt` (solo KDoc).
- Source sets:
  - commonMain: `ReminderMatch`, firma del port, marcador y notas en `LicenseReminders`, `withSyncId` y `save()`.
  - androidMain: `AndroidCalendarManager.deleteEvents` y `reminderDeleteSelection`.
  - iosMain: `IosCalendarManager.deleteEvents`.
- expect/actual y ports: sin `expect` nuevos. Port `CalendarManager` con `deleteEvents(ReminderMatch)`; fake adaptado.
- Capas: domain (regla y caso de uso) · presentation (estado y ViewModel del formulario de licencia).
- DI (Koin): sin cambios.
- Navegación: ninguna.
- UI y diseño: sin UI. El proyecto no usa Pencil.
- i18n: ninguna. El marcador no es texto de UI: no se externaliza ni se traduce.
- Base de datos: sin cambio de esquema.
- Targets: Android e iOS simulador (cambian commonMain e iosMain).

## Estrategia de test

- Nombres con prefijo `#89 ACn` o `#89 Rn`: los `ACn` sueltos de `LicenseRemindersTest` son de otro spec.
- commonTest `platform/ReminderMatchTest` (AC4):
  - el marcador cuenta en cualquier posición (otra línea, texto añadido por el calendario);
  - las notas antiguas exactas cuentan; con texto extra, no; notas `null`, no;
  - el marcador de otra licencia no cuenta; con marcador `null`, solo las notas antiguas.
- commonTest `LicenseRemindersTest`, con `FakeCalendarManager` y títulos que cambian entre llamadas:
  - AC1: crear con títulos en español; editar y borrar con títulos en inglés; solo quedan los avisos nuevos.
  - AC2: avisos antiguos (sin marcador, título en español) se borran con títulos en inglés.
  - AC3: sin acceso, un calendario con avisos queda idéntico tras editar y borrar.
  - AC5: notas = descripción + `\n[tuarmeria:s-1]`; es el test dorado de D7.
  - AC6: un evento del usuario y los avisos de otra licencia, el mismo día, siguen.
  - AC7: con `syncId`, dos avisos a las 9:00, días 0 y −30, con los títulos actuales. Los tests existentes siguen
    verdes sin tocarlos (sus licencias tienen `syncId` en blanco, D6).
- commonTest `ui/forms/licencia/LicenciaFormStateTest` (R2): `withSyncId` genera uno si está en blanco y conserva el
  existente.
- androidHostTest `platform/CalendarReminderTest` (junto a #70): `reminderDeleteSelection` con y sin marcador, ventana
  del día en una zona horaria fija, y escape de `%`, `_` y `\`.
- Dispositivo, solo con aprobación (no aprobado en este sprint): emulador Android con solo `WRITE_CALENDAR` y
  simulador iOS; crear, cambiar el idioma, editar y borrar.
- Checks rápidos: `:shared:compileAndroidMain`, `:shared:compileKotlinIosSimulatorArm64`, `:shared:testAndroidHostTest`,
  `:shared:ktlintCheck`, `:androidApp:assembleDebug`.

## Riesgos

- La selección con LIKE no se ha probado contra el proveedor real → mismo borrado por selección que #585; dispositivo
  con aprobación.
- Un servicio de calendario (Google, Exchange, iCloud) reescribe las notas → se busca el marcador contenido, no exacto
  ni al final. Si un servicio lo quitara, el aviso quedaría como hoy.
- El usuario borra la línea del marcador → ese aviso ya no se encuentra; aceptado.
- Rama apilada sobre PR #80 → posible conflicto en `AndroidCalendarManager.kt` y `CalendarReminderTest.kt`; rebase
  sobre `develop` tras su merge.
- #64 traduce `getDescripcionCalendario` → su KDoc nuevo y el test existente que fija «Licencia Tipo 3: D-1».
