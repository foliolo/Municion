# Journal — Textos de la UI externalizados

Log de solo-añadir de esta feature. Nada aquí es normativo: lo son el spec, el plan y las tareas. Aquí
vive todo lo que si no los inflaría, para que sigan siendo baratos de releer. Los agentes lo leen por
secciones, nunca entero.

Añade las entradas al final de su sección. Nunca reescribas ni borres una anterior: táchala si resultó
ser incorrecta y di por qué.

## Descubrimiento

### 2026-12-10 — define (rama `feature/64-textos-externalizados`, apilada sobre PR-C → PR-B → #81)

Inventario verificado en esta rama (con los cambios de PR-B: `MunicionFAB` ya compara `Licencias::class`). PR-C
(`sugerencias-y-valoracion`) aún no tiene código: sus textos y `FeedbackUiState` llegarán con el rebase.

**Recursos.** `values/strings.xml` = español (374 claves), `values-en/strings.xml` = inglés (366: faltan solo las 8
`translatable="false"`). Sin `plurals` todavía. La regla de oro 1 de `.claude/sdd/reglas.md` dice «inglés en `values/`,
español en `values-es/`», al revés que el repo; #64 copia esa regla. Se sigue el repo (D1, engram #613, receta
`ui/i18n-compose-resources`). Candidato a corregir en `reglas.md`, fuera de este PR.

**Comprobado en la librería** (JetBrains `compose-multiplatform`, `Resource.kt`): `Resource.equals`/`hashCode` comparan
solo `id`, así que `assertEquals(Res.string.x, …)` y un `data class UiText` con `StringResource` funcionan en tests
(precedente: `CompraDeleteNoticeTest`). Plurales: `PluralStringResource`, `pluralStringResource(res, quantity, *args)` y
`getPluralString`; la cantidad elige la forma pero no rellena `%1$d`: hay que pasarla también como argumento (hilo de
Slack de Kotlin con `%d` sin sustituir).

**Código muerto (R1).** Sin llamadores: `LicenciaViewModel.saveLicencia/updateLicencia`, `GuiaViewModel.saveGuia/updateGuia`,
`TiradaViewModel.saveTirada/updateTirada`, `CompraViewModel.createCompra/updateCompra` (y por tanto sus dependencias
`CreateCompraUseCase`/`UpdateCompraUseCase`, que sí usa `CompraFormViewModel`). Las pantallas de lista solo llaman a
`delete*`. `Tirada.descripcionCompleta()` («en $localizacion») sin llamadores; `formatPuntuacion()` solo lo usa
`TiradaItem`. También muerto pero sin texto visible: `FirebaseAuthRepository.migrateFromLegacy` (deuda, abajo).

**Literal → clave.** ✓ = clave existente con el mismo texto; ~ = existe sin uso y se corrige su valor (D5); + = nueva.
- `ui/main/MainScreen.kt:116` «Error de sincronización: ${msg}» → + `sync_error` (sin el texto interno, AC6); `:118`
  «Sincronizado con N elementos por revisar» → + plural `sync_items_to_review`; `:170`/`:177` «No hay licencias/guías.
  Crea una … primero.» → + `snackbar_create_license_first` / `snackbar_create_guide_first` (`dialog_no_*_available`
  tiene otro texto).
- Cuatro `*Screen.kt:57-63` `showSnackbar(s.message)` y «Error: ${s.message}» → `UiText`; error → + `error_delete`.
  `entityLabel = "licencia"/"guía"/"compra"/"tirada"` → + plurales `data_quality_licencias|guias|compras|tiradas`.
- `components/DataQualityBanner.kt:56-65` construye «N licencias necesitan revisión: faltan datos por un bug anterior.
  Ábrelas y recréalas si la información no es correcta.»; en singular dice «Ábrelas» (se corrige a «Ábrela», D5).
- `components/MunicionFAB.kt:43-46` «Añadir licencia/guía/compra/tirada» → + `cd_add_license|guide|purchase|competition`.
- `components/ImagePickerField.kt:53` `label = "Foto"` (se quita el valor por defecto), `:104` «Sin foto» → +
  `image_none`, `:120` «Cámara» ✓ `option_camera`, `:124` «Galería» ✓ `option_gallery`, `:130` «Eliminar» ✓ `delete`.
