# Journal — iOS guarda deleted como booleano

Log de solo-añadir de esta feature. Nada aquí es normativo: lo son el spec, el plan y las tareas. Aquí
vive todo lo que si no los inflaría, para que sigan siendo baratos de releer. Los agentes lo leen por
secciones, nunca entero.

Añade las entradas al final de su sección. Nunca reescribas ni borres una anterior: táchala si resultó
ser incorrecta y di por qué.

## Descubrimiento

### 2026-12-10 — define

Raíz: `shared/src/commonMain/kotlin/al/ahgitdevelopment/municion/`.

**Camino de escritura**

- `data/sync/MunicionRtdbDatasource.kt:35-61`: `writeLicencia/Guia/Compra/Tirada` →
  `collection(uid, col).child(entity.syncId).setValue(entity) { encodeDefaults = true }`. Es la única escritura a RTDB
  de la app (grep de `setValue(` y `updateChildren(` en `shared/src`).
- `SyncOutboxEnqueuer` serializa la entidad con `Json { encodeDefaults = true }` en `payload_json`;
  `SyncOutboxDrainer.process` la decodifica y llama a `write*`. Ningún repositorio escribe en RTDB directamente
  (`SyncOperation.kt:12-15`).
- Campos `Boolean` sincronizados: solo `deleted` (`Licencia.kt:74`, `Guia.kt:65`, `Compra.kt:69`, `Tirada.kt:58`;
  DTOs en `FirebaseDtos.kt:34/60/86/103`, `Boolean? = null`). `AppPurchase.isAcknowledged` no va a RTDB.

**Camino de lectura**

- `MunicionRtdbDatasource.readChildren` (`:77-87`): `valueEvents.first()` y, por hijo,
  `runCatching { child.value(XDto.serializer()) }.getOrNull()`. Un `null` acaba como `ParseError("InvalidShape")` en
  el repositorio (p. ej. `GuiaRepository.kt:115-117`).
- `TolerantParsers.parse*`: `deleted = dto.deleted ?: false` (`:75/:127/:171/:201`). No ve el valor crudo: recibe el
  DTO ya decodificado por GitLive. Por eso un lector tolerante «en TolerantParsers» no tiene sentido (D2).
- Merge (`GuiaRepository.syncFromFirebase:104-134`, igual en los otros tres): salta los `syncId` con op pendiente en el
  outbox; inserta si no hay local o si `remoto.updatedAt > local.updatedAt`. Los tombstones remotos vuelven a entrar
  aunque se hayan purgado en local (local == null).
- `SyncDataUseCase.syncFromFirebase`: las cuatro descargas en paralelo, luego `resetFailedToRetry()` y
  `requestImmediateDrain()`. `MainViewModel.initSync()` la lanza al arrancar con sesión.

**GitLive 2.4.0 (tag v2.4.0 de firebase-kotlin-sdk)**

- `firebase-common-internal/commonMain/encoders.kt`: `FirebaseEncoderImpl.encodeBoolean` guarda el `Boolean` crudo en
  `value`. `FirebaseCompositeEncoder.encodeSerializableElement` crea un `FirebaseEncoderImpl` hijo, llama a
  `encodeSerializableValue(serializer, value)` y guarda su `.value` en el mapa. `appleMain/_encoders.kt`: una clase se
  codifica como `mutableMapOf<Any?, Any?>()`.
- `Polymorphic.kt`: `encodePolymorphically` llama directamente a `serializer.serialize(this, value)` si el serializador
  no es polimórfico → un serializador propio recibe el `FirebaseEncoderImpl`.
- `serializers.kt`: `public class SpecialValueSerializer<T>(serialName, toNativeValue, fromNativeValue)`; `serialize`
  hace `encoder.value = toNativeValue(value)` si el encoder es `FirebaseEncoderImpl` y lanza en otro caso. Su
  descriptor es de clase → no se puede poner directamente en el campo (el `Json` del outbox lanzaría); de ahí el
  serializador propio que delega solo con el encoder de GitLive.
