# Journal — Cupo anual por año natural y orden por fecha

Log de solo-añadir de esta feature. Nada aquí es normativo: lo son el spec, el plan y las tareas. Aquí
vive todo lo que si no los inflaría, para que sigan siendo baratos de releer. Los agentes lo leen por
secciones, nunca entero.

Añade las entradas al final de su sección. Nunca reescribas ni borres una anterior: táchala si resultó
ser incorrecta y di por qué.

## Descubrimiento

### 2026-12-10 — define: decisiones del owner (plan del sprint aprobado el 2026-12-10)

Los gates de `define` y `tasks` de este PR quedan preaprobados. Decisiones vinculantes:

1. Periodo = año natural con `today()` (`util/DateUtils.kt:49`, zona del sistema). RD 989/2015 art. 136 dice «hasta
   1.000 cartuchos anuales por arma» (100 para armas cortas) sin definir el año: el owner lo confirmará. Aislado en una
   función pura (`quotaPeriodOf`).
2. Se conserva el ajuste manual por año: el campo «Munición gastada» del formulario de guía (`GuiaFormState.kt:21,41,
   56,79`, `GuiaFormViewModel.kt:91-93`, `GuiaFormScreen.kt:191-199`) muestra el efectivo del año y guarda la
   diferencia como ajuste de ese año. Campos sugeridos: `ajusteGastado: Int = 0`, `ajusteAnio: Int? = null`.
3. La columna `gastado` se mantiene y se sigue escribiendo con el efectivo (la leen 3.x y 4.1.0, ver
   `specs/compra-guia-link/journal.md` «Deuda de diseño»), pero deja de ser la fuente.
4. Migración sin pérdida: en 2026 cada guía muestra lo de hoy: `ajusteGastado(2026) = max(0, gastado − Σ compras de
   2026 que cuentan)`. Test de migración Room obligatorio.

Fuera de alcance según el owner: cambiar cupos por guía, cartuchos sin límite de escopeta (art. 136.4), tareas
programadas.

### 2026-12-10 — define: inventario del cupo (#60)

Rutas bajo `shared/src/commonMain/kotlin/al/ahgitdevelopment/municion/`.

- `data/local/room/entities/Guia.kt`: `cupo` (49-50), `gastado` (52-53), `disponible()` (72, lo usa la UI).
  `porcentajeUsado`, `cupoAgotado`, `tieneCupoSuficiente`, `consumirCupo`, `liberarCupo` (75-90): sin llamadores (R2).
- `data/local/room/dao/GuiaDao.kt`: `getGuiasConCupoAgotado/Disponible` (38-42) y `resetAllGastado` (62-63) sin
  llamadores (R2). `getAllGuias` (20) y `getGuiasByTipoLicenciaFlow` (26) solo los usa el repo, que no tiene llamadores.
- `domain/usecase/GuiaQuota.kt:16-20` `adjustGastado(delta)`; implementado en `data/repository/GuiaRepository.kt:91-102`
  (lee la fila por `syncId`, suma, `coerceAtLeast(0)`, `update` + `enqueueUpsert` + drenado).
- Casos de uso: `CreateCompraUseCase.kt:32-42` (comprueba `disponible()`, guarda la compra y luego suma),
  `UpdateCompraUseCase.kt:24-54` (cuatro transiciones tienda/campo; ajusta la guía ANTES de actualizar la compra),
  `DeleteCompraUseCase.kt:21-39` (resta; `DeletedWithoutQuota` si la guía no está). Campo de tiro:
  `CreateCompraUseCase.kt:17-21`, valores `{"campo de tiro", "shooting range"}` sobre `Compra.tienda`.
- `Compra.kt`: `fecha` texto `dd/MM/yyyy` (43), `unidades` (39), `tienda` (52), `idPosGuia` (33), `guiaSyncId`
  (66-67), `deleted` (69), `fechaDate()` (75) vía `parseDdMmYyyy` (`util/DateUtils.kt:35-46`, tolera espacios y días
  sin cero; cualquier otro formato da null). El enlace es `data/sync/CompraGuiaLink.kt:17-23` (las compras heredadas
  pueden tener `guiaSyncId` nulo y derivar el id de `idPosGuia`): la suma por guía tiene que agruparse en Kotlin.
