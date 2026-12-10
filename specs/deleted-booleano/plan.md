# Plan — iOS guarda deleted como booleano

- Spec: `specs/deleted-booleano/spec.md`
- Estado: `implementado`

Resumen: Un serializador de `deleted` entrega a GitLive el booleano nativo de cada plataforma (CFBoolean en iOS). La
lectura ya tolera 0/1 dentro de GitLive y los tests lo fijan. Una resubida única por el outbox, solo en iOS, normaliza
los registros, e iOS drena el outbox hasta vaciarlo. R1: puerto de encolado.

## Enfoque

Escritura (AC2, AC9, AC10):
- `RtdbBooleanSerializer` (`data/sync/`): `KSerializer<Boolean>` con descriptor primitivo `BOOLEAN` propio.
  - Si el encoder es el `FirebaseEncoder` de GitLive, delega en `SpecialValueSerializer` de GitLive con `rtdbBoolean(value)`.
  - Con cualquier otro encoder (el `Json` del outbox) llama a `encodeBoolean`. Al leer, `decodeBoolean`.
- `expect fun rtdbBoolean(value: Boolean): Any` en `data/sync/RtdbBoolean.kt`:
  - Android: devuelve `value`, lo mismo que hoy.
  - iOS: `NSNumber.numberWithBool(value)`, el singleton CFBoolean que Firebase iOS envía como true/false.
- `@Serializable(with = RtdbBooleanSerializer::class)` en `deleted` de `Licencia`, `Guia`, `Compra` y `Tirada`.
  Room no lo ve; no cambian el JSON del outbox ni `MunicionRtdbDatasource` (`setValue` y la espera de GitLive 2.4.0).

Lectura (AC1, AC3):
- Sin código de producción: `decodeBoolean` de GitLive 2.4.0 ya acepta Boolean, Number (≠ 0) y String.
- Tests con `decode` de GitLive + `TolerantParsers` lo fijan en los cuatro DTOs (caracterización: verde de entrada).
- Si AC1 sale rojo, se para y se abre `change` (lector propio en los DTOs).

Resubida única (AC4–AC7, AC11):
- Puerto `OutboxUpserts` (R1) con los cuatro `enqueueUpsert`; `SyncOutboxEnqueuer` lo implementa.
- Puerto `LocalSyncRecords` + adaptador `RoomLocalSyncRecords`: los `getAll*IncludingDeleted()` de los cuatro DAOs.
- `DeletedFlagNormalizer(records, outbox, settings, enabled)` en `data/sync/`, con
  `suspend fun normalizeOnce(userId: String, downloadSucceeded: Boolean)`:
  1. Sale si `!enabled`, si `!downloadSucceeded` o si ya existe la marca `deleted_bool_normalized_v1_{userId}`.
  2. Encola tal cual, sin sellar `updatedAt`, cada registro con `dataQuality == "ok"` y `updatedAt > 0`, borrados incluidos.
  3. Escribe la marca solo después de encolarlo todo. Si algo lanza, no la escribe y se reintenta en la siguiente sync.
- `enabled = platformWroteNumericDeleted`, `expect val` en `RtdbBoolean.kt`: `true` en iOS, `false` en Android (D5).
- `SyncDataUseCase.syncFromFirebase`: tras las cuatro descargas, `normalizeOnce(userId, las cuatro con éxito)` en un
  `runCatching` (el fallo va a Crashlytics y no rompe la sync), antes de `requestImmediateDrain()`.
- `enqueueCoalescing` funde la resubida con cambios ya pendientes; el drenado es el de siempre.

Drenado en iOS (AC8):
- `drainUntilIdle(drainOnce)` en `data/sync/`: repite mientras `hasMore`, `failed == 0` y `synced > 0` (T42), con tope de seguridad.
- `IosSyncScheduler.drainNow` lo usa bajo un `Mutex`, un drenado a la vez: hoy cada disparo lanza uno en paralelo y
  `drainOnce` empieza con `resetInFlight`. Android ya encadena lotes con WorkManager.

Seguimiento: al abrir el PR, issue funcional para exigir true/false cuando no queden iPhones 4.1.0 y AC2 esté verificado.

## Conocimiento reutilizable

- engram #594 — GitLive 2.4.0 decodifica Boolean desde Number/String; el encoder guarda el `Boolean` crudo e iOS lo
  pasa a `FIRDatabaseReference.setValue` sin convertir. Base de la causa raíz y de D2.
- GitLive `SpecialValueSerializer`: el mecanismo público de GitLive para pasar valores nativos al SDK.
- Tal cual: `SyncOutboxEnqueuer.enqueueUpsert` (no sella), `enqueueCoalescing`, `get*IncludingDeleted`, el `Settings`
  de Koin, el patrón puerto + fake de `GuiaQuota`/`FakeGuiaQuota`, `FakeCrashReporter`.