- `dev.gitlive.firebase.FirebaseEncoder` (firebase-common, dependencia directa) es público y sin miembros propios;
  `FirebaseEncoderImpl` es `@PublishedApi internal`.
- `firebase-database/appleMain/database.kt`: `setValueEncoded(encodedValue)` →
  `ios.await(persistenceEnabled) { setValue(encodedValue, it) }`, sin convertir a tipos de Foundation. La espera usa
  `awaitWhileOnline` (lanza si `.info/connected` pasa a false). `DatabaseReference.ios` es público.
- `decoders.kt`: `decodeBoolean(value)` = `is Boolean -> value; is Number -> value.toInt() != 0; is String ->
  value.toBoolean()`. `decodeInt`/`decodeLong` lanzan si reciben un Boolean. Leer 0/1 ya funciona (engram #594).
- `encode(strategy, value, buildSettings)` y `decode(strategy, value)` son públicos en `dev.gitlive.firebase.internal`.
- `firebase-common-internal` llega solo como dependencia de runtime (en el `.module` de 2.8.0 de la caché de Gradle
  aparece en `releaseRuntimeElements`, no en `releaseApiElements`; 2.4.0 no está en la caché local). Para compilar
  contra `SpecialValueSerializer`, `encode` y `decode` hay que declararlo (D3).
- `androidMain/_encoders.kt` y `_decoders.kt`: solo kotlinx.serialization + stdlib → `encode`/`decode` corren en
  `testAndroidHostTest` sin Firebase.

**Por qué iOS guarda 0/1 (razonamiento; no verificado en dispositivo)**

- K/N entrega un `Boolean` de Kotlin que viaja dentro de un mapa como `KotlinBoolean` (subclase de `NSNumber`), no
  como el singleton `__NSCFBoolean`.
- Firebase iOS solo envía `true/false` para el CFBoolean; cualquier otro `NSNumber` sale como número → 0/1.
- `NSNumber.numberWithBool(...)` devuelve el singleton CFBoolean; con tipo estático `NSNumber`, K/N lo guarda como
  objeto Objective-C y al cruzar el puente de vuelta entrega el mismo objeto. Base de A1.
- En contra de A1: un hilo del Slack de Kotlin
  (https://slack-chats.kotlinlang.org/t/13706667/hi-is-there-anyone-using-firebase-realtime-database-from-kot)
  cuenta 0/1 desde K/N «haga lo que haga», también con `NSNumber.numberWithBool()`, sin solución publicada. No se pudo
  leer entero (HTTP 429). Por eso A1 es el riesgo principal y la verificación en dispositivo es requisito antes de
  endurecer reglas.

**Outbox y drenado**

- `SyncOutboxDrainer.drainOnce`: empieza con `resetInFlight()`, toma un lote de 50 (`SyncOutboxConfig.BATCH_SIZE`),
  `hasMore = failed > 0 || batch.size == 50`.
- Android (`SyncOutboxWorker.doWork`): si `hasMore`, encola otro one-shot único (`ExistingWorkPolicy.KEEP`) →
  encadena lotes, de uno en uno.
- iOS (`IosSyncScheduler`): `drainNow()` = `scope.launch { runCatching { drainer.drainOnce() } }` al arrancar, al volver
  a primer plano y tras cada escritura. Un solo lote por disparo y sin exclusión mutua. Con más de 50 ops, el resto
  espera a otro disparo; mientras, esos registros no se descargan (op pendiente) y luego se suben encima de lo remoto.
- `SyncOperationDao.enqueueCoalescing`: un UPSERT pendiente del mismo `syncId` se reemplaza en vez de duplicarse.

**Marca de «hecho»**

- `db/_meta/format_version` solo aparece en `database.rules.json:15-19` (número, no decreciente) y en
  `internal-docs/SYNC_REDESIGN.md`; el código 4.x no lo lee ni lo escribe.
- `Settings()` (multiplatform-settings no-arg) es `single` en `di/Modules.kt:87`; hoy lo usa
  `RevenueCatRemoveAdsManager`. `ClearLocalDataUseCase` (cierre de sesión) borra Room pero no `Settings` → la marca
  lleva el `userId`.

**Datos heredados e incompletos**

- `TolerantParsers` rellena huecos (`"Sin marca"`, `"0000"`, `"N/A"`, `"01/01/2000"`, `edad 18`, `cupo ≥ 1`,
  `peso ≥ 1`) y marca `degraded`/`lost`. La calidad se recalcula al leer a partir de los campos, no de
  `dto.dataQuality`. Resubir un incompleto escribiría los rellenos y en otros dispositivos se vería como `ok` (dejaría
  de contar en `countNeedsAttentionFlow`).
- Registros antiguos: clave Int y sin `syncId` en remoto, `updatedAt` ausente (→ 0 al parsear). La escritura 4.x va a
  `child(entity.syncId)`, así que resubirlos crearía un nodo duplicado bajo el UUID determinista.
- Todo guardado 4.x sella `updatedAt = nowMillis()` en el repositorio → todo lo que escribió iOS tiene `updatedAt > 0`.
  Frontera exacta para D6.

**Reglas**

- `database.rules.json:25/33/43/52`: `deleted` acepta booleano, 0, 1 o null. `internal-docs/firebase_rules_deploy.md`
  documenta que hay que volver a exigir booleano tras arreglar y normalizar.

**Tests e infraestructura**

- `commonTest`: kotlin-test + coroutines-test + fakes a mano en `fakes/`. `TolerantParsersTest` (6 tests) no cubre
  `deleted`.
- Los binarios de test de iOS no enlazan (FirebaseCore solo por SPM): lo de iosMain se prueba compilando.
- `MapSettings` vive en `com.russhwolf:multiplatform-settings-test`, que hoy no está declarado (D8).

**Conocimiento previo**

- engram #594: confirma decoder tolerante y encoder crudo en GitLive 2.4.0; #76 es solo de escritura en iOS.
- kmp-recipes / android-skills: sin receta aplicable (RTDB vía GitLive no está en el recetario; sin UI ni código Android
  nuevo). Este agente no puede cargar skills.

## Hallazgos

### <YYYY-MM-DD> — <título corto>

<Una medición base, un comportamiento sorprendente, un sondeo de un endpoint, un enfoque descartado y
el motivo.>

### 2026-12-10 — enfoques descartados para la normalización

- Resubir desde Android también: ver D5. Los usuarios solo de Android son la mayoría y nunca tuvieron 0/1.
- Escribir solo el hijo `deleted`: menos superficie, pero crea nodos con solo `deleted` para registros que aún no están
  en remoto (otros dispositivos los verían como registros incompletos), y pide una operación nueva en el outbox.
- Detectar al leer qué registros tienen 0/1 con el valor crudo de `DataSnapshot`: en iOS el crudo es `NSNumber` y
  distinguir CFBoolean exige código de plataforma que no se puede probar en commonTest.
- Fecha de corte (primer guardado posible de iOS 4.x): no está documentada; `updatedAt > 0` es una frontera exacta.
- Escritura directa tras la descarga, sin outbox: rompe «el outbox es el único que escribe en RTDB».
- `_meta/format_version`: ver D4.

### 2026-12-10 — implement: medición base (T1)

- `:shared:testAndroidHostTest` en verde antes de tocar código: 98 tests, 0 fallos (13 suites).

### 2026-12-10 — implement: A2, lectura de `deleted` en Android 3.x (T2)

- No existe el tag `v3.3.0`; la release 3.3.0 es el commit `fffab61` («v3.3.0 (#54)»). Leído con `git show`.
- `app/.../data/sync/TolerantParsers.kt:111-118` (3.3.0): `deleted = safeBoolean(map["deleted"])` con
  `is Boolean -> value; is Number -> value.toInt() != 0; is String -> "true" (sin mayúsculas) o "1"; else -> false`.
- Resultado: **A2 refutado**. Android 3.3.0 lee `1` como borrado y `0` como activo, igual que 4.x. Los registros
  incompletos que se quedan con 0/1 (D6) los lee bien también 3.3.0.
- `v3.2.3` no tiene campo `deleted` en remoto (sin tombstones): ni true/false ni 0/1 le afectan de forma distinta.

### 2026-12-10 — implement: lectura de 0/1 (T8–T10, Q3)

- `DeletedFlagReadTest` (decode de GitLive 2.4.0 + `TolerantParsers`, mapas crudos con los tipos del SDK de Android:
  `Long`, `Double`) verde de entrada: una guía con `deleted` 1L/0L no es `null` y queda borrada/activa; los cuatro DTOs
  leen true, 1L, 1, 1.0 y `1.toByte()` como borrado y false, 0L, 0 y ausente como activo.
- Q3 cerrada: no hace falta lector tolerante propio; sin `change`.
- El camino iOS de lectura (`appleMain/_decoders.kt`, `NSNumber`) no se prueba en el host; engram #594 y el código de
  GitLive dicen que `decodeBoolean` recibe un `Number` también allí.

### 2026-12-10 — implement: escritura, resubida y drenado (T6–T31)

- R1 en commit propio (`refactor(sync): extract the outbox upserts port`), con `SyncOutboxEnqueuerTest` de
  caracterización verde antes y después.
- `SpecialValueSerializer(...)` sin tipo explícito infiere `T = Nothing` por la lambda de `fromNativeValue` que lanza;
  hace falta `SpecialValueSerializer<Boolean>(...)`.
- El serializador se llama `NativeBooleanSerializer(serialName, toNative)` (abierto) y `RtdbBooleanSerializer` es el
  `object` que le pasa `::rtdbBoolean`: así el test de AC2 usa un mapeo a un marcador y comprueba que el valor nativo
  llega al mapa de GitLive, cosa que con `rtdbBoolean` en el host (un `Boolean`) no se distingue de `encodeBoolean`.
- En el host, T12 (el `encode` de GitLive deja `rtdbBoolean(deleted)`) y T14 (payloads de 4.1.0) son verdes antes y
  después: en Android `rtdbBoolean` es la identidad. Lo único rojo antes del serializador eran el marcador, el
  descriptor de los cuatro tipos y el `Json` con el serializador.
- Esquema de Room sin cambios (sin diff en `shared/schemas/`).
- `SyncDataUseCase` llama al normalizador entre `resetFailedToRetry()` y `requestImmediateDrain()`, en `try/catch`
  que relanza `CancellationException` y manda el resto a `crashReporter` (mismo patrón que `SyncOutboxDrainer`).
- `IosSyncScheduler.drainNow`: `Mutex.withLock { runCatching { drainUntilIdle { drainer.drainOnce() } } }`. Los
  disparos que llegan durante un drenado esperan su turno; el siguiente encuentra el outbox vacío y sale en un lote.
- Una vez `compileAndroidHostTest` falló con «Incremental compilation failed: The following FqNames can't be derived
  from DirtyData.dirtyLookupSymbols» (Kotlin IC); el reintento compiló sin cambios. Fallo del compilador incremental,
  no del código.

### 2026-12-10 — implement: checks

- `:shared:ktlintCheck` verde; `:shared:testAndroidHostTest` verde (120 tests, 0 fallos; base 98).
- `:shared:compileAndroidMain`, `:shared:compileKotlinIosSimulatorArm64` y `:androidApp:assembleDebug` verdes.
- `:shared:linkReleaseFrameworkIosArm64 -PappBuildType=release` verde (5 min 44 s).
- Sin cambios en `composeResources/`, sin composables nuevos, sin código de solo-QA (`platformWroteNumericDeleted` es
  una constante por plataforma en compilación).
- ADR: el script `new-adr.sh` numera solo (habría dado 0004, ocupado por otra rama del sprint); la 0006 se creó a mano
  con la plantilla y su fila se añadió a `docs/decisions/README.md`.

### 2026-12-10 — implement: huecos de converge (T39–T42)

- T39–T40 (AC11): `SyncOperationDao.enqueueIfUnchangedSince(op, since)`, `@Transaction` que cuenta las ops del
  registro con `created_at >= since` (cualquier operación y estado, consulta `countCreatedSince` sobre el índice
  `entity_type, entity_sync_id`) y solo si no hay ninguna llama a `enqueueCoalescing`. `SyncOutboxEnqueuer` lo expone
  como `enqueueUpsertIfUnchangedSince` para los cuatro tipos; el normalizador toma `since = clock()` antes de la primera
  lectura y encola solo por ahí.
  - El puerto `OutboxUpserts` (R1) queda solo con esos cuatro métodos: su único consumidor es el normalizador. Los
    `enqueueUpsert` de siempre siguen en `SyncOutboxEnqueuer` para los repositorios.
  - `clock` se inyecta (por defecto `nowMillis`) para probar que `since` se toma antes de leer; los tests de carrera
    usan el enqueuer real sobre `FakeSyncOperationDao` y reloj real: la escritura del usuario se simula en el
    `onRead` de `FakeLocalSyncRecords`, entre la toma de `since` y la lectura de la lista vieja.
  - Rojo visto: los cuatro tests nuevos del normalizador fallaban por aserción (la copia vieja sustituía el payload
    del usuario o se ponía detrás de su DELETE o de su op IN_FLIGHT).
  - La comprobación usa `>=`: una op creada en el mismo milisegundo que `since` también salta el registro (conservador).
- T41 (AC2, AC10): test permanente del recorrido de una guía borrada con `ajusteGastado`/`ajusteAnio` (y otra de 4.1 sin
  año) por el `Json` del outbox, el `encode` de GitLive y `GuiaDto` + `TolerantParsers`. Caracterización: verde de
  entrada, como ya vio converge con un test temporal.
- T42 (AC8): `drainUntilIdle` ya no para a los 20 lotes; sigue mientras cada lote avance y para si no queda nada, si
  hay fallos o si un lote no sincroniza nada (`synced == 0`: filas cogidas por otro drenado o en backoff). Tope de
  seguridad `maxBatches = 1_000` (50 000 ops) solo contra filas que se dieran por sincronizadas sin salir del outbox.
  Rojo visto: «más de 20 lotes» y «lote sin avance» fallaban por aserción. `plan.md` actualizado en esa línea.
  - Límite que queda, previo a esta rama: `drainOnce` filtra por backoff después de `nextBatch(50)`; si las 50 filas
    más antiguas están en backoff, el lote sale vacío y las más nuevas esperan al siguiente disparo.
- `tasks.md`: para añadir T42 sin pasar de 60 líneas se unieron en una las dos líneas de introducción.

### 2026-12-10 — implement: checks tras T39–T42

- `:shared:ktlintFormat`, `:shared:ktlintCheck`, `:shared:testAndroidHostTest` (165 tests, 0 fallos),
  `:shared:compileAndroidMain`, `:shared:compileKotlinIosSimulatorArm64` y `:androidApp:assembleDebug`: verdes en una
  sola ejecución de `gradle-signal.sh` sobre `40ebe0c`.
- `:shared:linkReleaseFrameworkIosArm64 -PappBuildType=release`: verde (9 min 14 s).
- Esquema de Room sin cambios: solo una consulta nueva (`countCreatedSince`), validada por KSP al compilar.

## Deuda de diseño

### <YYYY-MM-DD> — <título corto>

<Un refactor aplazado a propósito (opción C), o un `shortcut:` que quedó en el código: qué y dónde, por
qué esperó, y el disparador para revisarlo.>

### 2026-12-10 — la entidad de Room es también el formato remoto

Opción B de la evaluación de diseño: DTOs de escritura separados de las entidades, con mapeo explícito. Hoy la entidad
lleva una anotación que solo importa a RTDB, y cualquier campo local nuevo se sube sin pensarlo. Esperó porque
triplicaba el ticket. Disparador: el próximo cambio de formato remoto, o la subida de GitLive (≥ 2.8 / 3.0).

### 2026-12-10 — sin autorreparación de ediciones pisadas

Si un dispositivo sube una copia vieja sobre una edición más nueva, el que tiene la nueva no la vuelve a subir (su
`updatedAt` local es mayor y no hay op pendiente). Idea: en `syncFromFirebase`, si `local.updatedAt > remoto.updatedAt`
y no hay op pendiente, re-encolar el local. Afecta a todo el sync, no solo a esta resubida. Disparador: un informe de
ediciones que «vuelven atrás».

### 2026-12-10 — registros incompletos que se quedan con 0/1

Los registros `degraded`/`lost` que editó o borró iOS 4.1.0 conservan 0/1 (D6). 4.x los lee bien; si A2 se confirma,
Android 3.x podría verlos como no borrados. Disparador: A2 confirmado con usuarios 3.x activos.

## Cambios tras la aprobación

### <YYYY-MM-DD> — <qué cambió>

<Lo escribe el paso `change`: qué se movió, por qué y qué documentos se actualizaron.>

## Hallazgos de converge

### <YYYY-MM-DD>

<Lo escribe el paso `converge`: qué criterios se verificaron y contra qué ficheros, qué dijeron los
checks y qué huecos se añadieron a `tasks.md`.>

### 2026-12-10

Diff validado: `origin/fix/60-63-cupo-anual-y-orden...HEAD` (12 commits; la rama está rebasada sobre la punta de #81).
Veredicto: huecos; se añaden T39–T41 y los tres documentos vuelven a `en-curso`.

Checks, todos con `./scripts/sdd/gradle-signal.sh`:
- `:shared:ktlintCheck` ✅ · `:shared:testAndroidHostTest --rerun` ✅ (155 tests, 0 fallos) · `:shared:compileAndroidMain` ✅
  · `:shared:compileKotlinIosSimulatorArm64 --rerun` ✅ · `:androidApp:assembleDebug` ✅ · `spec-lint` ok.
- Hay 6 avisos de iOS; ninguno es nuevo: el de `IosSyncScheduler.kt:46` (`runCatching` sin usar) ya existía con `drainOnce`.
- `:shared:linkReleaseFrameworkIosArm64 -PappBuildType=release` no se repitió tras el rebase. Estaba en verde antes, y
  el rebase no toca iosMain.

Criterios trazados:
- AC1, AC3: no hay código de producción. `MunicionRtdbDatasource.kt:69` decodifica con GitLive y luego pasa por
  `TolerantParsers`. Tests: `DeletedFlagReadTest` (3).
- AC2: `RtdbBooleanSerializer.kt:35` + `RtdbBoolean.ios.kt:8`, con la anotación en `Licencia.kt:75`, `Guia.kt:76`,
  `Compra.kt:71` y `Tirada.kt:60`. Los cuatro `setValue` de `MunicionRtdbDatasource.kt:39-60` son el único camino de
  escritura a RTDB: no hay `updateChildren` ni escrituras sueltas de `deleted`. Tests: `RtdbBooleanSerializerTest`
  (3 de AC2). En dispositivo: sin comprobar.
- AC4–AC7, AC9, AC11: `DeletedFlagNormalizer.kt:27-36`, `SyncDataUseCase.kt:56` y `Modules.kt:101`. Tests:
  `DeletedFlagNormalizerTest` (8).
  - AC11 además: el merge de descarga es estricto (`parsed.updatedAt > local.updatedAt`, `GuiaRepository.kt:131` y lo
    mismo en los otros tres repositorios). Una resubida con el mismo `updatedAt` no se descarga en otros dispositivos.
- AC8: `DrainUntilIdle.kt` + `IosSyncScheduler.kt:46`. Tests: `DrainUntilIdleTest` (3).
- AC9: `RtdbBoolean.android.kt:3-5`.
- AC10: `RtdbBooleanSerializer.kt:35,38`. Tests: `SyncOutboxEnqueuerTest` y `RtdbBooleanSerializerTest` (2 de AC10).
- R1: `OutboxUpserts.kt` + `Modules.kt:98`. Tests: `SyncOutboxEnqueuerTest`.

Revisión de diseño:
- **API interna de GitLive.** `SpecialValueSerializer.serialize` exige `FirebaseEncoderImpl`, que es interno.
  `NativeBooleanSerializer` comprueba la interfaz pública `FirebaseEncoder`, y hoy esa es su única implementación. Si
  una versión de GitLive añade otra, el drenado lanzaría, pero el test del marcador lo detecta en el host. Con el
  aviso de `libs.versions.toml` y la ADR, es aceptable.
- **El `actual` de iOS.** `NSNumber.numberWithBool` devuelve el singleton `CFBoolean`. El encoder appleMain de GitLive
  2.4.0 (`_encoders.kt`) mete el valor tal cual en un `mutableMapOf`, y K/N no convierte un objeto Objective-C al
  pasar el mapa a `setValue`. A1 es plausible, pero sigue sin verificar.
- **Resubida.** Es idempotente por usuario: la marca se escribe tras encolarlo todo. Solo sube los `ok` con
  `updatedAt > 0`, sin sellar la fecha, tras las cuatro descargas y antes del drenado. Coincide con el plan.
- **Hueco T39–T40: la resubida pisa escrituras locales concurrentes.** `DeletedFlagNormalizer.kt:31-34` encola una foto
  de la lista leída antes de empezar.
  - Caso: el usuario guarda o borra un registro mientras se recorre su tipo.
    - Si la op del usuario está PENDING, `enqueueCoalescing` (`SyncOperationDao.kt:21`) sustituye su payload por la
      copia vieja.
    - Si está IN_FLIGHT o SYNCED, o es un DELETE (que nunca se funde), se inserta una op nueva detrás con la copia
      vieja.
  - Resultado: la base remota se queda con la versión vieja y un borrado «resucita» en los demás dispositivos. Este
    iPhone conserva la versión nueva porque su `updatedAt` es mayor, pero no la vuelve a subir (deuda «sin
    autorreparación»).
  - Ventana: segundos, solo en la primera sincronización tras actualizar. La UI no se bloquea mientras sincroniza:
    solo muestra un indicador en `MunicionTopBar`.
  - Arreglo propuesto: tomar `since` antes de la primera lectura y no encolar un registro que tenga alguna op creada
    desde `since`. Las ops SYNCED se conservan 7 días, y `updatePending` renueva `created_at`. La comprobación y el
    encolado van en una `@Transaction` del DAO.
- **Drenado en iOS.** No puede quedarse en bucle: para con `failed > 0`, cuando no queda nada y a los 20 lotes. El
  `Mutex` serializa los disparos: cada uno espera su turno y luego drena. Con más de 1000 ops pendientes, el resto
  espera al siguiente disparo, mientras que AC8 dice «todos». Queda como observación: cambiar el texto de AC8 o el
  tope sería un `change`.
- **Combinación con cupo-anual-y-orden.** Verificado con un test temporal, ya borrado.
  - Una `Guia` con `ajusteGastado = 120`, `ajusteAnio = 2026` y `deleted = true` sale del `Json` del outbox con las
    tres claves y vuelve igual.
  - El `encode` de GitLive deja `ajusteGastado=120`, `ajusteAnio=2026` y `deleted=true`, y `GuiaDto` +
    `TolerantParsers` la leen igual.
  - Una guía de 4.1 (`ajusteAnio` null) sale con `ajusteGastado=0` y `ajusteAnio=null`.
  - Ningún test permanente cubre ese recorrido: T41.
- **Tests.** Ninguno borrado ni debilitado. `firebase-common-internal` pasó de androidHostTest a commonMain, y
  `GuiaDtoCompatTest` sigue en verde.
- **Resto.** Sin UI ni strings, sin `runBlocking`/`GlobalScope`, sin `shortcut:` y sin tocar código generado.
- **ADR 0006.** La 0005 no existe en ninguna rama; según el journal de implement, la reserva otra rama del sprint.
  Revisar la numeración al integrar.

## Excepciones

<Lo que se deja sin hacer a sabiendas, con el motivo y qué lo desbloquearía. Los problemas previos del
repositorio que bloquean un check van aquí, para no confundirlos con deuda de esta feature. También los
checks de dispositivo que el usuario no aprobó, con el comando exacto.>

### 2026-12-10 — define

- AC2 en dispositivo: no aprobado este sprint. Comprobación pendiente: guardar y borrar una tirada desde el simulador
  de iOS con una cuenta de prueba y leer `users/{uid}/db/tiradas/{syncId}/deleted` en la consola de Firebase (o con
  `firebase database:get`). Debe salir `true`/`false`, no `1`/`0`. Desbloquea A1 y el issue de reglas.
- Criterio 5 del ticket (exigir booleano en las reglas): aplazado. Issue de seguimiento al abrir el PR, con redacción
  funcional.
- `spec-lint` no se ejecutó en define: este agente no tiene shell. Presupuestos contados a mano (spec 59, plan 148,
  evaluación de diseño 14).

### 2026-12-10 — implement

- AC2 en dispositivo sigue sin comprobar (no aprobado): guardar y borrar una tirada desde el simulador de iOS y leer
  `users/{uid}/db/tiradas/{syncId}/deleted` en la consola de Firebase; debe salir `true`/`false`. Es la única prueba
  de A1.
- AC4 (resubida) y AC8 (drenado completo) en iOS real: sin comprobar en dispositivo; cubiertos por tests de
  commonTest y por la compilación de iosMain.

## Gate define — 2026-12-10

Pre-aprobado en la planificación del sprint (2026-12-10): spec y plan en `aprobado`, sin parada. Decisiones del
sprint aplicadas: criterio 5 aplazado; AC2 sin simulador; AC4 desde la app, sin scripts contra producción.

## Gate tasks — 2026-12-10

- Pre-aprobado por el owner (2026-12-10): `tasks.md` en `aprobado`, sin parada. Q1–Q3, D3 y D8 aceptadas como se
  recomendaron.
- 38 tareas. Los tests de AC2 «encode = `rtdbBoolean`» y AC9 «en el host sale `Boolean`» del plan se funden en T12: en
  el host son la misma aserción.
- T6 (caracterización de R1) fija también la escritura de AC10; T14 fija la lectura de un payload de 4.1.0.
- `spec-lint` no se ejecutó: este agente no tiene shell. Presupuesto y trazabilidad contados a mano (55 líneas;
  AC1–AC11 y R1 con tarea; sin marcadores de plantilla).

## Issue de seguimiento

Texto para el issue que abre el orquestador al abrir el PR (redacción funcional):

> **Título:** Exigir true/false en la marca de borrado cuando todos los iPhone usen la versión corregida
>
> Tras #76, iOS envía la marca de borrado de licencias, guías, compras y tiradas como true/false, como Android, y cada
> iPhone corrige una vez sus registros al sincronizar. La base remota todavía acepta también 0 y 1 para no rechazar los
> cambios de los iPhone que sigan con la 4.1.0.
>
> Cuándo hacerlo:
> - Se ha comprobado en un iPhone (o en el simulador) con la versión corregida que, al guardar y al borrar un registro,
>   la base remota guarda la marca como true/false y no como 1/0.
> - Ya no quedan usuarios de iOS con la 4.1.0 (según las estadísticas de versiones de App Store Connect).
>
> Qué hacer:
> - Que la base remota acepte solo true/false (o ausente) en la marca de borrado de los cuatro tipos de registro.
> - Desplegarlo y comprobar que guardar y borrar sigue funcionando en Android y en iOS.
>
> Si la comprobación en iPhone muestra que sigue llegando 1/0, no endurecer: hay que revisar el arreglo antes (plan B en
> `docs/decisions/0006-booleanos-nativos-hacia-rtdb-por-serializador-de-campo.md`).