- UI que lee `disponible()`: `ui/guias/GuiaItem.kt:73-78,191`, `ui/compras/GuiaSelectionDialog.kt:53` (desde
  `ui/main/MainScreen.kt:78,108`, que toma `GuiaViewModel.guias`), `ui/forms/compra/CompraFormState.kt:33-34,129-132`
  (`fromCompra` devuelve las unidades si no es campo de tiro), `149` (`fromGuia`), `CompraFormViewModel.kt:77-80`.
  `GuiaViewModel.kt:29-31` expone `guiaRepository.guias`.
- Sync: la entidad se serializa tal cual (`SyncOutboxEnqueuer.kt:30-33`, `Json { ignoreUnknownKeys; encodeDefaults }`;
  `MunicionRtdbDatasource.writeGuia:46`, `setValue(entity) { encodeDefaults = true }`). Lectura:
  `data/sync/dto/FirebaseDtos.kt` `GuiaDto` (`gastado` en 55), `TolerantParsers.kt:121`. Las claves en RTDB son los
  nombres de propiedad (`gastado`, `cupo`), no los de columna: los campos nuevos serán `ajusteGastado` y `ajusteAnio`.
- Reglas: `database.rules.json:29-35` (`guias`: valida `syncId`, `updatedAt`, `deleted`, `cupo`, `gastado`; sin regla
  `$other`, así que claves nuevas se aceptan).
- Sync orquestado en `domain/usecase/SyncDataUseCase.kt:37-71`: guías y compras se descargan EN PARALELO. Por eso la
  normalización de guías heredadas no se puede hacer al parsear ni tras descargar guías: las compras pueden no estar.
- Room: `data/local/room/MunicionDatabase.kt` versión 33, migraciones manuales 23→33 (`MUNICION_MIGRATIONS`, privado,
  líneas 71-84). `MIGRATION_32_33` ya hace cálculo en Kotlin dentro de la migración (ids deterministas) y
  `MIGRATION_31_32` usa `nowMillis()`: hay precedente, pero aquí se descarta (D4). Solo existe `33.json` en
  `shared/schemas/al.ahgitdevelopment.municion.data.local.room.MunicionDatabase/`: el test de migración solo puede
  partir de 33. KSP de Room: `kspAndroid`, `kspIosArm64`, `kspIosSimulatorArm64` (`shared/build.gradle.kts:188-193`).
- DI: `di/Modules.kt:99` `singleOf(::GuiaRepository) bind GuiaQuota::class`; añadir `CompraDao` al constructor no
  toca Koin. Precedente de inyectar una función: `LicenseReminders(get(), get(), titles = ::reminderTitles)` (110);
  no hace falta porque `today` entra por el puerto (`currentPeriod()`).

### 2026-12-10 — define: inventario del orden (#63)

- `CompraDao.kt` 16, 19, 22, 25 `ORDER BY fecha DESC`; `LicenciaDao.kt` 16, 19, 22, 25 `ORDER BY fecha_caducidad ASC`,
  ambos sobre texto `dd/MM/yyyy`. `TiradaDao` mantiene su `ORDER BY` y ordena en el repo: mismo patrón aquí.
- Llamadores: `CompraRepository.kt:26` (`compras`, lo usa `CompraViewModel.kt:33`), `LicenciaRepository.kt:30`
  (`licencias`, lo usan `LicenciaViewModel.kt:25` y `GuiaViewModel.kt:39`). `CompraDao.getComprasByGuiaSyncId` (25),
  `LicenciaDao.getLicenciasByTipoFlow` (26) y `LicenciaRepository.getLicenciasByTipo` (33): sin llamadores.
- Reutilizable: `List<Tirada>.newestFirst()` (`entities/Tirada.kt:118-124`: `compareByDescending(nullsFirst())` sobre
  `fechaDate()`, empate `id` desc), aplicada en `TiradaRepository.kt:27`, probada en `commonTest` `TiradaOrderTest`.
