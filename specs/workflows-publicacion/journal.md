# Journal — Workflows de publicación con ensayo

Log de solo-añadir de esta feature. Nada aquí es normativo: lo son el spec, el plan y las tareas. Aquí
vive todo lo que si no los inflaría, para que sigan siendo baratos de releer. Los agentes lo leen por
secciones, nunca entero.

Añade las entradas al final de su sección. Nunca reescribas ni borres una anterior: táchala si resultó
ser incorrecta y di por qué.

## Descubrimiento

### 2026-12-10 — define (worktree `feature/66-workflows-publicacion`)

Ficheros y estado de partida:

- `.github/workflows/deploy-android.yml` (63 líneas) y `deploy-ios.yml` (58): disparo `push: tags: ["v*"]` y
  `workflow_dispatch` con un único input `tag` (obligatorio). Checkout con `ref: inputs.tag || ref_name`.
- `androidApp/fastlane/Fastfile`: `release_from_tag` (10–39) e `internal` (43–71) duplican cálculo de versionCode,
  `gradle assembleRelease` y `upload_to_play_store` (borrador, APK, `skip_upload_aab`).
- `iosApp/fastlane/Fastfile`: `build` (137), `beta` (168), `release_from_tag` (254) repiten `match` + `build_app`.
  `beta` y `release_from_tag` usan `increment_build_number`/`increment_version_number` (mutan el pbxproj).
- `androidApp/build.gradle.kts:55-83`: la firma release solo se aplica si `keystore.properties` apunta a un fichero
  existente; si no, `assembleRelease` termina en verde con un APK sin firmar.
- `iosApp/Configuration/Config.xcconfig:15-16`: `CURRENT_PROJECT_VERSION=4`, `MARKETING_VERSION=4.1.0`.
  `project.pbxproj:399,438` repite `CURRENT_PROJECT_VERSION = 4` a nivel de target (pisa el xcconfig).
  `MARKETING_VERSION` solo vive en el xcconfig; `GENERATE_INFOPLIST_FILE = YES` e `iosApp/Info.plist` no
  define `CFBundleShortVersionString`. El xcconfig se referencia con `baseConfigurationReferenceAnchor` /
  `baseConfigurationReferenceRelativePath` (formato de carpetas sincronizadas), no con `baseConfigurationReference`.
- `Gemfile` solo `gem "fastlane"`; `Gemfile.lock`: fastlane 2.237.0, PLATFORMS `arm64-darwin-25` y `ruby`, Bundler 2.7.2.
- `build.yml` compila el framework iOS de simulador; el `xcodebuild` de la app está comentado: el archivo de la
  app nunca se ha construido en CI.
- Secretos: `FASTLANE_ITC_TEAM_ID` se referencia en `deploy-ios.yml:55` y no existe; el Appfile iOS (21) lo ignora
  si está vacío. `REVENUECAT_PLAY_SDK_KEY_TEST` y `GOOGLE_WEB_CLIENT_ID` no hacen falta en el despliegue que no los
  pasa (el primero solo se usa si el APK es depurable; el segundo solo en Android).

Defectos encontrados en los flujos y lanes (motivo de que nunca se fiara de ellos):

1. Checkout del tag en el dispatch: obliga a que el tag exista y ejecuta el Fastfile del tag (sin `dry_run`).
2. Sin modo ensayo: el tag y el dispatch suben siempre.
3. `rescue → 1` en el versionCode (Android 15-19, 47-51): una cuenta de servicio rota da versionCode 1 y el
   fallo llega tarde, en la subida; un ensayo sin subida pasaría en verde.
4. Firma Android opcional y silenciosa (ver arriba): el lane solo fallaría en la subida por fichero no encontrado.
5. Versión iOS: `increment_version_number` con `MARKETING_VERSION` solo en el xcconfig y referencia con el formato
   nuevo puede no aplicarse; el IPA saldría con 4.1.0 sea cual sea el tag. No verificado; D5 lo evita.
6. Tag: Android no valida el formato; iOS acepta `-rc1`, que App Store rechaza en `CFBundleShortVersionString`.
7. fastlane 2.237.0 no trae fastlane#30196: el falso error de altool tumba `beta` y `release_from_tag`.
8. Secretos interpolados con `${{ }}` dentro de `run:` (`echo '…JSON…'` entre comillas simples): frágil e
   inseguro como patrón; mejor `env:` + `printf`.