- `components/DatePickerField.kt:87` «OK» → + `action_ok` («OK» también en español, D5).
- `licencias/LicenciaItem.kt:77` y `guias/LicenciaSelectionDialog.kt:45` «Licencia Tipo ${tipo}» → + `license_type_fallback`;
  `LicenciaItem.kt:155` `estadoDescripcion()` (entidad, R3): «Caducada» ✓ `license_status_expired`, «Activa» ✓
  `license_status_active`, «Caduca en N días» → + plural `license_expires_in_days`; `:157` «Caduca: ${fecha}» ✓ `licencia_caduca`.
- `compras/CompraItem.kt:143` «${unidades} uds.» → + plural `compra_units_short` («ud.»/«uds.»; en «rd»/«rds»).
- `tiradas/TiradaItem.kt:140` `formatPuntuacion()` «85 pts» / «85 %» → + `tirada_score_points` / `tirada_score_percent`.
- `settings/AccountSettingsScreen.kt:358-359` «Google»/«Apple» → + `provider_google`/`provider_apple` (no traducibles, D6).
- `auth/MigrationScreen.kt:76-123`: «Protege tu cuenta» +, texto de explicación +, «Email» ✓ `auth_email_label`,
  «Contraseña» ✓ `auth_password_label`, «Repite la contraseña» ✓ `auth_confirm_password_label`, «Vincular cuenta» +.
- `forms/licencia/LicenciaFormScreen.kt`: ✓ `label_license_photo`, `label_license_type`, `label_dni_license_number`,
  `label_issue_date`, `label_expiry_date`, `label_scale`, `label_category`, `label_subscriber_number`,
  `label_policy_number`, `label_age`; ~ `label_autonomous_community` («Comunidad autónoma»); + «Permiso de conducir».
- `forms/guia/GuiaFormScreen.kt`: ✓ `label_weapon_photo`, `label_weapon_type`, `marca`, `apodo`, `calibre`,
  `label_guide_number`, `label_weapon_number`, `label_custom_quota`, `label_annual_quota`, `label_spent_ammunition`;
  ~ `modelo` (hoy «Modelo  » con espacios); + «Segundo calibre» (compartida con compra).
- `forms/compra/CompraFormScreen.kt`: ✓ `calibre`, `marca`, `label_ammunition_type`, `peso_municion`, `unidades`,
  `fecha`; + «Foto de la compra», «Precio (€)», «Lugar de compra».
- `forms/tirada/TiradaFormScreen.kt`: ✓ `label_description`, `label_tirada_localizacion`, `label_category`,
  `lbl_modalidad_tirada`, `fecha`; + «Puntuación», + `tirada_score_max` («Máximo %1$d»).
- ViewModels de formulario. Errores de campo: ✓ `error_enter_license_number`, `error_enter_issue_date`,
  `error_enter_policy_number`, `error_valid_quota`, `error_valid_units`; ~ `error_enter_age` («Introduce la edad»),
  ~ `error_exceeds_quota` («Excede el cupo disponible (%1$d)»); + marca, modelo, apodo, calibre, número de guía,
  número de arma, tipo de munición, peso, precio, fecha, lugar de compra, descripción. Mensajes: + `error_check_fields`
  («Revisa los campos obligatorios»), + `error_image_upload`, + `error_save`; ✓ `licencia_saved|updated`,
  `guia_saved|updated`, `tirada_saved|updated`, `compra_updated`; ~ `compra_saved` (hoy «Compra creada exitosamente»).
  Excepciones de dominio: ✓ `error_insufficient_quota_detail`, ✓ `error_guide_not_found_detail` (R3).
- ViewModels de lista: ✓ `licencia_deleted`, `guia_deleted`, `compra_deleted`, `tirada_deleted`.
- `viewmodel/LoginViewModel.kt` y `MigrationViewModel.kt`: ✓ `error_passwords_not_match`, `error_invalid_email`,
  `error_enter_email`, `error_enter_password`; + `error_password_min_length` (%1$d). `mapError` (148-171): ✓
  `error_no_account`, `error_wrong_credentials`, `error_weak_password`, `error_account_exists`, `error_network`;
  ~ `error_too_many_attempts` («Inténtalo»); + cancelado, proveedor no configurado, no se pudo abrir, error genérico.