- `Licencia.fechaCaducidadDate()` (`Licencia.kt:81`); `NO_EXPIRY_DATE = "31/12/3000"` (106) es una fecha válida, así
  que las licencias sin caducidad quedan detrás de las que caducan y delante de las de fecha inválida.

### 2026-12-10 — define: tests existentes y su encaje

- `commonTest/fakes/FakeGuiaQuota.kt` ajusta `gastado` en memoria; `FakeCompraStore.kt` guarda compras por id (borrar
  las quita del mapa). `CompraUseCasesTest.kt` tiene 14 tests con ~20 asserts de `gastado` sobre una guía con
  `gastado = 600` y `ajusteAnio` implícito nulo (heredada) y una compra de 100 fechada el 01/12/2026.
- Simulado a mano con la regla nueva (D4 + D6) y `today` = 10/12/2026: los 14 dan exactamente los mismos números
  (700, 600, 600, 650, 600, 500, 680, 600, 500, 600, 620/500, 650/500, 650/300/500/300, 300). Los asserts se
  conservan; solo cambia el montaje de `FakeGuiaQuota` (recibe el `FakeCompraStore` y un `today` fijo). Con `today`
  fijo los tests no se rompen al llegar 2027 (hoy, con `today()` real, la compra de 01/12/2026 dejaría de contar).
- `CompraFormStateTest.kt` compara con `guia.disponible()` y `+ compra.unidades`: sigue valiendo pasando el periodo
  de 2026.
- `androidHostTest` e `iosTest` existen vacíos. No hay `room-testing` ni infraestructura de tests de migración.

### 2026-12-10 — define: conocimiento consultado

- engram (proyecto y transversal): #587 «Compra-guía link rule» aplica (la suma agrupa con `CompraGuiaLink`). Nada
  sobre tests de migración Room ni orden por fecha más allá de #593 (log del `newestFirst` de tiradas).
- kmp-recipes 0.2.0: `testing/kotlin-test-turbine-fakes` (fakes a mano, nombres con `AC#`), `ui/i18n-compose-resources`.
  Sin receta de Room. Leídas desde la caché del plugin; este agente no puede invocar skills.
- android-skills 1.0.20 `testing-setup` (paso 7): recomienda tests instrumentados de BD. Sin aprobación de dispositivo
  → test de host (D10).

## Hallazgos

### 2026-12-10 — GitLive 2.4.0 ignora claves desconocidas al decodificar

`firebase-common-internal` v2.4.0, `decoders.kt`, `FirebaseClassDecoder.decodeElementIndex`: itera
`index until descriptor.elementsCount` y elige el elemento si no es opcional o si `containsKey(nombre)`. Nunca mira
claves del mapa que no estén en el descriptor, así que no lanza por ellas. Consecuencia: un cliente 4.1.0 decodifica
un `GuiaDto` con `ajusteGastado`/`ajusteAnio` sin descartar el registro (`MunicionRtdbDatasource.kt:77-87` lo habría
convertido en `(key, null)` si lanzara). API pública para fijarlo con un test: `public fun <T> decode(strategy:
DeserializationStrategy<T>, value: Any?): T`. Si `firebase-common-internal` no está en el classpath de test (puede
llegar como dependencia `implementation` de `firebase-database`), añadirlo solo a `androidHostTest`. Fuente leída en
GitHub (tag `v2.4.0`); los `-sources.jar` de `~/.gradle/caches/modules-2/files-2.1/dev.gitlive/` no se pueden abrir
desde este agente.

### 2026-12-10 — `BundledSQLiteDriver` no carga en el host con el artefacto Android

