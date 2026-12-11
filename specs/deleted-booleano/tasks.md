# Tareas — iOS guarda deleted como booleano

- Spec: `specs/deleted-booleano/spec.md` · Plan: `specs/deleted-booleano/plan.md` · Log: `specs/deleted-booleano/journal.md`
- Estado: `implementado`

Tests primero, en `shared/src/commonTest/kotlin/al/ahgitdevelopment/municion/`; checks con `./scripts/sdd/gradle-signal.sh`. Cambia commonMain y hay `actual` nuevos: compilar iOS. AC2 en dispositivo: no aprobado, «No comprobado» en el PR.

## Fase 1 — Preparación
- [x] T1 `:shared:testAndroidHostTest` en verde antes de tocar código; anotarlo en `journal.md`
- [x] T2 A2: localizar la lectura de `deleted` de 3.x con `git grep -n deleted v3.3.0` y leerla con `git show v3.3.0:RUTA`, solo lectura; resultado en `journal.md`
- [x] T3 D3: `firebase-gitlive-common-internal` en `libs.versions.toml` (versión `firebase-gitlive`, comentario de API interna) y en commonMain de `shared/build.gradle.kts`
- [x] T4 D8: `multiplatform-settings-test` (versión `multiplatformSettings`) en `libs.versions.toml` y en commonTest de `shared/build.gradle.kts`
- [x] T5 Tras T3–T4: `:shared:compileAndroidMain` y `:shared:compileKotlinIosSimulatorArm64` en verde

## Fase 2 — Refactor preparatorio (preserva el comportamiento)
- [x] T6 `data/sync/SyncOutboxEnqueuerTest` de caracterización con un `SyncOperationDao` falso: cada tipo encola UPSERT con su `entityType`, `syncId` y `"deleted":true`; sin `userId` no encola → R1, AC10
- [x] T7 `data/sync/OutboxUpserts.kt` con los cuatro `enqueueUpsert`; `SyncOutboxEnqueuer` lo implementa; `di/Modules.kt:93` añade `bind OutboxUpserts::class`; T6 verde; commit propio → R1

## Fase 3 — Tests (rojo)
- [x] T8 `data/sync/DeletedFlagReadTest` (`decode` de GitLive + `TolerantParsers`): guía con `deleted` 1L y 0L no es `null`; queda borrada y activa → AC1
- [x] T9 `DeletedFlagReadTest`: los cuatro DTOs con true, false, 1L, 0L, 1, 0, 1.0, `1.toByte()` y ausente → AC3
- [x] T10 T8–T9 son caracterización, verdes de entrada; si alguno sale rojo, parar y abrir `change` (Q3) → AC1, AC3
- [x] T11 `data/sync/RtdbBooleanSerializerTest`: con un serializador de prueba que mapea a un marcador, el `encode` de GitLive deja el marcador en el mapa → AC2
- [x] T12 `RtdbBooleanSerializerTest`: el `encode` de GitLive de las cuatro entidades deja en `deleted` el valor de `rtdbBoolean`; en el host, un `Boolean` como hoy → AC2, AC9
- [x] T13 `RtdbBooleanSerializerTest`: todo elemento `BOOLEAN` de las cuatro entidades usa `RtdbBooleanSerializer` → AC2
- [x] T14 `RtdbBooleanSerializerTest`: el `Json` del outbox lee un payload de 4.1.0 de los cuatro tipos, `deleted` true y false (verde antes y después) → AC10
- [x] T15 Puerto `data/sync/LocalSyncRecords.kt` (los cuatro tipos con borrados); `fakes/FakeLocalSyncRecords.kt` y `fakes/FakeOutboxUpserts.kt` (registra y puede lanzar) → AC4
- [x] T16 `data/sync/DeletedFlagNormalizerTest` (fakes + `MapSettings`): encola cada registro `ok` con `updatedAt > 0` de los cuatro tipos, borrados incluidos → AC4
- [x] T17 `DeletedFlagNormalizerTest`: no encola «degraded», «lost» ni `updatedAt == 0` → AC5
- [x] T18 `DeletedFlagNormalizerTest`: la segunda llamada no encola; otro `userId` sí → AC6
- [x] T19 `DeletedFlagNormalizerTest`: con `downloadSucceeded = false` no encola ni marca; si encolar lanza, no marca y la siguiente llamada reintenta → AC7
- [x] T20 `DeletedFlagNormalizerTest`: con `enabled = false` no encola ni marca → AC9
- [x] T21 `DeletedFlagNormalizerTest`: lo encolado es igual al registro local, `updatedAt` incluido → AC11
- [x] T22 `data/sync/DrainUntilIdleTest`: repite mientras `hasMore`; para con `failed > 0` y al llegar a `maxBatches` → AC8