- kmp-recipes y android-skills: no aplican (sin integración nueva ni UI). expect/actual según
  `sdd-flow:kmp-platform-code` (`Foo.kt`, `Foo.android.kt`, `Foo.ios.kt`). Este agente no puede cargar skills.

## Evaluación de diseño

- Causa raíz: `MunicionRtdbDatasource.write*` → GitLive guarda `deleted` como `Boolean` de Kotlin; en iOS, K/N lo
  entrega a Firebase como un NSNumber que no es CFBoolean, y Firebase lo envía como número.
- Señales: arreglo lejos de la causa (hoy las reglas aceptan 0/1) · lo solo-iOS no se prueba en commonTest (falta
  costura) · la entidad de Room es también el formato remoto · `IosSyncScheduler` drena un lote por disparo, lo que
  pelea con una resubida masiva.
- Opciones:
  - A — in situ: serializador de `deleted` + `expect fun rtdbBoolean`; resubida única; drenado completo en iOS ·
    coste M · deja la entidad de Room como formato remoto.
  - B — refactor primero: DTOs de escritura separados de las entidades, con mapeo, y luego A · coste L · riesgo:
    rehace todo el camino de escritura del sync.
  - C — A ahora; B registrado en `Deuda de diseño` de `journal.md`.
- Recomendación: C, porque B triplica el ticket y A corrige la causa con una costura que se prueba en commonTest.
- Refactors aprobados:
  - R1 Puerto `OutboxUpserts` con los cuatro `enqueueUpsert`; `SyncOutboxEnqueuer` lo implementa. Mismo comportamiento.

## Decisiones

- D1 Conversión — elegida: serializador del campo que entrega a GitLive el valor nativo; descartada: escribir en iOS
  con `FIRDatabaseReference` directo, porque habría que rehacer la espera online/offline de GitLive 2.4.0 de la que
  depende `SyncOutboxDrainer`. Queda como plan B si A1 falla.
- D2 Lectura — elegida: la de GitLive, fijada con tests; descartada: lector propio en `TolerantParsers`, porque recibe
  DTOs ya decodificados y duplicaría GitLive.
- D3 Dependencia — declarar `dev.gitlive:firebase-common-internal` (versión `firebase-gitlive`, ya en runtime) para
  compilar contra `SpecialValueSerializer`, `encode` y `decode`. Es API interna: aviso en `libs.versions.toml`.
- D4 Marca — elegida: local en `Settings`, por usuario; descartada: `db/_meta/format_version`, porque es por cuenta
  (un iPhone con 4.1.0 que escriba después no se corregiría) y añade lecturas y escrituras remotas nuevas.
- D5 Solo iOS — elegida: `enabled` solo en iOS; descartada: ambas plataformas, porque los usuarios solo de Android
  nunca tuvieron 0/1 y se reescribirían todos sus registros sin beneficio.
- D6 Filtro — `dataQuality == "ok"` y `updatedAt > 0`: los incompletos subirían rellenos («Sin marca», «0000») y
  dejarían de verse incompletos; los heredados sin fecha viven bajo claves antiguas y se duplicarían bajo su `syncId`.
- D7 `updatedAt` intacto: los demás dispositivos no descargan la resubida, y en los que ya tienen una edición más
  nueva esa edición sigue ganando.
- D8 Tests: `com.russhwolf:multiplatform-settings-test` (`MapSettings`) en commonTest, versión `multiplatformSettings`.
- A1 Supuesto: un `NSNumber.numberWithBool` creado en Kotlin llega a Firebase iOS como CFBoolean, sin reconversión de
  K/N. Hay un informe en el Slack de Kotlin de 0/1 incluso así (journal). Sin dispositivo no se comprueba.
- A2 Supuesto: Android 3.x puede leer 0/1 como «no borrado». Comprobar en implement con `git show v3.3.0`; refuerza
  AC4, no cambia el diseño.

## Áreas afectadas

- Módulos y paquetes: `:shared` — `data/sync/`, `data/local/room/entities/` (cuatro anotaciones),
  `domain/usecase/SyncDataUseCase`, `di/Modules`; `gradle/libs.versions.toml`, `shared/build.gradle.kts`.
- Source sets:
  - commonMain: serializador, `expect`, normalizador, puertos, adaptador Room, `drainUntilIdle`.
  - androidMain: `RtdbBoolean.android.kt` (`value`, `false`).
  - iosMain: `RtdbBoolean.ios.kt` (`NSNumber.numberWithBool`, `true`); `IosSyncScheduler` con bucle y `Mutex`.