El AAR `androidx.sqlite:sqlite-bundled-android:2.6.2` (caché de transforms de Gradle) solo trae
`jni/{arm64-v8a,armeabi-v7a,x86,x86_64}/libsqliteJni.so`: ningún nativo de macOS ni de Linux. `testAndroidHostTest`
corre en la JVM del host (macOS arm64 en local, `ubuntu-latest` en CI, `build.yml:27,53`), así que con el classpath
Android el driver fallará al cargar `sqliteJni`. Propuesta (D10): `androidx.sqlite:sqlite-bundled-jvm:2.6.2` solo en
`androidHostTest`, que empaqueta nativos de host. Riesgo: clases duplicadas con el artefacto Android en el classpath
de test; el orden del classpath decide cuál se carga. Plan B: Robolectric + `androidx.sqlite:sqlite-framework`
(`AndroidSQLiteDriver`) con el constructor de `MigrationTestHelper` que recibe `Instrumentation`. Google desaconseja
Robolectric para BD (`developer.android.com/training/data-storage/room/testing-db`), por eso es el B.

### 2026-12-10 — `MigrationTestHelper` en Room 2.8.5

~~`androidx.room:room-testing` publica en Android un constructor sin `Instrumentation`:
`MigrationTestHelper(schemaDirectoryPath: Path, databasePath: Path, driver: SQLiteDriver, databaseClass: KClass<…>,
databaseFactory = { findAndInstantiateDatabaseImpl(databaseClass.java) }, autoMigrationSpecs = emptyList())`, más
`createDatabase(version): SQLiteConnection` y `runMigrationsAndValidate(version, migrations): SQLiteConnection` (API
común). Es una `TestRule` de JUnit4 (`@get:Rule`). El `databaseFactory` por defecto busca `MunicionDatabase_Impl` por
reflexión: lo genera `kspAndroid` y está en el classpath del host test. `schemaDirectoryPath` = `Path("schemas")`
relativo al directorio de trabajo del test (`shared/`).~~ Tachado en T1: ese constructor es del artefacto JVM; ver
«T1: `MigrationTestHelper` de Android no corre en host». Abrir la BD migrada con Room en el host no es viable
(`Room.databaseBuilder` en Android pide `Context`): el test lee las filas con SQL y la resolución se prueba aparte en
`commonTest`. `MIGRATION_33_34` tiene que ser `internal` para que el test la vea.

Para que la validación del esquema case, `ajuste_gastado` lleva `@ColumnInfo(defaultValue = "0")` igual que el
`DEFAULT 0` del `ALTER TABLE` (SQLite exige `DEFAULT` en una columna `NOT NULL` añadida).

### 2026-12-10 — enfoques descartados para el gastado heredado

- Normalizar con el periodo de `today` (la fórmula del owner tomada al pie de la letra en el momento de migrar): si
  la versión sale o se instala en enero de 2027, todo el contador viejo (que nunca se reinició) se atribuye a 2027 y el
  bug #60 dura un año más para todos. La decisión del owner nombra 2026 explícitamente: se ancla a 2026 (D4).
- Normalizar con el año de `updatedAt` de la guía: cambia lo que se ve hoy para guías sin tocar desde 2025 (contra la
  decisión 4) y los registros 3.x de RTDB no traen `updatedAt` (el parser pone 0).
- Calcular el ajuste dentro de `MIGRATION_33_34`: cubre la BD local pero no las guías heredadas que llegan por sync a
  una instalación nueva; además obliga a repetir en la migración `parseDdMmYyyy`, `CompraGuiaLink` y el filtro de campo
  de tiro. Con la normalización al leer (D4) la misma función sirve para los dos caminos.
- Normalizar al leer pero sin pasar la guía resuelta a `refreshGastado`: al añadir una compra de 2026 a una guía
  heredada, `gastado − Σ` se reduce en esas unidades y el efectivo no sube. Por eso D6.
- Ajuste negativo: deja «esconder» compras del cupo legal fijando un gastado menor. Se prefiere bloquear (D7) y que se
  corrijan las compras.
- `resetAllGastado` al detectar año nuevo (opción A): depende de abrir la app, dos dispositivos reinician y suben a la
  vez (gana la última escritura), y borra los ajustes.

### 2026-12-10 — efectos colaterales previstos

- Una compra de campo de tiro sobre una guía todavía heredada escribe la guía una vez (fija `ajusteAnio`), aunque el
  gastado no cambie. Después, `refreshedRow` devuelve null y no se escribe.
