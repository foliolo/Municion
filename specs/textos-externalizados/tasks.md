# Tareas — Textos de la UI externalizados

- Spec: `specs/textos-externalizados/spec.md` · Plan: `specs/textos-externalizados/plan.md` · Log: `specs/textos-externalizados/journal.md`
- Estado: `implementado` (gates de define y tasks preaprobados por el propietario el 2026-12-10; transmitido por el orquestador; T40 pendiente de dispositivo; converge añadió T41, hecha)

Tests primero; su nombre cita el `AC#` o `R#`. Rutas = source set + paquete (`commonTest/ui/forms/` está en
`shared/src/commonTest/kotlin/al/ahgitdevelopment/municion/ui/forms/`). Gradle con `./scripts/sdd/gradle-signal.sh`;
mientras `UiLiteralsTest` siga en rojo, `:shared:testAndroidHostTest --tests` con los tests de la tarea.

## Fase 1 — Preparación
- [x] T1 Rebasar sobre la rama final de PR-C y reverificar el inventario de literales: PR-C añade el formulario de sugerencias, sus recursos y `FeedbackUiState` (no cambia, Q2); diferencias a `journal.md`
- [x] T2 Base tras el rebase: `:shared:testAndroidHostTest` y `:shared:compileKotlinIosSimulatorArm64` en verde; anotarlo en `journal.md`
- [x] T3 Spike en las fuentes de CMP 1.12.2: firma de `pluralStringResource(res, quantity, *args)` y `getPluralString`, si `%1$d` exige pasar otra vez la cantidad y si el `many` del español cae a `other`; confirma o ajusta D4 en `journal.md` → AC5

## Fase 2 — Refactor preparatorio (commit propio por R#) · check: `:shared:compileAndroidMain` y los tests de la fase
- [x] T4 Borrar `save*/update*/create*` de los cuatro VMs de lista, los dos casos de uso de `CompraViewModel` y `Tirada.descripcionCompleta`, tras confirmar que no tienen llamadores → R1
- [x] T5 `commonTest/ui/licencias/LicenciaStatusTest`: caducada, caduca en N días y activa, con los umbrales de hoy de `Licencia.estadoDescripcion` (rojo) → R3, AC5
- [x] T6 Estado de licencia y puntuación de tirada salen de `Licencia.kt` y `Tirada.kt` a `ui/licencias/` y `ui/tiradas/`; T5 verde → R3
- [x] T7 `InsufficientQuotaException(requested, available)` y `GuiaNotFoundException` en `domain/usecase/`, hijas de las de hoy; `CompraUseCasesTest` verde sin cambios → R3, AC7
- [x] T8 `commonTest/auth/AuthErrorTest`: mensajes de Firebase y `reason` → `AuthError` con las clasificaciones de hoy (D9) → recurso; lo desconocido → genérico (rojo) → R4, AC8
- [x] T9 `commonMain/auth/AuthError.kt`; `reason` (`CANCELLED`, `NOT_CONFIGURED`, `UNAVAILABLE`) lo rellenan `AndroidSocialAuthProvider` e `IosSocialAuthProvider`; mensajes internos en inglés; T8 verde → R4

## Fase 3 — Tests (rojo)
- [x] T10 `androidHostTest/ui/i18n/StringsParityTest`: mismas claves traducibles y plurales en `values/` y `values-en/`, mismos `%n$`, `one` y `other` en cada plural; falla sin ficheros (verde hoy: vigila lo nuevo) → AC2, AC5
- [x] T11 `StringsParityTest`: las claves sin uso que D5 corrige tienen en `values/` el literal español de hoy (rojo) → AC4
- [x] T12 `androidHostTest/ui/i18n/UiLiteralsTest` con la heurística de `journal.md` y `// i18n-ignore: motivo`; falla con `fichero:línea` y si no encuentra ficheros (rojo) → AC1
- [x] T13 `commonTest/ui/forms/FormValidationTest`: campo vacío da su `UiText` en los cuatro formularios; compra sobre cupo, `error_exceeds_quota(cupo)`; contraseña corta, `error_password_min_length(6)` → R5, AC3
- [x] T14 `commonTest/ui/forms/SaveErrorMessageTest`: cupo da `error_insufficient_quota_detail(pedidas, disponible)`, guía `error_guide_not_found_detail`, el resto `error_save` → AC6, AC7
- [x] T15 `CompraDeleteNoticeTest`: sus casos intactos y uno nuevo, el mensaje de cada borrado (`notice()` o `compra_deleted`) → AC9, R2
- [x] T16 `SyncActionTest`: `SyncState.Error` sin mensaje, mismas aserciones (rojo: no compila) → AC6

