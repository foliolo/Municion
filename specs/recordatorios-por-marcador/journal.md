# Journal — Recordatorios identificados por un marcador estable

Log de solo-añadir de esta feature. Nada aquí es normativo: lo son el spec, el plan y las tareas. Aquí
vive todo lo que si no los inflaría, para que sigan siendo baratos de releer. Los agentes lo leen por
secciones, nunca entero.

Añade las entradas al final de su sección. Nunca reescribas ni borres una anterior: táchala si resultó
ser incorrecta y di por qué.

## Descubrimiento

### 2026-12-10 — define

Raíz: `shared/src/commonMain/kotlin/al/ahgitdevelopment/municion/`. Rama `fix/89-recordatorios-por-marcador`, apilada
sobre `fix/70-avisos-calendario-android` (PR #80: fila `Reminders` + `HAS_ALARM` al insertar en Android).

**Camino de los datos**

- Alta y edición: `ui/forms/licencia/LicenciaFormViewModel.save()` (l. 95-151) → `LicenciaRepository.saveLicencia` o
  `updateLicencia` → si va bien, `licenseReminders.schedule(licencia, previous = original)` y `original = licencia`.
  `original` se carga en `initialize` desde Room (con `syncId`).
- `LicenciaFormState.toLicencia()` (l. 42-60): `nombre = null` siempre, así que las notas de los avisos creados desde el
  formulario son «Licencia Tipo N: NUM». `syncId` sale del estado.
- `syncId` de una licencia nueva: en blanco en el estado salvo que haya foto (`uploadPendingImage`, l. 161-162, lo
  genera y lo guarda en el estado). `LicenciaRepository.saveLicencia` (l. 43-59) lo genera con `ifBlank`, pero
  devuelve `rowId` y el VM lo descarta (`.map { }`): los avisos de una licencia nueva no conocen su `syncId`. → R2.
- Tras `FormUiState.Saved`, `LicenciaFormScreen` (l. 72-76) vuelve a la lista: no hay segundo guardado en la misma
  sesión del formulario, así que fijar el `syncId` antes no cambia nada más.
- Borrado: `ui/viewmodel/LicenciaViewModel.deleteLicencia` (l. 45-50) → `licenseReminders.cancel(licencia)` con la
  licencia de la lista (de Room, con `syncId`). `sync_id` tiene índice único en `licencias`.
- `domain/usecase/LicenseReminders.kt`: `remindersFor` arma dos `ReminderEvent` (09:00, día de caducidad y −30) con
  `titles()` y `getDescripcionCalendario()`; `update` pide acceso solo si hay que insertar, borra y luego inserta;
  `bestEffort` captura y registra en Crashlytics.
- Títulos: `di/Modules.kt` l. 110-117 (`reminderTitles` con `getString`). `values/`: «Tu licencia caduca hoy», «Tu
  licencia caduca dentro de un mes»; `values-en/`: «Your license expires today», «… in one month».
- `Licencia.getDescripcionCalendario()` (l. 102): `"${nombre ?: "Licencia Tipo $tipo"}: $numLicencia"`, sin traducir.

**Adaptadores**

- Android `platform/AndroidCalendarManager.kt` l. 58-72: un `delete` con `DTSTART` en el día + `TITLE = ?` +
  `DESCRIPTION = ?`. El comentario y engram #585 explican por qué no hay consulta (solo `WRITE_CALENDAR`).
  `insertEvent` (l. 35-56) inserta en el calendario 1 y añade la fila de `Reminders` (#70, `reminderColumns`).
- iOS `platform/IosCalendarManager.kt` l. 73-91: `predicateForEventsWithStartDate` del día, `eventsMatchingPredicate`,
  filtro por `title` y `notes` (las `notes` de `EKEvent` son anulables), `removeEvent` sin mirar el error.
- `commonTest/fakes/FakeCalendarManager.kt`: copia la regla (día, título, notas). Tercera copia de la regla.
- Tests: `LicenseRemindersTest` (15 tests, ACs de `appstore-resubmission`; licencias con `syncId` en blanco).
  `androidHostTest/platform/CalendarReminderTest.kt` prueba `reminderColumns`; las constantes de `CalendarContract` se
  pueden usar en host test.

**Reutilizable / consultado**

- engram (municion y transversal): #585 (borrado por selección con `WRITE_CALENDAR`), #605 (repositorios no
  instanciables en test). El resto son logs de build (#572-#577, #589).
- Sin receta de kmp-recipes ni skill de android-skills para CalendarContract/EventKit; no cargadas (el agente no tiene
  herramienta de skills).

### 2026-12-10 — tasks

- Llamadores del port antes de cambiarlo: `deleteEvents` solo en `LicenseReminders`, `AndroidCalendarManager`,
  `IosCalendarManager` y `FakeCalendarManager`; no hay más implementaciones de `CalendarManager`.
  `getDescripcionCalendario` solo se llama desde `LicenseReminders`.
- `LicenseRemindersTest` construye su instancia con `{ TITLES }` fijo: los tests `#89` con títulos que cambian entre
  llamadas usan su propia instancia con una lambda mutable, sin tocar los 15 existentes.
- R1: la selección de Android vive dentro de `deleteEvents`; su caracterización (T2) solo compila tras extraer
  `reminderDeleteSelection` (T5). Fija solo la ventana del día, que el arreglo conserva, para no reescribirla después.
- R1 deja `ReminderMatch` con la forma de hoy (día, título, notas); T19 la cambia a marcador + notas antiguas.
- R2: `save()` no tiene test (ViewModel no instanciable en test, engram #605); `withSyncId` sí. AC1 para una licencia
  recién creada depende de T8 sin test automático del cableado.
- `IosCalendarManager` no tiene test ejecutable (`iosSimulatorArm64Test` no enlaza): solo compilación (T25) y T28.
- `spec-lint.sh` no ejecutado en tasks (el agente no tiene shell); presupuesto y trazas contados a mano.

## Hallazgos

### 2026-12-10 — enfoques descartados en define

- `Events.CUSTOM_APP_URI`/`CUSTOM_APP_PACKAGE` (Android) como marcador oculto: escribible con `WRITE_CALENDAR`, pero
  Google Calendar muestra un enlace para abrir la app con esa URI, que la app no maneja; e iOS no tiene equivalente
  oculto (`EKEvent.URL` se ve en el detalle). Dos mecanismos frente a uno común en las notas.
- `SYNC_DATA*` y `ExtendedProperties`: solo los escribe un sync adapter.
- Guardar `eventIdentifier`/id del evento en Room: migración, se pierde al reinstalar y no sirve entre dispositivos.
- Títulos de todos los idiomas para el borrado antiguo: `ResourceEnvironment` de Compose Resources no parece tener
  constructor público (no verificado); D3 hace innecesarios los títulos al borrar.
- Búsqueda sin fecha: EventKit acota `predicateForEventsWithStartDate:endDate:calendars:` a cuatro años por
  predicado (guía archivada de Calendar Store de Apple y respuestas de Stack Overflow; la referencia actual no lo
  dice). Android podría hacerlo con LIKE sin ventana, pero rompería el contrato común (D2).
- `CalendarProvider2.delete` sobre `Events.CONTENT_URI` resuelve la selección con una consulta interna a la vista de
  eventos, así que cualquier `WHERE` válido (incluido `LIKE … ESCAPE`) sirve. De memoria del código AOSP; no verificado
  en esta sesión ni en dispositivo.

### 2026-12-10 — implement

- T1 base: `:shared:testAndroidHostTest` en verde antes de tocar código, 99 tests y 0 fallos en 9 clases (incluidos
  los 15 de `LicenseRemindersTest` y `#70 AC1` de `CalendarReminderTest`).
- R1: `reminderDeleteSelection` devuelve `ReminderDeleteSelection(selection, args: List<String>)`, testable sin
  `ContentResolver`; `AndroidCalendarManager` pasa `args.toTypedArray()`. La conversión a milisegundos queda en una
  función privada de fichero con la zona como parámetro, y la usa también `insertEvent`.
- R1: el test `#89 R1` crea el `ReminderMatch` con un helper (`matchOn(day)`): T19 cambia la forma del constructor y
  solo se toca ese helper, no lo que el test afirma (la ventana del día).

- R2: `withSyncId` se vio en rojo con un stub que devolvía el estado sin cambios (falla «a new licence gets a syncId»,
  no por compilación). `save()` lo aplica justo después de `Saving`, antes de leer el usuario y de subir la foto;
  `uploadPendingImage` ya no genera ni guarda un `syncId` propio. Un reintento tras un fallo reutiliza el mismo.
- `compileKotlinIosSimulatorArm64` sale UP-TO-DATE tras `ktlintFormat` aunque cambie commonMain: se repite con
  `--rerun` para ver la compilación de verdad.

- T14–T16 (AC3, AC6, AC7) pasaron antes del arreglo y van en un commit `test(calendar)` propio, para que fijen el
  comportamiento a través del cambio. AC6 usa como otra licencia `syncId = "s-10"`: el corchete de cierre del marcador
  evita que `[tuarmeria:s-1]` sea subcadena de `[tuarmeria:s-10]`.
- Rojo de T9–T13 y T17–T18: primero el cambio de forma de `ReminderMatch(day, marker, legacyNotes)` con
  `matches = false` y la selección de Android sin título (stub). Rojo por aserción, no por compilación, en todos los
  casos positivos; los negativos («otro marcador», «texto extra o `null`», «sin marcador, solo notas exactas» en
  Android) pasaban con el stub. El stub rompía de paso los borrados de los tests existentes; no se commiteó.
- AC1 y AC2 con borrado ya pasaban con el stub intermedio de `LicenseReminders` (notas exactas, marcador `null`):
  quitar el título del borrado basta para el cambio de idioma en avisos sin marcador. AC1 al editar y AC5 necesitaron
  el marcador en las notas.
- `LicenseReminders`: `reminderDays` (par de fechas) alimenta crear (`remindersFor`) y borrar (`matchesFor`); borrar
  ya no lee los títulos. `reminderMarker` es privado en el companion, con el formato congelado en su KDoc.
- Android: `escapeLike` escapa primero `\` y luego `%` y `_`; la cláusula es `LIKE ? ESCAPE '\'`. Sin marcador, la
  selección es solo `DESCRIPTION = ?`.
- 119 tests en verde tras el arreglo (99 de base + 20 nuevos); los 15 de `LicenseRemindersTest` sin tocar (el fichero
  solo tiene líneas añadidas frente a `0bdc094`).

- Validación (T24–T27): `ktlintCheck`, `testAndroidHostTest` (119 en verde), `compileAndroidMain`,
  `compileKotlinIosSimulatorArm64 --rerun` y `:androidApp:assembleDebug` en verde; `spec-lint` sin avisos. Sin strings,
  composables, ADR ni código de solo-QA en el diff.
- T28 (dispositivo) sin ejecutar: no aprobado. Queda pendiente con la skill `verify-on-device`: emulador Android con solo
  `WRITE_CALENDAR` y simulador iOS; crear una licencia, cambiar el idioma del sistema, editar la caducidad y borrar.
  La selección con `LIKE … ESCAPE` no se ha probado contra el proveedor de calendario real.

## Deuda de diseño

### 2026-12-10 — avisos con fechas que cambiaron fuera de este dispositivo

Los avisos se buscan solo en los días de las fechas conocidas (D2). Si la caducidad cambia en otro dispositivo y llega
por sync, los avisos de este dispositivo quedan en sus fechas antiguas y no se encuentran. Arreglo posible: buscar por
marcador sin fecha (Android) y por ventanas de cuatro años (iOS). Disparador: quejas de avisos huérfanos tras editar en
otro dispositivo, o el día que los avisos se sincronicen entre dispositivos.

## Cambios tras la aprobación

### <YYYY-MM-DD> — <qué cambió>

<Lo escribe el paso `change`: qué se movió, por qué y qué documentos se actualizaron.>

## Hallazgos de converge

### <YYYY-MM-DD>

<Lo escribe el paso `converge`: qué criterios se verificaron y contra qué ficheros, qué dijeron los
checks y qué huecos se añadieron a `tasks.md`.>

### 2026-12-10

Revisado sobre `4f65745`, con el diff `origin/fix/70-avisos-calendario-android...HEAD`. La base (PR #80) no se trata
como alcance de este spec. Veredicto: convergido; no se añaden tareas.

- Checks, con `gradle-signal.sh`, todos en verde:
  - `:shared:ktlintCheck` y `:shared:compileAndroidMain`.
  - `:shared:testAndroidHostTest --rerun`: 119 tests y 0 fallos. Este spec aporta 20: `ReminderMatchTest` 5,
    `LicenseRemindersTest` 8 (los 15 previos siguen sin tocar), `CalendarReminderTest` 4 y `LicenciaFormStateTest` 3.
  - `:shared:compileKotlinIosSimulatorArm64 --rerun`: compila. Hay 6 avisos previos, ninguno en ficheros de este diff.
  - `:androidApp:assembleDebug`.
  - `./scripts/sdd/spec-lint.sh recordatorios-por-marcador`: ok, sin avisos.
- Trazabilidad (rutas bajo `shared/src/<source set>/kotlin/al/ahgitdevelopment/municion/`):
  - AC1: `LicenseReminders.kt:63` (notas con marcador) y `:71` (borrado por marcador con las fechas de `previous` o de
    la licencia borrada). Para una licencia recién creada, R2 lo cubre. Tests: `#89 AC1` (2).
  - AC2: `matchesFor` pasa `legacyNotes = getDescripcionCalendario()` y no mira el título. Tests: `#89 AC2` (2).
  - AC3: `LicenseReminders.kt:54`, sin cambios. Test: `#89 AC3`.
  - AC4: `CalendarManager.kt:23`, `AndroidCalendarManager.kt:94-116` e `IosCalendarManager.kt:84`. Tests:
    `ReminderMatchTest` (5) y `CalendarReminderTest` (3).
  - AC5 y D7: `LicenseReminders.kt:102`. El test dorado `#89 AC5` fija `Licencia D: D-1\n[tuarmeria:s-1]`.
  - AC6: test `#89 AC6`. Cubre el evento del usuario, las notas con texto extra y el prefijo `s-1` frente a `s-10`.
  - AC7: `remindersFor` y `reminderDays` (`LicenseReminders.kt:78`). Test: `#89 AC7`.
  - R1: el port borra por `ReminderMatch`, y el fake (`FakeCalendarManager.kt`) e iOS usan `matches`. Android lo
    traduce en `reminderDeleteSelection`. R2: `LicenciaFormState.withSyncId`, más `LicenciaFormViewModel.kt:125`.
- Selección de Android:
  - El literal Kotlin `'\\'` da exactamente una barra en SQL (`ESCAPE '\'`). `escapeLike` escapa primero `\` y luego
    `%` y `_`.
  - Verificado con el `sqlite3` 3.54 del host (no es un dispositivo), con la misma selección y los mismos argumentos
    sobre una tabla temporal. Encuentra el marcador en cualquier posición y las notas antiguas exactas. Deja fuera el
    `s-10` de otra licencia, las notas antiguas con texto extra, el evento fuera de la ventana y las notas `NULL`.
  - También encuentra `[TUARMERIA:S-1]`: `LIKE` no distingue mayúsculas ASCII. Está documentado, y los `syncId` son
    hexadecimal en minúsculas (`SyncIdGenerator`), así que solo amplía a la misma licencia. El patrón escapado solo
    encuentra el literal `[t%a_b\c]`.
  - No hay consulta previa: solo `contentResolver.delete` (`AndroidCalendarManager.kt:65`), con `WRITE_CALENDAR`.
    Contra el proveedor real sigue sin probar (T28).
- R2 en `save()`: `withSyncId` (`:125`) va antes de `uploadPendingImage` (`:127`) y de `toLicencia` (`:128`). La foto
  usa `_state.value.syncId` (`:164`), el repositorio lo conserva (`LicenciaRepository.kt:50`, `:68`) y los avisos
  reciben esa misma `licencia` (`:141`). Al editar, `fromLicencia` conserva el `syncId` y `withSyncId` no lo cambia
  (`LicenciaFormStateTest`). El orden dentro del ViewModel no tiene test (engram #605); se comprobó leyendo el código.
  Si falla la subida y se reintenta, se reutiliza el mismo id.
- #64: el aviso está en el KDoc de `Licencia.kt:101-105`. La rama `feature/64-textos-externalizados` (hoy solo tiene
  documentos) vigila `getDescripcionCalendario` con su T36. Su `journal.md` aún dice que `deleteEvents` compara el
  título, algo que deja de ser cierto con este cambio. Su converge debe comprobar T36 contra `ReminderMatch`.
- Diseño: sin `shortcut:` ni `runBlocking`/`GlobalScope`. No hay tests debilitados: las únicas líneas de test
  borradas son el contrato del fake, que se sustituye por `ReminderMatch`. R1 y R2 están hechos. No hay UI, strings
  ni previews que añadir.
- Sin ejecutar: T28 (dispositivo), por falta de aprobación. Sigue en `## Excepciones`.

## Excepciones

### 2026-12-10 — define

- Dispositivo no aprobado en este sprint: emulador Android con solo `WRITE_CALENDAR` y simulador iOS (crear una
  licencia, cambiar el idioma del sistema, editar la caducidad y borrar). Lo desbloquea un sí explícito del usuario
  para esa ejecución (skill `verify-on-device`).
- `spec-lint.sh` no se pudo ejecutar en define (el agente no tenía shell); presupuestos contados a mano.