- Toda lectura de guía pasa a combinar con las compras no borradas (`getAllComprasFlow`). Volumen pequeño (decenas
  de guías, cientos de compras); sin índice nuevo.
- Las licencias del selector del formulario de guía (`GuiaViewModel.licencias`) también cambian de orden (AC11).

### 2026-12-10 — tasks: lectura de guía sin resolver fuera de R2

`GuiaRepository.getGuiaByNumero` (35) y `GuiaDao.getGuiaByNumero` (36) no tienen llamadores y devuelven la fila sin
resolver (contador viejo). R2 no los lista y T25 solo resuelve `guias`, `guiaBySyncId` y `getGuiaById`. No se añade
tarea en silencio: propuesta, sumarlos a R2 (borrar) con un `change` no material. Además, T25 (lecturas resueltas con
`today()` en el repositorio) no tiene test propio: el `GuiaRepository` necesita DAOs reales; lo cubren `AnnualQuotaTest`
y la compilación.

### 2026-12-10 — T1: `MigrationTestHelper` de Android no corre en host

`room-testing-android:2.8.5` (AAR en la caché de Gradle, `javap`) solo tiene constructores con `Instrumentation`; el
de `SQLiteDriver` es `(Instrumentation, File, SQLiteDriver, KClass, databaseFactory, autoMigrationSpecs)` y
`AndroidMigrationTestHelper.loadSchema` abre el esquema con `instrumentation.context.assets`. En el host no hay
`Instrumentation` ni assets, y el artefacto JVM (el del constructor con `Path`) llamaría al constructor JVM de
`DatabaseConfiguration`, que no existe en `room-runtime-android`. Lo que sí funciona: `sqlite-bundled-jvm` solo en
`androidHostTest` hace que `BundledSQLiteDriver` abra una BD en el host (macOS arm64) sin chocar con el artefacto
Android. El test de migración lee los esquemas exportados él mismo (`androidHostTest/.../ExportedSchema.kt`): crea la
v33 desde `33.json` y compara columnas (`PRAGMA table_info`) e índices con el esquema de la versión destino, que es lo
que valida Room al abrir. Test humo: v33 creada y comparada consigo misma, verde. `room-testing` no se añade.

### 2026-12-10 — T23: los esquemas de Room no estaban versionados

`.gitignore:81` (`*.LOCAL.*`, ficheros de mergetool) casa con `…data.local.room.MunicionDatabase` porque
`core.ignorecase=true` en macOS: `shared/schemas/` nunca se commiteó desde la migración KMP (el `33.json` versionado
era `app/schemas/…`, borrado en 4.1.0). El `33.json` local tiene el mismo `identityHash` que el de 3.3.0
(`cb95313454b079f1ad67e7a26b7470fb`): es el esquema real. Se añade `!shared/schemas/**` al final de `.gitignore` y se
commitean `33.json` (lo necesita el test de migración en CI) y `34.json`, ambos generados por KSP.

### 2026-12-10 — T25: `GuiaRepository` no se puede construir en un test

Intentado con Mokkery (`mock<GuiaDao>`, `mock<CompraDao>`): el compilador rechaza `mock<MunicionRtdbDatasource>()`
(`NO_CONSTRUCTOR_TO_STUB`: su `FirebaseDatabase` de GitLive no tiene constructor accesible), y el repositorio lo pide
en el constructor. Un test propio de las lecturas resueltas necesitaría una costura para RTDB (interfaz o puerto de
lectura), un cambio estructural fuera del plan. Queda cubierto por `AnnualQuotaTest` (`resolve`/`resolveAll`) y la
compilación; las tres lecturas (`guias`, `getGuiaById`, `guiaBySyncId`) son una línea cada una sobre esas funciones.
Propuesta para converge: un `R#` que extraiga la lectura remota a una interfaz si se quieren tests de repositorio.

### 2026-12-10 — T31: el bloqueo del guardado de guía no tiene test de VM