9. `FASTLANE_ITC_TEAM_ID` inexistente (inocuo hoy, confuso).
10. `Gemfile.lock` sin `x86_64-linux`: el runner de Ubuntu depende del fallback `ruby` y compila extensiones nativas.
11. Sin `permissions:` en los flujos: el `GITHUB_TOKEN` hereda el permiso por defecto del repositorio.

Conocimiento reutilizable: engram #5 (recetas `ci-cd-github-actions` y `fastlane-release`), engram #51 (match y
`.p8`). Sin observaciones previas en engram sobre el error de altool; la nota de memoria del proyecto sobre el
«falso error de altool en `fastlane beta`» coincide con el ticket.

## Hallazgos

### 2026-12-10 — falso error de altool: arreglado aguas arriba en fastlane 2.240.0

- `FastlaneCore::AltoolTransporterExecutor` marca error cualquier línea que case con
  `/(?:\*\*\*\s*)?ERROR:\s+(.+)/i`. En 2.237.0 no hay nada que lo deshaga.
- Commit 7372178 (fastlane#30196, 2026-09-13) añade
  `@errors.clear if @all_lines.any? { |line| line.include?("UPLOAD SUCCEEDED with no errors") }`.
  Publicado en 2.240.0 (2026-09-14). Última versión a 2026-12-10: 2.242.0 (2026-11-16).
- Issue fastlane#30586 (cerrado 2026-11-12) es exactamente este caso: `ERROR: [ContentDelivery.Uploader.…] Failed to
  create URL for 'CDUploaderStateInfoResumeFilePath'… The file doesn't exist.` seguido de «UPLOAD SUCCEEDED with
  no errors», con Xcode 27.2. Su autor lo comprobó con un stub: 2.236.1 devuelve fallo; 2.241.2, éxito. La línea
  ERROR sigue siendo un bug de Apple.
- 2.241.0 trae además #30345 (subir el binario que construyó gym, no el más reciente del directorio).
- Fuentes: https://github.com/fastlane/fastlane/pull/30196 · https://github.com/fastlane/fastlane/issues/30586 ·
  https://api.github.com/repos/fastlane/fastlane/releases

### 2026-12-10 — `workflow_dispatch` y `--ref`

- Docs de GitHub: «This event will only trigger a workflow run if the workflow file exists on the default branch.»
  `develop` ya tiene los dos flujos con el input `tag`.
- Manual de `gh workflow run`: `--ref` es «Branch or tag name which contains the version of the workflow file you'd
  like to run». El run usa el fichero (y sus inputs) de esa ref; `GITHUB_REF` es la ref del dispatch.
- Misma página de GitHub: «Once a workflow has run at least once, you can dispatch it against any branch or tag via
  the GitHub API or GitHub CLI.» Los flujos de despliegue nunca han corrido: el dispatch contra la rama puede ser
  rechazado. Plan B: merge y `--ref develop`.
- No verificado: contra qué versión del fichero valida GitHub los inputs (`dry_run` inexistente en `develop`).

### 2026-12-10 — alternativas descartadas

- Consulta a App Store Connect tras un error de subida: la build no aparece en `builds` hasta que empieza el
  procesado (minutos, habría que sondear) y no verifiqué si Spaceship expone `buildUploads`. El arreglo de
  fastlane cubre la salida exacta del caso.
- `validate_only` de supply en el ensayo Android: validaría versionCode y firma contra Play sin publicar, pero el
  dueño fijó que el ensayo no llame a la subida.
- `increment_version_number`: en master escribe `MARKETING_VERSION` en el pbxproj y en el xcconfig base, pero solo
  si la clave ya existe; con el formato `baseConfigurationReferenceAnchor` no está claro que xcodeproj 1.28.1
  encuentre el xcconfig. `xcargs` no depende de eso.

### 2026-12-10 — tasks: límites de los checks locales

- `minitest` y `test-unit` no están en `Gemfile.lock`; son gemas empaquetadas, no por defecto, y `bundle exec`
  no las carga. El test de AC3 usa una aserción simple y el código de salida (sin dependencias nuevas). Confirmar en
  implement.
- AC8 Android no se ejecuta en rojo: con el lane de hoy, `RELEASE_TAG=4.2` pasa, el `rescue` da 1 y llega a
  `assembleRelease` (check caro). Solo se ejecuta tras validar el tag y quitar el `rescue`, que añade una segunda
  barrera sin credenciales.
- `release_from_tag` iOS llama a `setup_ci` en su primera línea. Si el entorno tiene `CI`, crea un llavero temporal
  y lo pone por defecto en el Mac. Por eso el tag se valida antes y los checks locales corren sin `CI`.
- La caracterización de R1/R2 es estática (`fastlane lanes` y parámetros de cada acción): ejecutar los lanes
  implica builds de release o subidas.

### 2026-12-10 — implement T1: recetas `fastlane-release` y `ci-cd-github-actions` frente al plan

Leídas de `kmp-recipes` 0.2.0 (`skills/build-release/`). Diferencias que el plan mantiene a propósito:

- versionCode: la receta toma el máximo de las pistas `production`, `beta`, `alpha` e `internal`, con `rescue → []`
  por pista. Aquí se queda solo `internal` (como hoy) y sin `rescue` (AC9): el `rescue` por pista tapa también una
  credencial rota. Mirar todas las pistas queda como deuda (abajo).
- Checkout: la receta usa `ref: inputs.tag || github.ref` y `fetch-depth: 0`. Aquí la ref del evento (D2) y sin
  `fetch-depth`: los flujos siempre pasan `RELEASE_TAG`, así que el `git describe` del lane Android no se usa en CI.
- Secretos: la receta interpola `${{ secrets.* }}` dentro de un heredoc en `run:`. Aquí `env:` + `printf '%s'` (plan).
- `setup_ci`: la receta borra `MATCH_KEYCHAIN_NAME`/`MATCH_KEYCHAIN_PASSWORD` antes. Los flujos de aquí no los
  definen; no se añade.
- La receta valida que `google-services.json` decodificado sea JSON. No está en el plan; si el secreto está mal,
  falla la compilación de Gradle (más tarde, pero antes de subir).
- `latest_testflight_build_number(initial_build_number: 0)` en la receta; aquí la app ya tiene builds, sin cambio.
- Coinciden: release por tag `v*`, `match` readonly en CI, borrador en Play, `skip_submission`, auth por token.

### 2026-12-10 — implement T2: línea base

- `ruby 3.4.9 (arm64-darwin25)`, Bundler 2.7.2, `bundle exec fastlane --version` → `fastlane 2.237.0`.
- `actionlint`: no instalado. T26 usa la carga YAML con Ruby.
- Entorno del agente sin `CI`, `GITHUB_*`, `FASTLANE_*`, `MATCH_*`, `APP_STORE_*`, `SUPPLY_*` ni `PLAY_*`.

### 2026-12-10 — implement T3: caracterización de los lanes (antes de R1 y R2)

`bundle exec fastlane lanes`: Android `release_from_tag`, `internal`; iOS `bootstrap_match`, `match_certificates`,
`build`, `beta`, `upload_store_assets`, `release_from_tag`. Parámetros por acción:

- Android (los dos lanes): `google_play_track_version_codes(track: "internal").max.to_i + 1` con `rescue → 1`
  (`internal` solo si no llega `version_code`); `gradle(task: ":androidApp:assembleRelease", project_dir: "..",
  properties: {appVersionName, appVersionCode})`; `upload_to_play_store(track: "internal", release_status: "draft",
  apk: "../androidApp/build/outputs/apk/release/androidApp-release.apk", skip_upload_aab/metadata/images/screenshots:
  true)`. `release_from_tag`: tag de `RELEASE_TAG` o `git describe`, `sub(/^v/, "")`, sin validar formato.
- iOS `build`: `prebuild_kotlin_framework(Release)` → token ASC → `match(type: "appstore", readonly: true,
  app_identifier: [BUNDLE_ID], api_key:)` → `build_app(project, scheme, configuration: "Release", export_method:
  "app-store", export_options: {provisioningProfiles}, xcargs: APPSTORE_SIGNING_XCARGS, include_bitcode: false,
  include_symbols: true, clean: true)`.
- iOS `beta`: token → `latest_testflight_build_number(app_identifier:, api_key:).to_i + 1` → `increment_build_number`
  → `increment_version_number` si llega `version_name` → prebuild → `match` → `build_app` (igual) →
  `upload_to_testflight(api_key:, app_identifier:, skip_waiting_for_build_processing: true, distribute_external:
  false, skip_submission: true)`.
- iOS `release_from_tag`: `setup_ci(keychain_name: "municion-temp.keychain")` → tag → `parse_tag` (admite sufijo) →
  token → número siguiente → `increment_version_number` + `increment_build_number` → prebuild → `match` →
  `build_app` (igual) → `upload_to_testflight` (igual).
- Directorios: fastlane ejecuta las acciones desde el padre de `fastlane/` (`androidApp/`), pero el cuerpo del lane
  en Ruby corre en `fastlane/`. Por eso las rutas relativas de las acciones (`..`, `../androidApp/…`) no valen para
  un `File.exist?` hecho en Ruby: T15 usa rutas absolutas desde `__dir__`.

### 2026-12-10 — implement T4–T6: R1 y R2

- R1 (`7d269b5`): `next_version_code` (con el `rescue → 1` de hoy), `build_signed_apk(version_name:, version_code:)`
  y `upload_apk_draft`, más la constante `RELEASE_APK` con la misma ruta relativa. Parámetros idénticos a T3.
- R2 (`ae9a302`): `archive_release_ipa(api_key:, build_number: nil, version_name: nil)` con los `increment_*` si
  llegan, prebuild, `match` y `build_app` sin cambios de parámetros. Único cambio observable: `build` pide el token
  de App Store Connect antes del prebuild de Kotlin (antes, después); falla antes si falta la clave.
- Comprobado: `ruby -c` de los dos Fastfiles y `fastlane lanes` con la misma lista que T3. No se ejecuta ningún lane
  (todos compilan release o llaman a las tiendas).

### 2026-12-10 — implement T7–T18: test de altool, fastlane 2.242.0 y lanes

- T7, rojo: `bundle exec ruby iosApp/fastlane/test/altool_upload_result_test.rb` con 2.237.0 sale 1; falla el caso
  AC3 (`execute` devuelve `false`), pasa el control (un rechazo real sigue siendo fallo). Sin minitest: `exit 0/1`.
- Sorpresa: en la primera pasada con 2.242.0 falló el control. `FastlanePty` puede perder la salida de un comando que
  termina al instante en macOS (fastlane#21792, citado en su propio código); sin líneas no hay errores y cuenta como
  éxito. Eso también haría pasar el caso AC3 en vacío. El test ahora exige que fastlane lea todas las líneas (si no,
  falla con «fastlane read N of M lines») y mantiene abierto el pty con `cat …; sleep 0.5`. Endurecido, no debilitado:
  rojo de nuevo con 2.237.0 (3 de 3, vía `BUNDLE_GEMFILE` con el lock anterior en `/tmp`) y verde con 2.242.0 (6 de 6).
- T9: `bundle update fastlane --conservative` → 2.242.0. Arrastra lo que pide su gemspec: faraday 1.10.6 → 2.16.0
  (fuera `faraday_middleware` y los adaptadores 1.x), rubyzip 2.4.1 → 3.7.1, security 0.1.5 → 0.4.0,
  terminal-table 3 → 4, y gemas nuevas `irb`, `rdoc`, `rbs`, `prism`, `erb`, `cgi`, `net-http`. `prism` trae
  variantes nativas `arm64-darwin` y `x86_64-linux-gnu`. `bundle lock --add-platform x86_64-linux` añadido.
- T10: con el lock anterior (2.237.0), `fastlane lanes` en `iosApp/` sale 1 en «Verifying fastlane version».
- T8 → T11: `RELEASE_TAG=v4.2.0-rc1 APP_STORE_CONNECT_API_KEY_ID= … ios release_from_tag` fallaba por la clave
  tras `setup_ci` (sin `CI`: «Not running on CI, skipping»; el llavero por defecto sigue siendo `login`). Ahora falla
  por el tag y no llega a `setup_ci`.
- T14, AC9 sin red: `RELEASE_TAG=v4.2.0 SUPPLY_JSON_KEY=<fichero que no es JSON> JAVA_HOME=/nonexistent … android
  release_from_tag` sale 1 en `google_play_track_version_codes` («Invalid default value for json_key»); con el
  `rescue` de antes habría seguido a `assembleRelease` con versionCode 1. `JAVA_HOME` roto era la red de seguridad
  para que un fallo del lane no lanzara una compilación release.
- T15: `RELEASE_APK` absoluto desde `__dir__` y borrado antes de compilar, para que un APK firmado de una compilación
  anterior no tape uno sin firmar.
- T16–T17: `Info.plist` no define `CFBundleVersion` ni `CFBundleShortVersionString` (`GENERATE_INFOPLIST_FILE`): los
  dos salen de los build settings, así que `xcargs` llega. `get_ipa_info_plist_value` probado con un IPA de juguete
  (`Payload/iosApp.app/Info.plist`): devuelve `4.2.0` y `50` como cadenas; el lane compara con `to_s`.
- T18: `internal` y `beta` no miran `dry_run` y siguen subiendo. Cambios respecto a T3: sin `rescue`, APK
  comprobado, versión por `xcargs` y verificada. `beta` ya no deja `project.pbxproj` modificado (antes
  `increment_build_number` lo reescribía en cada subida local).

### 2026-12-10 — implement T19–T30: flujos, docs y validación

- Flujos: el guardián es el primer paso (antes del checkout) y no usa `if:`: falla si `RELEASE_DRY_RUN` es `false` y
  `GITHUB_REF` no es `refs/tags/$RELEASE_TAG`. En un tag empujado siempre coincide. Simulado en local con bash para
  cinco casos (tag empujado; ensayo desde rama; real desde `develop`; real desde otro tag; real desde el tag): solo
  los dos reales fuera del tag salen 1.
- `RELEASE_TAG` y `RELEASE_DRY_RUN` van en el `env:` del job; `inputs.tag` llega al guardián como variable, nunca
  interpolado en el script. Keystore y cuenta de servicio en `$RUNNER_TEMP` (fuera del checkout);
  `PLAY_SERVICE_ACCOUNT_JSON_PATH` con `runner.temp`, ruta absoluta.
- `ruby -ryaml` carga los tres flujos (sin `actionlint` instalado). Todos los `secrets.*` están en bloques `env:`.
- fastlane 2.242.0 exige Ruby ≥ 3.2; las gemas nuevas del lock (`prism`, `rbs` ≥ 3.3) admiten la 3.3 de CI.
- T25: `ruby -c` de los dos Fastfiles y del test; `fastlane lanes` sale 0 en los dos directorios con la lista de T3;
  `fastlane 2.242.0`; test de AC3 verde.
- T27: `RELEASE_TAG=4.2 … android release_from_tag` y `RELEASE_TAG=v4.2.0-rc1 … ios release_from_tag` salen 1 por
  el tag, sin pasos de `gradle`, `google_play_*`, `setup_ci` ni `match`.
- T28, revisión: AC5 (dispatch sin tocar → `true`; lanes sin variable → ensayo), AC6 (checkout sin `ref:`), AC7
  (guardián), AC9 (sin `rescue`; comprobado sin red en T14), AC10 (APK borrado antes y comprobado después), AC11
  (`xcargs` + `get_ipa_info_plist_value`; falla antes de `upload_to_testflight`), AC12 (`UI.important` con versión y
  número en los dos lanes), AC13 (`internal` y `beta` no leen `dry_run`). Sin huecos nuevos.
- T29: ADR 0007 (ver «Cambios tras la aprobación»). `new-adr.sh` regenera el índice entero y cambiaba también el
  estado de 0002 y 0003 (sus ficheros dicen «aceptada», el índice «propuesta»); se dejó solo la fila nueva para no
  chocar con otros PR del sprint. El índice queda desfasado en esas dos filas.

## Deuda de diseño

### 2026-12-10 — vista en define, fuera de este ticket

- `CURRENT_PROJECT_VERSION` duplicado en `Config.xcconfig:15` y en el target del pbxproj (399, 438), que gana. Con
  D5 ya no se escribe en ninguno; el `CLAUDE.md` dice que la versión vive en el xcconfig. Disparador: el próximo
  cambio de versión local o una limpieza de configuración de Xcode.
- El ensayo Android no comprueba que el APK esté firmado con la clave de Play (huella SHA-256), solo que esté
  firmado. Disparador: una subida rechazada por clave, o adoptar Play App Signing (#73).
- `validate_only` de supply daría un ensayo Android más fuerte (Play valida versionCode y firma sin publicar).
  Disparador: que el dueño acepte que el ensayo toque una edición de Play sin confirmarla.
- `build.yml` no archiva la app iOS (paso comentado): el primer `xcodebuild archive` en CI será el del ensayo.
- La firma release opcional de `androidApp/build.gradle.kts` es la causa del APK sin firmar; el plan la ataja en el
  lane (AC10). Hacer que Gradle falle sin `keystore.properties` en release cambiaría los builds locales sin clave.

### 2026-12-10 — vista en implement

- versionCode solo de la pista `internal` (la receta `fastlane-release` mira las cuatro pistas). Si alguna vez se
  sube a otra pista un código mayor, Play rechazará el repetido en la subida. Disparador: subir fuera de `internal`
  o promocionar desde CI.
- `Gemfile.lock` lista `arm64-darwin-25`, `ruby` y `x86_64-linux`. Si la Ruby del runner `macos-26` informa otra
  plataforma, Bundler cae a la variante `ruby` y compila `prism` desde fuente (más lento, no roto). Disparador: el
  ensayo iOS en CI (AC2) tarda o falla en `setup-ruby`.
- `docs/decisions/README.md` dice «propuesta» para 0002 y 0003, que están aceptadas. Disparador: el próximo
  `new-adr.sh` lo regenera.

### 2026-12-10 — vista en converge

- iOS no tiene el equivalente de `next_version_code`/`upload_apk_draft` de R1: `beta` y `release_from_tag` repiten
  `latest_testflight_build_number(...).to_i + 1` y los cinco parámetros de `upload_to_testflight`
  (`iosApp/fastlane/Fastfile:202-217` y `260-277`). Si uno cambia (p. ej. `distribute_external` o un changelog), la
  subida de CI deja de ser la de `beta`. Arreglo: helpers `next_testflight_build(api_key)` y
  `upload_ipa_to_testflight(api_key)`. Disparador: el próximo cambio en cualquiera de los dos lanes.
- `parse_tag` y `dry_run?` están copiados en los dos Fastfiles (Android 16-26, iOS 56-66). Si uno relaja la regla del
  tag, un mismo tag publica en una sola plataforma. Disparador: tocar la regla del tag o el modo ensayo.
- Un secreto que falte deja vacío su valor en `local.properties`: `localProperty()` de `shared/build.gradle.kts:23`
  devuelve `""` sin fallar, el ensayo sale verde y el binario lleva ids de AdMob o la clave de RevenueCat vacíos.
  Hoy existen los 27 secretos que citan los flujos (`gh secret list`, solo nombres). Arreglo: que los pasos «Render
  local.properties» fallen ante un valor vacío. Disparador: renombrar, borrar o añadir un secreto.

## Cambios tras la aprobación

### 2026-12-10 — número del ADR: 0007

Otro PR del sprint tomó 0004 (aviso del coordinador). `new-adr.sh` lo creó como 0004 en este worktree y se renombró
a `docs/decisions/0007-publicacion-por-tag-con-ensayo-manual.md` antes del commit; fila del índice, T29 y `CLAUDE.md`
apuntan a 0007. No es material: spec y plan no citaban el número.

### <YYYY-MM-DD> — <qué cambió>

<Lo escribe el paso `change`: qué se movió, por qué y qué documentos se actualizaron.>

## Hallazgos de converge

### 2026-12-10 — converge: convergido, con AC1, AC2 y AC13 pendientes de ejecución real

Diff `origin/develop...HEAD` (18 commits). Sin Kotlin: no aplican Gradle, ktlint, strings ni `@Preview`.

Checks (sin `CI` en el entorno; ningún lane de publicación ejecutado):

- `ruby -c` de los dos Fastfiles y de `iosApp/fastlane/test/altool_upload_result_test.rb`: Syntax OK.
- `bundle exec fastlane lanes`: sale 0 en `androidApp/` (2 lanes) y en `iosApp/` (6 lanes; «matches the minimum
  requirement of 2.240.0»). `fastlane --version`: 2.242.0.
- Test de altool: 2 PASS, sale 0 (AC3 y el control del rechazo real).
- `YAML.load_file` de `build.yml`, `deploy-android.yml` y `deploy-ios.yml`: OK. `actionlint` no instalado.
- `parse_tag` y `dry_run?` evaluados aislados de cada Fastfile, con `UI` simulado: `v4.2.0` → `4.2.0`; `4.2`,
  `v4.2`, `v4.2.0-rc1`, `v4.2.0\n` y `refs/tags/v4.2.0` fallan. Ensayo salvo `false` exacto (vacío, `False` o sin
  variable → ensayo); la opción del lane manda sobre `RELEASE_DRY_RUN`.
- Paso «Check the release ref» de los dos flujos ejecutado con bash y el entorno de seis casos: tag empujado (0),
  ensayo desde rama (0), real desde rama (1), real desde `develop` (1), real desde el tag (0), real desde otro tag (1).
- `Gemfile.lock`: PLATFORMS `arm64-darwin-25`, `ruby`, `x86_64-linux`; `prism` con variantes `arm64-darwin` y
  `x86_64-linux-gnu`. Todas las gemas del lock admiten Ruby 3.3. Bundler 2.7.2 `validate_platforms!` no falla si
  `ruby` está bloqueada, así que otra versión de Darwin en el runner no rompe `setup-ruby`.
- Secretos: los 27 nombres de `secrets.*` de los dos flujos existen en el repositorio (`gh secret list`).
- `./scripts/sdd/spec-lint.sh workflows-publicacion`: ok, 0 avisos.

Trazas:

- AC1: `deploy-*.yml` `on.push.tags: ["v*"]` y `RELEASE_DRY_RUN` → `false` en push; lanes suben en la rama `else`
  (Android `Fastfile:73-75`, iOS `Fastfile:270-278`). Ejecución real: la primera publicación por tag.
- AC3: `altool_upload_result_test.rb` + `Gemfile.lock` 2.242.0 + `min_fastlane_version` (`iosApp/fastlane/Fastfile:26`).
- AC4: `CLAUDE.md` «Releases» (tag, ensayo, reintento, lanes, ADR 0007).
- AC5: input `dry_run` `default: true`; `dry_run?` (Android 24, iOS 64).
- AC6: `actions/checkout@v4` sin `ref:`.
- AC7: primer paso de los dos flujos, antes del checkout.
- AC8: `parse_tag` antes de cualquier red (Android 63-65; iOS 251-256, antes de `setup_ci`).
- AC9: `next_version_code` sin `rescue` (Android 30-32).
- AC10: `build_signed_apk` borra y comprueba `androidApp-release.apk` (Android 34-45).
- AC11: `archive_release_ipa` con `xcargs` y `get_ipa_info_plist_value` (iOS 115-153). Esa acción captura sus errores
  y devuelve `nil`; la comparación con `to_s` lo convierte en fallo.
- AC12: `UI.important` con versión y número (Android 72, iOS 269).
- AC13: `internal` y `beta` no leen `dry_run` y suben siempre.
- R1 y R2: helpers en Android 30-57 e iOS 115, usados por todos los lanes previstos.

`latest_testflight_build_number` toma el build subido más reciente (`get_build_uploads`, `-uploadedDate`), no el
máximo; igual en 2.237.0 y 2.242.0 (sin diferencias en ese método).

Hallazgos (ninguno bloquea; sin tareas nuevas):

- Deuda nueva en «Deuda de diseño — vista en converge»: duplicación residual en el Fastfile iOS, helpers copiados entre
  plataformas y secretos vacíos que no fallan.
- Riesgo operativo: un tag empujado ejecuta los flujos y Fastfiles del commit etiquetado. Etiquetar un commit
  anterior a este cambio (p. ej. `v4.1.0` sobre `master` `23907a7`, hoy sin tag) lanzaría los flujos viejos: subida
  real sin ensayo y `rescue → 1`. Los tags deben ir sobre commits que contengan este PR.

No comprobado: AC2 (ensayo en CI con secretos reales, lo lanza el dueño), AC1 (primer tag), AC13 (próxima subida
local), `actionlint`, y la plataforma que informa la Ruby de `setup-ruby` en `macos-26`.

### <YYYY-MM-DD>

<Lo escribe el paso `converge`: qué criterios se verificaron y contra qué ficheros, qué dijeron los
checks y qué huecos se añadieron a `tasks.md`.>

## Excepciones

### 2026-12-10 — AC2 no lo ejecuta el agente

El ensayo en CI con secretos reales no está aprobado para el agente este sprint. Lo lanza el dueño con los pasos de
la sección «Ensayo en CI (AC2)» de `plan.md`:

    gh workflow run deploy-android.yml --ref feature/66-workflows-publicacion -f tag=v4.2.0 -f dry_run=true
    gh workflow run deploy-ios.yml --ref feature/66-workflows-publicacion -f tag=v4.2.0 -f dry_run=true

Si GitHub rechaza el dispatch en la rama: merge y repetir con `--ref develop`. Nunca `--ref develop` antes del merge.
Tampoco se ejecutan builds de release locales ni subidas (checks caros de los Guardarraíles KMP).
