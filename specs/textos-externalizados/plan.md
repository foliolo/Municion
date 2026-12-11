# Plan — Textos de la UI externalizados

- Spec: `specs/textos-externalizados/spec.md`
- Estado: `implementado`

Resumen: Un tipo `UiText` (recurso + argumentos) sustituye a `String` en los estados de UI; los literales pasan a
`values/` (es) y `values-en/` (en), con plurales; dos pruebas de host vigilan AC1 y AC2. Antes, R1–R5 quitan código
muerto, sacan texto de datos y dominio y dan costura de test a la validación.

## Enfoque

Tipo común (`ui/UiText.kt`, nuevo):
- `data class UiText(val res: StringResource, val args: List<Any> = emptyList())`, con `@Composable resolve()`
  (`stringResource(res, *args)`) y `suspend load()` (`getString`). Igualdad por id del recurso: `Resource.equals`.
- Lo llevan `EntityUiState.Success/Error`, `FormUiState.Saved/Error`, `LoginUiState.Error`, `MigrationUiState.Error` y
  los errores de campo de los cuatro `*FormState` (`String?` → `UiText?`). `GuiaFormState.gastadoError: Int?` se queda.
- Ya cumplen AC3 y no cambian: `AccountSettingsViewModel` y `CompraFormState.saveBlocker` (`StringResource`).
  `CompraFormViewModel.save` deja de resolver con `getString` dentro del ViewModel.

ViewModels:
- Listas: `delete*` emite `Success(licencia_deleted…)` o `Error(error_delete)`; las claves `*_deleted` ya existen.
- Formularios: `Saved(*_saved | *_updated)`; un fallo pasa por `saveErrorMessage(throwable)` (R3): cupo →
  `error_insufficient_quota_detail(pedidas, disponible)`, guía → `error_guide_not_found_detail`, resto → `error_save`.
  Imagen → `error_image_upload`; validación → `error_check_fields` más los errores de campo de R5.
- `MainViewModel.SyncState.Error` pasa a `data object`; la excepción ya va a `CrashReporter`.
- `LoginViewModel` y `MigrationViewModel`: `credentialsError(...)` (R5) y `AuthError` → recurso (R4).

Pantallas y componentes, que resuelven con `stringResource`/`getString`:
- `MainScreen`: `sync_error`, plural `sync_items_to_review` y los dos avisos «crea primero una licencia/guía».
- Cuatro `*Screen`: snackbar con `UiText.load()`; `DataQualityBanner(count, message: PluralStringResource)`, un
  plural por entidad en lugar de `entityLabel` y la concatenación `"${entityLabel}s"`.
- `MunicionFAB` (`cd_add_*`); `ImagePickerField` (`option_camera`, `option_gallery`, `delete`, `image_none`; `label`
  sin valor por defecto); `DatePickerField` (`action_ok`).
- `LicenciaItem` y `LicenciaSelectionDialog` (`license_type_fallback`, `licencia_caduca`, estado de R3); `CompraItem`
  (plural `compra_units_short`); `TiradaItem` (`tirada_score_points` / `tirada_score_percent`, R3).
- Cuatro formularios y `MigrationScreen`: etiquetas a recursos; `TiradaFormScreen` «Máximo N» → `tirada_score_max`.
- `AccountSettingsScreen`: `provider_google` y `provider_apple` (D6).
- `onSaved: (String) -> Unit` de los formularios no cambia: la pantalla resuelve antes de llamarlo (PR-C lo usa).

Recursos: `values/strings.xml` y `values-en/strings.xml`. Unas 60 claves nuevas y 8 plurales; unas 45 existentes se
reutilizan. Correspondencia literal → clave en `journal.md`.

## Conocimiento reutilizable

- kmp-recipes `ui/i18n-compose-resources`: `values/` por defecto en español, `values-en/`, argumentos posicionales,
  `translatable="false"` para marcas. Se adapta: plurales, que la receta no cubre.