- expect/actual y ports: `rtdbBoolean` y `platformWroteNumericDeleted` (actual en androidMain e iosMain, que cubre
  iosArm64 e iosSimulatorArm64); puertos `OutboxUpserts` y `LocalSyncRecords` con fakes en `commonTest/fakes/`.
- Capas: data (sync, entidades) · domain (`SyncDataUseCase`). Sin presentation.
- DI (Koin): `singleOf(::SyncOutboxEnqueuer) bind OutboxUpserts::class`, `singleOf(::RoomLocalSyncRecords) bind
  LocalSyncRecords::class`, `single { DeletedFlagNormalizer(get(), get(), get(), platformWroteNumericDeleted) }`.
- Base de datos: sin cambio de esquema (Room 33); una clave nueva en `Settings`. Reglas RTDB sin cambios.
- Navegación: ninguna. UI y diseño: sin UI. i18n: ninguna.
- Targets: Android, iosArm64 e iosSimulatorArm64 (cambia commonMain y hay `actual` nuevos).

## Estrategia de test

- `commonTest/data/sync/RtdbBooleanSerializerTest`:
  - AC2: el `encode` de GitLive de las cuatro entidades deja en `deleted` lo que devuelve `rtdbBoolean`.
  - AC2: con un serializador de prueba que mapea a un marcador, el marcador llega al mapa (camino nativo).
  - AC2: todo elemento `BOOLEAN` de las cuatro entidades usa `RtdbBooleanSerializer` (cubre futuros campos sí/no).
  - AC9: en el host, `deleted` sale como `Boolean`, como hoy en Android.
  - AC10: el `Json` del outbox escribe `"deleted":true` y lee un payload de 4.1.0.
- `commonTest/data/sync/DeletedFlagReadTest` (`decode` de GitLive + `TolerantParsers`):
  - AC1: guía con `deleted` 1L y 0L: no es `null`, y queda borrada y activa respectivamente.
  - AC3: los cuatro DTOs con true, false, 1L, 0L, 1, 0, 1.0, `1.toByte()` y ausente.
- `commonTest/data/sync/DeletedFlagNormalizerTest` (fakes de los dos puertos + `MapSettings`):
  - AC4: encola cada registro `ok` con fecha, borrados incluidos, de los cuatro tipos.
  - AC5: no encola «degraded», «lost» ni `updatedAt == 0`.
  - AC6: la segunda llamada no encola; otro `userId` sí.
  - AC7: con `downloadSucceeded = false` no encola ni marca; si encolar lanza, no marca.
  - AC9: con `enabled = false` no encola. AC11: lo encolado es igual al registro local, `updatedAt` incluido.
- `commonTest/data/sync/DrainUntilIdleTest`: AC8 repite mientras `hasMore`; para con `failed > 0` y en el tope.
- Tests de plataforma: ninguno (el binario de test de iOS no enlaza: FirebaseCore solo llega por SPM).
- Dispositivo: AC2 en el simulador de iOS (guardar y borrar, leer `deleted` en la consola de Firebase). No aprobado
  este sprint → «No comprobado» en el PR.
- Checks rápidos: `:shared:compileAndroidMain`, `:shared:compileKotlinIosSimulatorArm64`, `:shared:testAndroidHostTest`,
  `:shared:ktlintCheck`, `:androidApp:assembleDebug`.
- Aprobado para este sprint: `:shared:linkReleaseFrameworkIosArm64 -PappBuildType=release` (enlaza el `actual` de iOS).

## Riesgos

- A1 falla (K/N reconvierte el CFBoolean) → iOS seguiría enviando 0/1 y ningún test del host lo detecta → verificar
  en dispositivo antes de publicar iOS; plan B = D1 descartada, vía `change`. Es requisito del issue de seguimiento.
- La API interna de GitLive (`SpecialValueSerializer`) cambia al subir GitLive → los tests de AC2 fallan en el host.
- Edición perdida: un iPhone que se desconecta justo tras la descarga sube luego su copia sobre una edición más nueva
  de otro dispositivo → ventana de segundos gracias a AC8; mismo «gana el último» que cualquier edición; D7 la acota.
- iPhones con 4.1.0 siguen enviando 0/1 hasta actualizar → la lectura lo tolera (AC3) y la regla sigue aceptando 0/1.
- Registros incompletos o borrados por 4.1.0 que se quedan en 0/1 → 4.x los lee bien; Android 3.x quizá no (A2).
- Otra rama del sprint toca `libs.versions.toml` y `shared/build.gradle.kts` → conflicto previsible al integrar.