- `viewmodel/MainViewModel.kt:66` «Error de sincronización» como texto de `SyncState.Error` → objeto sin texto.

Claves con ~ comprobadas sin uso con `grep Res.string.<clave>` en `src/` (2026-12-10).

**Fuera de `ui/` con texto que se ve.** `Licencia.estadoDescripcion` y `Tirada.formatPuntuacion` (R3). Excepciones de
`CreateCompraUseCase:31,36` y `UpdateCompraUseCase:23,30` («Guía no encontrada», «Cupo insuficiente…») llegan a la
UI por `it.message` en los formularios (R3). Las de los providers sociales (`AndroidSocialAuthProvider:35,64,76,79,127`,
`IosSocialAuthProvider:59,107,131,151`) llegan por `mapError`, que además busca «No se pudo abrir» y «no está
configurado» en nuestros propios textos (R4). Se quedan, por ser datos o claves: `TolerantParsers` («Sin marca»…),
`Tirada.MODALIDAD_PRECISION`, `Licencia.getDescripcionCalendario` (notas del recordatorio; `deleteEvents` compara título
y notas en Android e iOS). Mensajes de `RevenueCatRemoveAdsManager` y `FirebaseAuthRepository`: solo logs.

**Heurística de `UiLiteralsTest` (D7).** Por cada `.kt` bajo `src/commonMain/kotlin/**/ui/**`: corta en la primera
línea con `@Preview`; ignora líneas de comentario (`//`, `*`, `/*`) y la que lleve `// i18n-ignore`; extrae literales
`"…"` (no `"""`); quita `${…}`, `$ident` y escapes; marca el literal si lo que queda tiene una letra y además un
espacio, una mayúscula o una letra no ASCII. Así pasan claves (`"data_quality_banner"`), ids (`"google.com"`) y
patrones en minúscula; caen «Foto», «OK», «Google», «${n} uds.» o «Licencia Tipo ${t}». Hoy necesitaría marcador:
`PRIVACY_POLICY_URL` (`AccountSettingsScreen.kt:274`, por la «M»). La prueba falla si no encuentra ficheros.

**Previews.** Faltan en los cuatro `*ListContent`, `DataQualityBanner`, `ImagePickerField`, `DatePickerField`, los
`*Item`, los formularios y `MigrationScreen`. Los formularios y `MigrationScreen` reciben el ViewModel: no hay función sin
estado que previsualizar (deuda). Los `*Item` se ven dentro de las previews de lista.

**Compatibilidad con PR-C.** Su plan usa `onSaved(getString(feedback_thanks))` y un `FeedbackUiState` propio con
`StringResource` (D7 de PR-C). Este plan no cambia `onSaved` ni toca `FeedbackUiState` (Q2). Su deuda «`FormUiState`
lleva texto literal» queda resuelta aquí; absorber `FeedbackUiState` se decide cuando exista su código.

### 2026-12-10 — implement T1: inventario tras el rebase sobre la rama final de PR-C (#91)

Reescaneado con la heurística de `UiLiteralsTest` (script local, mismo criterio). El inventario de arriba sigue valiendo;
solo cambian números de línea (`MunicionFAB.kt:47-50`, `AccountSettingsScreen.kt:385-386`, `PRIVACY_POLICY_URL` en
`:301`). Novedades:
- PR-C (`ui/forms/feedback/`): `FeedbackUiState` ya lleva `StringResource` y no se toca (Q2). La heurística marca
  `AppPlatform.displayName()` («Android», «iOS», marcas), `previewDevice` («Google Pixel 8», datos de preview declarados
  antes de la primera `@Preview`) y dos mensajes de excepción de `FeedbackFormViewModel` (`:73`, `:91`, solo para
  Crashlytics). Los cuatro llevan `// i18n-ignore` con motivo en T32; no hay texto visible nuevo que externalizar.
- Faltaba en el inventario: `CompraFormViewModel.kt:170` «Compra original no encontrada», mensaje de una
  `IllegalStateException` que hoy llega a la UI por `it.message`. Con T25 cae en `error_save`; el mensaje pasa a inglés
  con `// i18n-ignore` (solo log).
- Recursos tras PR-C: `values/` 397 claves (8 no traducibles), `values-en/` 389. Sin `plurals`.