- Engram #613: en Munición `values/` es español y `values-en/` inglés; no existe `values-es/`.
- Precedentes del repo: `DeleteCompraOutcome.notice()` y `AccountSettingsViewModel` (`StringResource` en el VM),
  `GuiaFormState.withGastadoChecked` (validación pura), `ExportedSchema` (prueba de host que lee ficheros del módulo).
- `sdd-flow:kmp-platform-code`: el `reason` de R4 vive en común; los providers de plataforma solo lo rellenan.
  android-skills: ninguna aplica (sin cambios de API Android).

## Evaluación de diseño

- Punto de inserción: los estados de UI (`EntityUiState`, `FormUiState`, `*FormState`, `LoginUiState`, `SyncState`) llevan `String`.
- Señales: código muerto con texto (guardar/actualizar en VMs de lista) · texto de UI en datos y dominio · `mapError` busca
  nuestros propios textos en español · dos canales para un aviso en `CompraViewModel` · validación sin costura de test.
- Opciones:
  - A — in situ: `getString` en los VMs · coste S · deja `String` en los VMs (incumple AC3) y texto en datos.
  - B — R1–R5 y luego externalizar · coste M · riesgo: firmas que usa PR-C (mitigado: `onSaved` no cambia).
  - C — A ahora, B como deuda.
- Recomendación: B, porque AC3 obliga a cambiar los tipos igualmente y R1 evita traducir código sin llamadores.
- Refactors aprobados:
  - R1 Borrar código muerto: `save*/update*/create*` de los VMs de lista, sus dos casos de uso en `CompraViewModel` y `Tirada.descripcionCompleta`.
  - R2 `CompraViewModel`: el aviso de borrado viaja en `uiState`; se van `deleteNotice`, `consumeDeleteNotice` y su efecto.
  - R3 Texto fuera de datos y dominio: `estadoDescripcion`/`formatPuntuacion` a la UI; `InsufficientQuotaException`/`GuiaNotFoundException`.
  - R4 Errores de login por tipo: `auth/AuthError.kt` clasifica el `Throwable`; `SocialAuthUnavailableException` lleva `reason`.
  - R5 Validación pura: `validated()` en cada `*FormState` y `credentialsError()` para login y migración.

## Decisiones

- D1 Carpetas: `values/` español (por defecto) y `values-en/` inglés, como el repo, la receta y #613. La regla de oro 1
  de `reglas.md` dice lo contrario; no se cambia la estructura (nota en `journal.md`).
- D2 Un solo tipo, `UiText`. Descartados: `StringResource` suelto (pierde argumentos) y una jerarquía con plurales (los
  plurales los resuelve la pantalla, que tiene el número).
- D3 Errores técnicos: mensaje traducido genérico. `CrashReporter` ya registra los de repositorios, casos de uso y
  sync; el login no tiene `CrashReporter` y no se le añade (deuda).
- D4 Plurales con el elemento `plurals` y `pluralStringResource(res, n, n)`: el número se pasa también como argumento.
- D5 El español no cambia (AC4): se reutiliza una clave existente solo si su texto coincide con el literal de hoy; si
  no se usa en ningún sitio, se corrige su valor; si no, clave nueva. Única corrección: el singular del aviso de revisión.
- D6 Marcas: `provider_google`/`provider_apple` con `translatable="false"`, solo en `values/`; el inglés cae ahí.
- D7 Vigilancia: `UiLiteralsTest` y `StringsParityTest` en `androidHostTest`, que CI ya ejecuta. Descartado un script
  con paso nuevo en `build.yml`, que PR-C también edita. Excepción explícita: `// i18n-ignore: motivo` en la línea.
- D8 Previews nuevas: los cuatro `*ListContent` (con aviso de revisión), `DataQualityBanner` (1 y 3) e
  `ImagePickerField`. Formularios y migración no tienen contenido sin estado: deuda.