`GuiaFormViewModel` recibe `GuiaRepository`, que no se puede construir en un test (ver «T25»). AC7 se prueba en el
estado (`GuiaFormStateTest`: `withGastadoChecked()` da el error con la suma; `toGuia()` nunca guarda un ajuste
negativo); que `save()` no escriba con ese error y que `onGastado` lo limpie queda en el código del VM (dos líneas) sin
test propio. El error se muestra como `supportingText` del campo «Munición gastada»; no se extrae composable, así
que no hay `@Preview` nueva (T38).

### 2026-12-10 — implement: orden de escrituras y tests finos pedidos por el owner

- `UpdateCompraUseCase` y `DeleteCompraUseCase` ajustaban la guía ANTES de escribir la compra; ahora, como
  `CreateCompraUseCase`, escriben primero la compra y después `refreshGastado` (D6). Si la escritura de la guía
  falla, la compra ya está guardada o borrada y el caso de uso devuelve el fallo (igual que hacía `Create`); el
  efectivo sigue bien porque se deriva, solo queda viejo el espejo.
- La comprobación de cupo exige `diff > 0`: una compra que no toma cupo de este año (campo de tiro, otro año) no se
  rechaza aunque la guía esté por encima de su cupo (`disponible()` negativo). Antes, en tienda→tienda con `diff` 0
  tampoco se rechazaba; se mantiene.
- Tests finos con el `AC#` de este spec: AC17 en `util/DateOrderTest` (tiradas, sin tocar `TiradaOrderTest`) y AC16 en
  `CompraUseCasesTest` (compra de tienda de otro año cuya guía no está: se borra con el aviso).
- `:shared:compileKotlinIosSimulatorArm64` compila (el klib es posterior a la última edición); un fallo de
  compilación incremental de Kotlin (`DirtyData.dirtyLookupSymbols`) desapareció al repetir.

## Deuda de diseño

### 2026-12-10 — aviso `DeletedWithoutQuota` con el gastado derivado

Con el gastado derivado, borrar una compra cuya guía no está en el dispositivo ya no deja el cupo mal: cuando la guía
llegue, su efectivo excluirá la compra borrada. Solo queda viejo el espejo `gastado` en RTDB. El aviso «el cupo no se
ha ajustado» (`purchase_deleted_quota_unchanged`) se mantiene (AC16) para no ampliar el alcance. Disparador: siguiente
cambio en el borrado de compras o cuando no queden clientes ≤ 4.1.

### 2026-12-10 — periodo por guía o por licencia

`quotaPeriodOf(today)` no recibe la guía. Si el owner decide que el año cuenta desde la expedición de la guía o de la
licencia, la firma tiene que pasar a recibirla, y `ajusteAnio` a identificar el periodo por su fecha de inicio.
Disparador: respuesta del owner a Q1.

### 2026-12-10 — textos escritos a mano en `GuiaFormViewModel`

Como en los VMs de compra (`compra-guia-link`), los errores del formulario de guía están en español sin externalizar
(«Introduce la marca»…). Este spec solo externaliza el texto nuevo (D14). Disparador: cualquier cambio de i18n en
formularios.

### 2026-12-10 — repositorios sin test por la dependencia directa de RTDB (converge)