### 2026-12-10 — implement T2: base tras el rebase

`:shared:testAndroidHostTest` (190 tests, 0 fallos) y `:shared:compileKotlinIosSimulatorArm64` en verde (desde caché).

## Hallazgos

### 2026-12-10 — los recordatorios de calendario dependen del idioma del dispositivo

`LicenseReminders.remindersFor` usa títulos traducidos (`calendar_event_expires_*`) y `deleteEvents` borra por título y
notas. Si el usuario cambia el idioma del sistema, editar o borrar la licencia no encuentra los recordatorios antiguos.
Previo a esta feature y fuera de alcance; candidato a issue (identificar el evento por un id, no por el texto).

### 2026-12-10 — tasks: el bug de los recordatorios queda fuera de este PR

Decisión del paso tasks. Los títulos ya salen de recursos hoy (`reminderTitles` en `di/Modules.kt`, de
`appstore-resubmission`): el fallo tras cambiar de idioma existe antes de #64. Las notas
(`Licencia.getDescripcionCalendario`, «Licencia Tipo N: …» en código) siguen fuera de alcance según el spec, y
`LicenseRemindersTest` («an unnamed licence uses its type and number as event notes») ya las fija. Por tanto #64 no
introduce regresión mientras no externalice título ni notas; el arreglo (borrar por un marcador estable) toca los
`deleteEvents` de Android e iOS y los eventos ya creados, y va en un issue aparte.

Riesgo concreto: T30 lleva «Licencia Tipo N» a `license_type_fallback` en la UI; la tentación es reutilizarlo en
`getDescripcionCalendario`, y eso sí rompería el borrado al cambiar de idioma. T36 lo vigila.

**Nota para converge.** El spec no tiene AC para «los recordatorios se siguen borrando»; T36 es una guardia de
validación sin traza. Converge comprueba T36 leyendo el diff y, si el usuario lo pide, propone un AC por `change`.

### 2026-12-10 — implement T3: plurales en CMP 1.12.2 (D4 confirmada)

Leído en `components-resources-1.12.2-sources.jar` (`PluralStringResources.kt`, `StringResourcesUtils.kt`):
- `@Composable pluralStringResource(resource: PluralStringResource, quantity: Int, vararg formatArgs: Any)` y
  `suspend getPluralString(resource, quantity, vararg formatArgs)` (más variantes sin argumentos y con `environment`).
- La cantidad solo elige la forma; el texto se rellena con `formatArgs` (`toString()` de cada uno) mediante
  `%(\d+)\$[ds]`. Así que `%1$d` exige pasar la cantidad otra vez: `pluralStringResource(res, n, n)`. D4 se queda.
- Si falta la categoría pedida cae a `OTHER` (`item.items[category] ?: item.items[OTHER]`): el `many` del español
  (millones exactos) sale de `other`. Basta con `one` y `other` en cada plural.
- Un `%` suelto no es un patrón (solo `%N$d`/`%N$s`), así que «85 %» puede ir tal cual en el recurso.

### 2026-12-10 — implement: desvíos del inventario y decisiones menores

- **Claves reutilizadas en vez de nuevas (D5).** `migration_title` («Actualización Requerida») y `label_price_eur`
  («Precio (EUR)») existían sin uso: se corrigen a «Protege tu cuenta» y «Precio (€)» en lugar de crear claves (el
  inventario las daba como +). El error genérico del login reutiliza `error_unknown` («Error desconocido»), también sin
  uso, en vez de una clave nueva. `StringsParityTest` fija los ocho valores corregidos (T11).
- **R4, clasificación.** Se conserva la de `mapError` salvo dos casos que hoy caían en «Error: <texto interno>»:
  «Apple solo está disponible en iOS» (Android, inalcanzable desde el login porque `isAppleAvailable = false`) pasa a
  `NOT_CONFIGURED`; «No se pudo obtener una credencial válida de Google» pasa a ser una `IllegalStateException` y sale el
  genérico. `AuthError.of` sigue reconociendo «not configured» en mensajes de terceros. `migrateFromLegacy` no reutiliza
  `AuthError`: devuelve otro tipo (`MigrationResult`) y no es trivial; la deuda de abajo sigue abierta.
