# Plan — Orden de tiradas, guardado de formularios y margen del FAB

- Spec: `specs/tiradas-orden-y-formularios/spec.md`
- Estado: `implementado`

Resumen: orden por fecha real en el repositorio con una función pura testeable; el formulario avisa a
`MainScreen`, que navega y muestra el snackbar en su propio scope; un margen inferior común para el FAB.

## Enfoque

- `List<Tirada>.newestFirst()` (junto a la entidad): fecha parseada (`fechaDate()`) descendente, sin fecha al
  final, empate por `id` descendente. `TiradaRepository.tiradas` la aplica sobre el flujo de Room. Se ordena en
  Kotlin y no en SQL porque la fecha es texto y el parseo ya tolera los formatos antiguos.
- Formularios: el bloque `Saved` llama a `onSaved(message)` en vez de mostrar el snackbar y luego navegar.
  `MainScreen` hace `popBackStack()` y lanza el snackbar en su `rememberCoroutineScope`, que sobrevive al
  formulario (el `LaunchedEffect` del formulario se cancela al salir de la composición). Los formularios dejan de
  recibir `NavHostController` (solo lo usaban para volver).
- `FabClearance` (88 dp = FAB 56 dp + 16 dp de margen del Scaffold + 16 dp de aire) como `bottom` del
  `contentPadding` de las cuatro listas y del `padding` de los cuatro formularios.

## Evaluación de diseño

- Causa raíz: `TiradaDao` ordena texto `dd/MM/yyyy`; `*FormScreen` encadena snackbar (suspende) y navegación.
- Opciones: A — `substr` en la consulta SQL · no testeable en commonTest y frágil con fechas sin cero inicial.
  B — orden en el repositorio · testeable.
- Recomendación: B. Refactors aprobados: ninguno.

## Estrategia de test

- `commonTest`: `TiradaOrderTest` (AC1–AC3).
- AC4–AC6: compilación y revisión del código; prueba visual del usuario en dispositivo.