Sin test propio, por la misma causa: las lecturas resueltas de `GuiaRepository` (`guias`, `getGuiaById`,
`guiaBySyncId`) y su `refreshGastado` (T25, T26), y que `GuiaFormViewModel.save` no guarde con `gastadoError` (T31).
`MunicionRtdbDatasource` recibe un `FirebaseDatabase` de GitLive que no se puede construir ni simular, y todos los
repositorios lo piden. Riesgo concreto: `FakeGuiaQuota` reimplementa el cableado del repositorio, así que si una
lectura dejara de resolver (devolviera el espejo `gastado`), `CompraUseCasesTest` seguiría en verde. Hoy el cableado
son cuatro líneas sobre funciones probadas y converge lo revisó una a una. Propuesta, que necesita un `R#` o un
`change` (regla 6): que `MunicionRtdbDatasource` reciba `() -> FirebaseDatabase`. La clase y sus métodos ya son
`open`, así que un test podría heredar de ella sin Firebase. Después, `GuiaRepositoryTest` con DAOs falsos.
Disparador: el siguiente cambio en las lecturas o escrituras de `GuiaRepository` (p. ej. #76), o cualquier spec que
pida tests de repositorio o de ViewModel.

## Cambios tras la aprobación

### 2026-12-10 — R2 incluye `getGuiaByNumero` (no material)

Respuesta del owner a la pregunta del gate de `tasks` («tasks: lectura de guía sin resolver fuera de R2»): sí.
`GuiaRepository.getGuiaByNumero` y `GuiaDao.getGuiaByNumero` no tienen llamadores y devuelven el contador sin
resolver, así que se borran en R2. Actualizados: `plan.md` (lista de R2) y `tasks.md` (T3). No cambia ningún `AC#`.
El owner pide además, si es viable, un test propio para T25 y tests finos que citen `AC16`/`AC17` de este spec.

### <YYYY-MM-DD> — <qué cambió>

<Lo escribe el paso `change`: qué se movió, por qué y qué documentos se actualizaron.>

### 2026-12-10 — D10: test de migración sin `MigrationTestHelper` (no material)

El plan A de D10 partía de un hallazgo incorrecto (ver «T1» en Hallazgos). El plan B (Robolectric +
`AndroidSQLiteDriver`) necesita servir los esquemas como assets del host test del plugin KMP de Android y descargar
Robolectric; se descarta porque hay una vía más simple y ya comprobada: `BundledSQLiteDriver` con `sqlite-bundled-jvm`
y un lector propio de los esquemas exportados. Cubre lo mismo (filas, `gastado`, columnas nuevas y esquema final contra
`34.json`) sin dispositivo. Actualizados: `plan.md` (D10) y `tasks.md` (T1). No cambia ningún `AC#`.

## Hallazgos de converge

### <YYYY-MM-DD>

<Lo escribe el paso `converge`: qué criterios se verificaron y contra qué ficheros, qué dijeron los
checks y qué huecos se añadieron a `tasks.md`.>

### 2026-12-10 — converge: convergido, sin tareas nuevas

Diff revisado: `git diff origin/develop...HEAD` (14 commits, 50 ficheros). Rutas relativas a
`shared/src/commonMain/kotlin/al/ahgitdevelopment/municion/`.

Criterios contra el código y los tests (todos los nombres citan `cupo-anual-y-orden AC#`; los 17 AC tienen al menos uno):
- AC1, AC2: `domain/usecase/AnnualQuota.kt:22` (`quotaPeriodOf`) y `:25` (`unitsCounted`); lecturas resueltas en
  `data/repository/GuiaRepository.kt:35-43`. Tests: `AnnualQuotaTest`.
- AC3: `AnnualQuota.resolveAll` (`:48`, agrupa con `CompraGuiaLink`), `data/sync/TolerantParsers.kt:122-123`. El
  outbox sube la entidad entera (`MunicionRtdbDatasource.writeGuia`, `setValue(entity)`). Tests: `AnnualQuotaTest`, `TolerantParsersTest`.
- AC4: `AnnualQuota.kt:88` (D4), `data/local/room/MunicionDatabase.kt:38`, `:84` y `:421`. Tests: `AnnualQuotaTest`,
  `MunicionMigrationTest` (host), `TolerantParsersTest`.
- AC5, AC7: `ui/forms/guia/GuiaFormState.kt:55`, `:71`, `:97`; `GuiaFormViewModel.kt:98` y `:133`;
  `GuiaFormScreen.kt:198-201`. Tests: `GuiaFormStateTest`, `AnnualQuotaTest`.
- AC6, AC8, AC14, AC15, AC16: los tres casos de uso (`Create…:33-41`, `Update…:26-35`, `Delete…:21-33`);
  `ui/forms/compra/CompraFormState.kt:66` y `:134`. Tests: `CompraUseCasesTest`, `CompraFormStateTest`, `AnnualQuotaTest`.
- AC9: `AnnualQuota.refreshedRow` (`:62`) y `GuiaRepository.refreshGastado` (`:101`). Tests: `AnnualQuotaTest`,
  `GuiaFormStateTest`, `GuiaDtoCompatTest`. La copia `GuiaDto410` coincide campo a campo (22) con `GuiaDto` en `origin/master`.
- AC10–AC13: `util/DateOrder.kt`, `Compra.kt:104`, `Licencia.kt:127`, `CompraRepository.kt:28`,
  `LicenciaRepository.kt:32`. Tests: `CompraOrderTest`, `LicenciaOrderTest`. AC17 y R1: `Tirada.kt:120`; `DateOrderTest`,
  y `TiradaOrderTest` no se ha tocado.
- R2: borrado comprobado en el diff de `GuiaDao`, `CompraDao`, `LicenciaDao`, `Guia` y los repositorios; compila.

Checks (`gradle-signal.sh`), todos OK: `:shared:ktlintCheck`, `:shared:testAndroidHostTest` (repetido con `--rerun`:
133 tests, 0 fallos), `:shared:compileAndroidMain`, `:shared:compileKotlinIosSimulatorArm64` y `:androidApp:assembleDebug`.
`spec-lint.sh cupo-anual-y-orden` OK.

Comprobaciones pedidas:
- Esquemas: borrado `34.json` y regenerado con `:shared:kspAndroidMain --rerun :shared:copyRoomSchemas`, sale igual
  byte a byte (`cmp`). `33.json` generado por KSP en un worktree de `origin/develop` (versión 33), también igual byte a
  byte. Los dos están versionados, y `!shared/schemas/**` funciona: un `NN.json` nuevo aparece como untracked.
  `sqlite-bundled-jvm` 2.6.2 trae nativos `linux_x64`, que es lo que necesita el CI (`ubuntu-latest`).
- `commonMain`: ninguna API de JVM en las líneas añadidas (`java.*`, `String.format`, `System.*`, `runBlocking`,
  `GlobalScope`). `androidMain`, `iosMain` y los shells no leen `gastado`.
- Strings: `error_gastado_below_purchases` está en `values/strings.xml:313` (es) y en `values-en/strings.xml:301` (en).
  Sin composable nuevo sin estado, así que no hace falta `@Preview`.
- Periodo: `quotaPeriodOf` es el único sitio que define el año. `ajusteAnio` sale de `period.start.year`
  (`AnnualQuota.kt:82`, `GuiaFormViewModel.kt:52`). `endOfYearDdMmYyyy` es anterior y es de la caducidad de licencias.
- Tests debilitados: en `commonTest` solo cambia el montaje de `FakeGuiaQuota` y de `CompraFormState`; no se borra
  ningún assert.
- Documentos: los tres en `implementado` y commiteados (6a49cc5); ADR 0004 en `docs/decisions/`.

T25/T31 sin test propio: no bloquea. La lógica de AC1–AC3 y AC7 vive en funciones puras con tests. El cableado sin
test (cuatro líneas en el repositorio y dos en el VM) se ha revisado aquí. Las dos únicas lecturas en crudo son
`getAllGuiasIncludingDeleted` en el merge de sync y `getGuiaBySyncId` dentro de `refreshGastado`, y las dos son
correctas. La costura que lo haría testeable es estructural; queda como deuda con disparador («repositorios sin test
por la dependencia directa de RTDB»).

Observación sin tarea: `Update` y `Delete` ahora escriben la compra antes de `refreshGastado` y devuelven el fallo de
este. Si falla la escritura de la guía, la UI muestra un error aunque la compra ya se haya guardado o borrado; en
`Create` (como en `develop`), reintentar la duplica. Con el gastado derivado, ese fallo solo deja viejo el espejo
(D6). Alternativa: registrarlo en `crashReporter` y devolver éxito. No se cambia sin decisión del owner.

No comprobado: dispositivo (actualizar desde 4.1.0 con datos reales), CI de la rama (sin push), clientes 3.x con claves
desconocidas (A1) y despliegue de reglas (D13).

## Excepciones

- Despliegue de `database.rules.json` (D13): fuera de este PR; lo hace el owner con su aprobación.
- Verificación en dispositivo (actualizar desde 4.1.0 con datos reales): no aprobada en `define`; queda para el owner.