- **Textos en español que cambian, todos por AC5–AC8.** Singulares: «1 licencia necesita revisión… Ábrela y
  recréala…», «Caduca en 1 día», «1 ud.», «Sincronizado con 1 elemento por revisar». Errores técnicos sin texto interno:
  «Error de sincronización», «Error al eliminar», «Error al guardar», «Error desconocido» (login). Cupo: «No puedes
  comprar N unidades. Solo tienes M de cupo disponible.»; guía perdida: «Error: La guía seleccionada ya no existe.».
- **`load()` antes de `resetUiState()`.** En los formularios el mensaje de `Saved` se resuelve antes de resetear: el
  reseteo cambia la clave del `LaunchedEffect` y cancelaría la corrutina antes de llamar a `onSaved`.
- **`UiLiteralsTest`.** Quita los `${…}` con llaves anidadas antes de buscar literales (así `"Error: ${m.ifBlank { "x" }}"`
  no se parte) y tiene un test de la propia heurística. Al escribirlo marcó exactamente las cinco líneas de PR-C de T1,
  más `PRIVACY_POLICY_URL` y la excepción interna de `CompraFormViewModel`: todas llevan `// i18n-ignore: motivo`.
- **ktlint.** `ktlintFormat` y `ktlintCheck` en la misma invocación informan de violaciones ya corregidas; se ejecutan
  por separado.
- **T36.** `git diff 59385b9..HEAD` no menciona `getDescripcionCalendario`, `reminderTitles`, `deleteEvents` ni
  `calendar_event_*`; `LicenseRemindersTest` sin cambios y en verde (15 casos).

## Deuda de diseño

### 2026-12-10 — formularios y migración sin contenido sin estado

`LicenciaFormScreen`, `GuiaFormScreen`, `CompraFormScreen`, `TiradaFormScreen` y `MigrationScreen` reciben su ViewModel
y pintan directamente: no admiten `@Preview` (regla del proyecto). Separarlos es un cambio por pantalla sin relación con
los textos. Disparador: el próximo cambio visual en un formulario.

### 2026-12-10 — `FirebaseAuthRepository.migrateFromLegacy` sin llamadores

Código de la migración v2.x sin uso que repite la clasificación de errores de Firebase por texto. No muestra texto, así
que se queda. Disparador: R4 en implement, si es trivial reusar `AuthError`, o una limpieza de `auth/`.

### 2026-12-10 — el login no registra errores desconocidos

`LoginViewModel` no tiene `CrashReporter`; tras AC6 el texto interno de un error desconocido ya no se ve en pantalla y
tampoco queda en Crashlytics (salvo los de Google, que registra el provider). Disparador: un informe de soporte de login.

### 2026-12-10 — claves antiguas sin uso en `strings.xml`

Muchas claves de la app nativa 3.x (contraseñas, pregunta de seguridad, `lbl_*`) siguen en los dos ficheros sin uso.
Borrarlas no es parte de #64. Disparador: una limpieza de recursos con un detector de claves sin uso.

### 2026-12-10 — permisos de iOS solo en español

`iosApp/iosApp/Info.plist:29-36` (`NS*UsageDescription`) está en español y no tiene `InfoPlist.strings` en inglés.
Fuera de `commonMain`. Disparador: issue aparte antes de 4.2.0.

## Cambios tras la aprobación

### <YYYY-MM-DD> — <qué cambió>

<Lo escribe el paso `change`: qué se movió, por qué y qué documentos se actualizaron.>

## Hallazgos de converge

### <YYYY-MM-DD>

<Lo escribe el paso `converge`: qué criterios se verificaron y contra qué ficheros, qué dijeron los
checks y qué huecos se añadieron a `tasks.md`.>

### 2026-12-10 — converge: convergido; un «debería» en inglés, T41

Diff revisado: `git diff feature/75-sugerencias-y-valoracion...HEAD` (21 commits, 68 ficheros). Rutas Kotlin
relativas a `shared/src/commonMain/kotlin/al/ahgitdevelopment/municion/`.

Checks (`gradle-signal.sh`): `:shared:ktlintFormat` sin cambios; `:shared:ktlintCheck`, `:shared:testAndroidHostTest`
(repetido con `--rerun`: 223 tests, 0 fallos), `:shared:compileAndroidMain`, `:shared:compileKotlinIosSimulatorArm64
--rerun` y `:androidApp:assembleDebug` en verde. Los dos avisos del compilador iOS (`IosSyncScheduler.kt:40,48`) son
previos. `spec-lint.sh textos-externalizados` sin avisos.