## Fase 4 — Implementación (verde, luego refactor)
- [x] T23 `data/sync/RtdbBoolean.kt` (`expect fun rtdbBoolean`, `expect val platformWroteNumericDeleted`); `.android.kt` (`value`, `false`); `.ios.kt` (`NSNumber.numberWithBool`, `true`) → AC2, AC9
- [x] T24 `data/sync/RtdbBooleanSerializer.kt`: descriptor `BOOLEAN` propio; con el encoder de GitLive delega en `SpecialValueSerializer`, si no `encodeBoolean`; T11 verde → AC2, AC10
- [x] T25 `@Serializable(with = RtdbBooleanSerializer::class)` en `deleted` de `Licencia.kt`, `Guia.kt`, `Compra.kt` y `Tirada.kt`; T6 y T12–T14 verdes; esquema Room sin cambios → AC2, AC9, AC10
- [x] T26 `data/sync/RoomLocalSyncRecords.kt` sobre los `getAll*IncludingDeleted()` de los cuatro DAOs → AC4
- [x] T27 `data/sync/DeletedFlagNormalizer.kt`: `normalizeOnce(userId, downloadSucceeded)`; marca `deleted_bool_normalized_v1_{userId}` al final; T16–T21 verdes → AC4, AC5, AC6, AC7, AC9, AC11
- [x] T28 `di/Modules.kt`: `singleOf(::RoomLocalSyncRecords) bind LocalSyncRecords::class` y `single { DeletedFlagNormalizer(get(), get(), get(), platformWroteNumericDeleted) }` → AC4, AC9
- [x] T29 `SyncDataUseCase.syncFromFirebase`: tras las cuatro descargas, `normalizeOnce(userId, las cuatro isSuccess)` en `runCatching` antes de `requestImmediateDrain()`; fallo a `crashReporter`, relanza `CancellationException` → AC4, AC7
- [x] T30 `data/sync/DrainUntilIdle.kt`: `drainUntilIdle(maxBatches = 20, drainOnce)`; T22 verde → AC8
- [x] T31 `IosSyncScheduler.drainNow` (iosMain): `drainUntilIdle` bajo `Mutex.withLock`, un drenado a la vez; compila iOS → AC8

## Fase 5 — Validación
- [x] T32 `:shared:ktlintFormat`, luego `:shared:ktlintCheck` y `:shared:testAndroidHostTest` en verde
- [x] T33 Compilan `:shared:compileAndroidMain`, `:shared:compileKotlinIosSimulatorArm64` y `:androidApp:assembleDebug`
- [x] T34 Enlaza el framework de release: `:shared:linkReleaseFrameworkIosArm64 -PappBuildType=release` (aprobado este sprint)
- [x] T35 Sin UI: el diff no toca `composeResources/` ni añade composables (sin strings ni `@Preview`); sin código de solo-QA (App Store 5.6)
- [x] T36 Cada AC1–AC11 tiene un test cuyo nombre en backticks lo cita
- [x] T37 ADR con `./scripts/sdd/new-adr.sh`: booleanos nativos hacia RTDB por serializador de campo sobre API interna de GitLive (D1–D3)
- [x] T38 Texto del issue de seguimiento en `journal.md`, sección «Issue de seguimiento»: exigir true/false cuando no queden iPhones 4.1.0 y AC2 esté verificado; redacción funcional, sin detalles de seguridad

## Fase 6 — Huecos de converge
- [x] T39 `SyncOutboxEnqueuerTest` (`FakeSyncOperationDao`): el encolado de la resubida se salta un registro con alguna op creada desde `since` (en cualquier estado, UPSERT o DELETE) y lo encola si solo las hay anteriores → AC11
- [x] T40 Primero en rojo `DeletedFlagNormalizerTest`: el normalizador toma `since` antes de su primera lectura y encola con el método de T39. Luego el código: un método nuevo en `OutboxUpserts` que comprueba y encola en una `@Transaction` de `SyncOperationDao` → AC11
- [x] T41 `RtdbBooleanSerializerTest`: una guía con `ajusteGastado`, `ajusteAnio` y `deleted = true` pasa por el `Json` del outbox, el `encode` de GitLive y `GuiaDto` + `TolerantParsers` sin perder campos → AC2, AC10
- [x] T42 Primero en rojo `DrainUntilIdleTest`: `drainUntilIdle` sigue mientras cada lote avance (sin tope fijo de 20) y para si no queda nada, si un lote falla o si no avanza (`synced == 0`); conserva un tope de seguridad alto → AC8