- D9 R4 conserva las clasificaciones de hoy; `reason` = `CANCELLED`, `NOT_CONFIGURED`, `UNAVAILABLE`. Los mensajes
  internos de las excepciones pasan a inglés, solo para logs.

## Áreas afectadas

- `:shared` `commonMain`: `ui/` (tipo, ViewModels, estados, pantallas, componentes), `auth/` (R4), `domain/usecase/`
  (excepciones de R3), entidades `Licencia` y `Tirada` (R3), `composeResources/values{,-en}/strings.xml`.
- `androidMain`/`iosMain`: solo `AndroidSocialAuthProvider` e `IosSocialAuthProvider` (R4). Sin `expect`/`actual` nuevos.
- DI: `CompraViewModel` pierde dos dependencias; `viewModelOf` lo absorbe sin tocar `Modules.kt`.
- Navegación: ninguna. UI: sin pantallas nuevas; el proyecto no usa Pencil.
- i18n: claves en `values/` y `values-en/` (D1). Targets: Android e iOS (cambian `commonMain` e `iosMain`).

## Estrategia de test

- `androidHostTest/ui/i18n/UiLiteralsTest`: AC1. Recorre `src/commonMain/kotlin/**/ui/**` hasta la primera `@Preview`
  de cada fichero, sin comentarios; falla con `fichero:línea` (heurística en `journal.md`).
- `androidHostTest/ui/i18n/StringsParityTest`: AC2 y AC5. Mismas claves traducibles y plurales en los dos ficheros,
  mismos argumentos `%n$`, y `one` y `other` en cada plural.
- `commonTest/ui/forms/FormValidationTest`: AC3 y R5. Campo vacío → su `UiText` en cada formulario; compra sobre cupo
  → `error_exceeds_quota(cupo)`; contraseña corta → `error_password_min_length(6)`.
- `commonTest/ui/forms/SaveErrorMessageTest`: AC6 y AC7 (R3). Cupo → detalle con argumentos; guía; resto → genérico.
- `commonTest/auth/AuthErrorTest`: AC8 y AC6 (R4). Mensajes de Firebase y `reason` → `AuthError` → recurso; lo
  desconocido → genérico.
- `commonTest/ui/licencias/LicenciaStatusTest`: AC5 (R3). Caducada, caduca en N días, activa.
- `SyncActionTest` cambia `SyncState.Error(message = …)` por `SyncState.Error`; mismas aserciones.
- `CompraDeleteNoticeTest`: sus casos intactos y uno nuevo, el mensaje de borrado de R2 (`notice()` o `compra_deleted`), AC9.
- `CompraUseCasesTest` sin cambios: las excepciones nuevas heredan de las de hoy (R3).
- En converge, leyendo: AC4 (cada literal borrado reaparece igual en `values/`) y AC9 en `ComprasScreen`.
- Dispositivo, no aprobado: Android e iOS en inglés y en español, con TalkBack y VoiceOver.
- Checks: los rápidos de los guardarraíles con `gradle-signal.sh`, incluido compilar iOS.

## Riesgos

- Falta una clave en `values-en/` → cae al español sin aviso → `StringsParityTest`.
- La heurística de AC1 deja pasar o marca de más → `// i18n-ignore` con motivo; converge revisa lo de fuera de `ui/`.
- La prueba de host lee de un directorio vacío y pasa → falla si no encuentra ficheros, como `ExportedSchema`.
- Soporte pierde el texto interno de los errores (AC6) → Crashlytics conserva la excepción.
- Conflictos con PR-B y PR-C, apiladas debajo (`strings.xml`, `MunicionTopBar`, formularios) → rebase y repetir las
  dos pruebas de host, que también vigilan el código de PR-C.
- Un formulario muestra el texto en el idioma de la composición anterior → `load()` se llama dentro del efecto que
  muestra el snackbar, nunca en el ViewModel.