Criterios contra el código:
- AC1: `UiLiteralsTest` en verde. Fuera de `ui/`, con la misma heurística: `auth/` y los providers de
  `androidMain`/`iosMain` solo tienen mensajes internos en inglés que nunca llegan a pantalla (`AuthError.of` los
  clasifica; `SocialAuthUnavailableException` lleva `reason`); `domain/usecase/CompraExceptions.kt` igual; en `data/`
  quedan «Sin marca»/«Sin descripción» (`data/sync/TolerantParsers.kt`, fuera de alcance) y
  `GuiaRepository.kt:106` «Guía no encontrada» (excepción que acaba en `error_save`). `RevenueCatRemoveAdsManager`
  lanza mensajes en español, pero `AccountSettingsViewModel.kt:104,117` solo enseña `StringResource`. FAB y
  descripciones: `ui/components/MunicionFAB.kt:51-54`; `ImagePickerField.kt:113-139`; `DatePickerField.kt:88`.
- AC2: `StringsParityTest` (6 casos). `values/` solo añade claves y corrige ocho valores; las ocho (`modelo`,
  `error_exceeds_quota`, `error_enter_age`, `label_price_eur`, `label_autonomous_community`, `error_too_many_attempts`,
  `migration_title`, `compra_saved`) tenían 0 referencias en la rama base y su nuevo valor es el literal que se
  borra (comprobado literal a clave en cada hunk). Plurales `one`/`other` en los dos idiomas (CLDR: el `many` del
  español cae en `other`, T3). Argumentos: `%1$d`/`%2$d` iguales en los dos ficheros y en las llamadas
  (`pluralStringResource(res, n, n)` en `CompraItem.kt:145`, `DataQualityBanner.kt:56`, `LicenciaStatus.kt:34`,
  `MainScreen.kt:125`; `saveErrorMessage` pasa `(requested, available)` en ese orden, `ui/forms/FormUiState.kt:29`).
- AC3: `ui/UiText.kt:12`; `EntityUiState.kt:12,16`; `FormUiState.kt:18,22`; `LoginViewModel.kt:124`;
  `MigrationViewModel.kt:52`; errores de campo `UiText?` en los cuatro `*FormState`. Ningún ViewModel llama a
  `getString`. `onSaved: (String) -> Unit` intacto en los cinco formularios; el de sugerencias (PR-C) sigue
  resolviendo `feedback_thanks` en `FeedbackFormScreen.kt:42`. Test: `FormValidationTest` (10).
- AC4: emparejado cada literal borrado con la clave que lo sustituye en el mismo hunk: todos iguales salvo los cambios
  de AC5–AC8 que el journal ya lista. `StringsParityTest` fija las ocho correcciones.
- AC5: `ui/licencias/LicenciaStatus.kt:34`, `CompraItem.kt:145`, `DataQualityBanner.kt:56`, `MainScreen.kt:125`.
  Test: `LicenciaStatusTest`.
- AC6: `saveErrorMessage` (`FormUiState.kt:27`); `MainViewModel.kt:66,90`; `error_delete` en los cuatro VMs de lista
  (`GuiaViewModel.kt:71`, `CompraViewModel.kt:59`, `LicenciaViewModel.kt:63`, `TiradaViewModel.kt:59`); login `UNKNOWN`.
  Tests: `SaveErrorMessageTest`, `AuthErrorTest`.
- AC7: `domain/usecase/CreateCompraUseCase.kt:35`, `UpdateCompraUseCase.kt:29` → `FormUiState.kt:29`. En una edición
  «pedidas» es el incremento; solo se ve si el cupo cambia entre abrir y guardar, porque `CompraFormState.validated()`
  lo frena antes.
- AC8: `auth/AuthError.kt:34-49`; `Credentials.kt:34`; `LoginViewModel.kt:52,70,87,103`; `MigrationViewModel.kt:34`.
  Los dos cambios de clasificación (Apple en Android, credencial de Google sin token) están documentados en
  «Hallazgos»; el de Apple es inalcanzable desde el login. Test: `AuthErrorTest` (7).
