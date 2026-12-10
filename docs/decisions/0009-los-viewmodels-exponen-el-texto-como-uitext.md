# ADR-0009: Los ViewModels exponen el texto como UiText

- Estado: aceptada
- Fecha: 2026-12-10
- Decisores: propietario del proyecto (gates `define` y `tasks` de `specs/textos-externalizados/`, 2026-12-10)

## Contexto

Unos 150 textos de la UI estaban escritos en español dentro del código común (#64): avisos, errores, etiquetas y
descripciones para lector de pantalla. Con el sistema en inglés la app mezclaba idiomas. Parte del texto lo construían
los ViewModels (`String` en `EntityUiState`, `FormUiState`, los errores de campo de los formularios, `LoginUiState`,
`SyncState.Error`), otra parte las entidades (`Licencia.estadoDescripcion`, `Tirada.formatPuntuacion`) y las
excepciones de dominio, cuyo `message` llegaba a la pantalla. El login además clasificaba los errores buscando nuestros
propios textos en español.

Un ViewModel no conoce el idioma del momento: si resuelve el texto con `getString`, el mensaje se queda en el idioma con
el que se creó aunque el sistema cambie, y los tests tienen que comparar cadenas traducidas. Tampoco había nada que
impidiera volver a escribir un texto a mano en la UI.

## Decisión

- Los ViewModels y los estados de UI exponen el texto como `UiText` (`ui/UiText.kt`): un `StringResource` y sus
  argumentos. Nunca un `String` visible. La pantalla lo resuelve: `resolve()` en composición y `load()` dentro del
  efecto que muestra el snackbar, justo antes de mostrarlo.
- Los plurales no viajan en `UiText`: los resuelve la pantalla con `pluralStringResource(res, n, n)`, que es quien
  tiene el número.
- El texto sale de datos y dominio: la entidad da el dato (días hasta caducar, modalidad) y la UI elige el recurso. Las
  excepciones llevan tipo y datos (`InsufficientQuotaException(requested, available)`, `GuiaNotFoundException`,
  `SocialAuthUnavailableException.reason`); su `message` es inglés y solo para Crashlytics. `saveErrorMessage` y
  `AuthError` traducen el tipo a un recurso, y lo desconocido a un mensaje genérico.
- Recursos en `composeResources/values/` (español, por defecto) y `values-en/` (inglés). Las marcas que no se traducen
  llevan `translatable="false"` y viven solo en `values/`.
- Dos pruebas de host en `androidHostTest`, que CI ya ejecuta, lo vigilan: `UiLiteralsTest` (ningún literal con aspecto
  de texto en `commonMain/**/ui/**` antes de la primera `@Preview`; excepción explícita con `// i18n-ignore: motivo`) y
  `StringsParityTest` (mismas claves, argumentos y formas `one`/`other` en los dos idiomas).

## Consecuencias

### Positivas
- La app sigue el idioma del sistema en cada pantalla, también con lector de pantalla.
- Los tests comparan recursos (`Resource.equals` compara el id), no cadenas: no dependen del idioma de la máquina.
- Un texto nuevo escrito a mano, o una clave sin traducir, rompe CI antes de llegar a la tienda.
- La validación de formularios y la clasificación de errores son funciones puras con test.

### Negativas
- Cada texto nuevo cuesta una clave en dos ficheros y un import del accesorio generado.
- `UiLiteralsTest` es una heurística: puede marcar de más (se resuelve con `// i18n-ignore`) o dejar pasar un texto en
  minúsculas y sin espacios. Solo mira `ui/`; el texto que se ve fuera de `ui/` lo revisa converge.
- Soporte ya no ve el texto interno de un error en pantalla; queda en Crashlytics, salvo en el login, que no lo registra
  (deuda en `specs/textos-externalizados/journal.md`).

## Alternativas consideradas

- `getString` dentro de los ViewModels — el texto queda congelado en el idioma de la creación y los VMs siguen
  exponiendo `String`.
- `StringResource` suelto en los estados — pierde los argumentos («Excede el cupo disponible (N)»).
- Una jerarquía de texto con plurales — los plurales necesitan el número, que ya tiene la pantalla.
- Un script en `build.yml` para los literales — un paso nuevo de CI que otra rama también editaba; la prueba de host ya
  corre en CI sin tocarlo.