## Fase 4 — Implementación (verde, luego refactor)
- [x] T17 `values/strings.xml` y `values-en/strings.xml`: claves nuevas del inventario, valores corregidos (D5), `provider_google`/`provider_apple` no traducibles solo en `values/` (D6); T10–T11 verdes → AC2, AC4
- [x] T18 Los 8 plurales del plan en los dos ficheros, con la forma que confirme T3 → AC5
- [x] T19 `commonMain/ui/UiText.kt`: recurso y argumentos, con `@Composable resolve()` y `suspend load()` → AC3
- [x] T20 `validated()` en cada `*FormState` y `credentialsError()` para login y migración; errores de campo a `UiText?`; T13 verde; commit propio → R5, AC3
- [x] T21 `EntityUiState.Success/Error` a `UiText`; `delete*` de los VMs de lista emite `*_deleted` o `error_delete`; los cuatro `*Screen` llaman a `load()` dentro del efecto del snackbar → AC3, AC6
- [x] T22 `CompraViewModel`: el aviso de borrado viaja en `uiState`; fuera `deleteNotice`, `consumeDeleteNotice` y su efecto en `ComprasScreen`; T15 verde; commit propio → R2, AC9
- [x] T23 `DataQualityBanner(count, message: PluralStringResource)`, un plural por entidad en lugar de `entityLabel` y su `"${entityLabel}s"` → AC5, AC1
- [x] T24 `SyncState.Error` como `data object`; `MainScreen`: `sync_error`, `sync_items_to_review` y los dos avisos de crear primero; T16 verde → AC6, AC5, AC1
- [x] T25 `FormUiState.Saved/Error` a `UiText`; `saveErrorMessage(throwable)` en `ui/forms/`; `CompraFormViewModel.save` sin `getString`; `onSaved(String)` intacto; T14 verde → AC3, AC6, AC7
- [x] T26 Cuatro VMs de formulario: `Saved` con `*_saved` o `*_updated`, imagen `error_image_upload`, validación `error_check_fields` → AC3, AC6
- [x] T27 Etiquetas de los cuatro `*FormScreen` a recursos; «Máximo N» de `TiradaFormScreen` a `tirada_score_max` → AC1, AC4
- [x] T28 `LoginViewModel` y `MigrationViewModel` con `credentialsError()` y `AuthError`; `LoginUiState.Error` y `MigrationUiState.Error` a `UiText`; fuera `mapError`; `MigrationScreen` a recursos → AC8, AC3, AC1
- [x] T29 `MunicionFAB` (`cd_add_*`), `ImagePickerField` (`label` sin valor por defecto; todos sus llamadores lo pasan) y `DatePickerField` (`action_ok`) → AC1
- [x] T30 `LicenciaItem` y `LicenciaSelectionDialog` (`license_type_fallback`, estado de T6), `CompraItem` (`compra_units_short`), `TiradaItem` (puntuación de T6) → AC1, AC5
- [x] T31 `AccountSettingsScreen`: `provider_google`/`provider_apple`; `// i18n-ignore` con motivo en `PRIVACY_POLICY_URL` → AC1
- [x] T32 Literales que T12 aún marque, también en el código de PR-C; T12 verde → AC1
- [x] T33 `@Preview` en `MunicionTheme` (D8): los cuatro `*ListContent` con aviso de revisión, `DataQualityBanner` con 1 y con 3, `ImagePickerField` → AC5, AC4

## Fase 5 — Validación
- [x] T34 `:shared:ktlintFormat`, luego `:shared:ktlintCheck` y `:shared:testAndroidHostTest` en verde, con T10–T12
- [x] T35 Compilan `:shared:compileAndroidMain`, `:shared:compileKotlinIosSimulatorArm64` (`--rerun` si sale UP-TO-DATE tras editar) y `:androidApp:assembleDebug`
- [x] T36 Recordatorios sin regresión: `LicenseRemindersTest` verde sin editar; el diff no toca `Licencia.getDescripcionCalendario`, `reminderTitles` ni los `deleteEvents` (sin AC: nota para converge en `journal.md`)
- [x] T37 Strings en `values/` (es) y `values-en/` (en), ninguna en `values-es/` (D1); `@Preview` de T33
- [x] T38 ADR en `docs/decisions/`: los ViewModels exponen el texto como `UiText` y dos pruebas de host vigilan literales y paridad (D2, D7)
- [x] T39 `./scripts/sdd/spec-lint.sh textos-externalizados` sin errores
- [ ] T40 Android e iOS en inglés y en español, con TalkBack y VoiceOver (necesita aprobación)
## Fase 6 — Hueco de converge (2026-12-10)
- [x] T41 Primero `StringsParityTest`: las etiquetas que #64 reutiliza dicen en inglés lo mismo que sus errores (`calibre` «Caliber», `marca` «Brand», `apodo` «Nickname») (rojo); luego esos tres valores en `values-en/strings.xml`; el español no cambia → AC2