- AC9: `CompraViewModel.kt:44,73`; `ComprasScreen.kt:58-70` enseña el `Success` del aviso igual que el de borrado; el
  `Loading` intermedio evita que dos avisos iguales seguidos se pierdan. Test: `CompraDeleteNoticeTest` (3, los dos
  previos intactos).
- R1–R5: commits `003f784`, `772b31d`, `384c9f1`, `422866e`, `bd4cf83`. Ningún test borrado ni debilitado: el único
  test previo que cambia es `SyncActionTest` (`SyncState.Error` sin mensaje, mismas aserciones).
- T36: el diff no toca `getDescripcionCalendario`, `reminderTitles`, `deleteEvents` ni `calendar_event_*`. Contra la
  rama de PR #90 (`origin/fix/89-recordatorios-por-marcador`), `git merge-tree` da un único conflicto, en
  `Licencia.kt`: se queda el KDoc del marcador de #90 y se borra `estadoDescripcion` (R3). `LicenciaFormViewModel`
  y `LicenciaFormState` se mezclan solos y el `save()` resultante es coherente (`withSyncId` tras validar).
- Heurística de `UiLiteralsTest`: sin falsos negativos en el código actual (los literales en minúscula de `ui/` son
  claves, ids y URLs; después de la primera `@Preview` de cada fichero solo hay previews). Siete `// i18n-ignore`,
  todos justificados: URL, dos marcas, datos de preview y tres mensajes de log. Punto ciego, sin caso hoy: un
  composable escrito después de una preview no se revisaría.

Hallazgo (debería): cuatro claves de 3.x que #64 reutiliza tienen un inglés que contradice su propio campo:
`calibre` «Diameter Bore» (`CompraFormScreen.kt:111`, `GuiaFormScreen.kt:142`) junto a «Enter the caliber» y «Second
caliber»; `marca` «Brand of the weapon» como marca de la munición (`CompraFormScreen.kt:141`); `apodo` «Nick» junto a
«Enter the nickname» (`GuiaFormScreen.kt:134`). Ninguna tenía uso antes de #64, así que cambiar su inglés no afecta a
nada más. → T41.

Estaría bien, sin tarea: `auth/AuthError.kt:17-29` guarda el `StringResource` en `auth/` y solo lo lee
`ui/viewmodel/Credentials.kt:34`; el precedente del repo (`DeleteCompraOutcome.notice()`) deja ese mapeo en `ui/`.

No comprobado: T40 (ver «Excepciones») y las `@Preview` nuevas renderizadas. Riesgos: el conflicto de `Licencia.kt` con
PR #90 y el rebase tras el squash de PR #91.

## Excepciones

<Lo que se deja sin hacer a sabiendas, con el motivo y qué lo desbloquearía. Los problemas previos del
repositorio que bloquean un check van aquí, para no confundirlos con deuda de esta feature. También los
checks de dispositivo que el usuario no aprobó, con el comando exacto.>

### 2026-12-10 — T40 sin ejecutar: dispositivo no aprobado

Revisión en Android e iOS, en inglés y en español, con TalkBack y VoiceOver. Sin aprobación para esta ejecución.
Comandos (con aprobación, cada uno con `SDD_DEVICE_APPROVED=1` delante):
- Android: `./gradlew :androidApp:installDebug`, luego `adb shell cmd locale set-app-locales al.ahgitdevelopment.municion --locales en-US`
  (y `es-ES`), recorrer listas, formularios, login y migración con TalkBack.
- iOS: compilar e instalar desde Xcode en el simulador y lanzar con
  `xcrun simctl launch booted al.ahgitdevelopment.municion -AppleLanguages "(en)"` (y `"(es)"`), con VoiceOver.
Tampoco se han visto las `@Preview` nuevas renderizadas (no hay Android Studio en esta sesión); compilan.

### 2026-12-10 — T41 cerrada (orquestador)

`StringsParityTest` fija el inglés de las tres etiquetas reutilizadas (`calibre` «Caliber», `marca` «Brand», `apodo`
«Nickname»). Visto en rojo por aserción; tras cambiar los tres valores de `values-en/strings.xml`, 224 tests en verde,
ktlint y `assembleDebug` OK. El español no cambia.
