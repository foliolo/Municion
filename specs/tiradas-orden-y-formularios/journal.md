# Journal — Orden de tiradas, guardado de formularios y margen del FAB

Log de solo-añadir de esta feature. Nada aquí es normativo: lo son el spec, el plan y las tareas. Aquí
vive todo lo que si no los inflaría, para que sigan siendo baratos de releer. Los agentes lo leen por
secciones, nunca entero.

Añade las entradas al final de su sección. Nunca reescribas ni borres una anterior: táchala si resultó
ser incorrecta y di por qué.

## Descubrimiento

<Cómo es el código hoy: ficheros implicados, el camino de los datos, qué existe y se puede reutilizar
(incluidas recetas de kmp-recipes y observaciones de engram), qué falta, y las señales de diseño que
encontró `define`.>

## Hallazgos

### <YYYY-MM-DD> — <título corto>

<Una medición base, un comportamiento sorprendente, un sondeo de un endpoint, un enfoque descartado y
el motivo.>

## Deuda de diseño

### <YYYY-MM-DD> — <título corto>

<Un refactor aplazado a propósito (opción C), o un `shortcut:` que quedó en el código: qué y dónde, por
qué esperó, y el disparador para revisarlo.>

## Cambios tras la aprobación

### <YYYY-MM-DD> — <qué cambió>

<Lo escribe el paso `change`: qué se movió, por qué y qué documentos se actualizaron.>

## Hallazgos de converge

### <YYYY-MM-DD>

<Lo escribe el paso `converge`: qué criterios se verificaron y contra qué ficheros, qué dijeron los
checks y qué huecos se añadieron a `tasks.md`.>

## Excepciones

<Lo que se deja sin hacer a sabiendas, con el motivo y qué lo desbloquearía. Los problemas previos del
repositorio que bloquean un check van aquí, para no confundirlos con deuda de esta feature. También los
checks de dispositivo que el usuario no aprobó, con el comando exacto.>

## Gate — 2026-12-08

Petición directa del usuario (orden de tiradas a propuesta de un usuario de la app, navegación inmediata al guardar, último elemento por encima del FAB). Se escribe ya aprobado.

## Implementación — 2026-12-08

- T1 rojo: 4 tests de `TiradaOrderTest` fallan con `NotImplementedError`. T2 verde: `newestFirst()` ordena por
  `fechaDate()` descendente (sin fecha al final) y por `id` descendente; `TiradaRepository.tiradas` lo aplica.
- T3: los cuatro formularios reciben `onSaved(message)` en vez del `NavHostController`. `MainScreen` hace
  `popBackStack()` y muestra el snackbar en su `rememberCoroutineScope`. Antes, `showSnackbar` suspendía el
  `LaunchedEffect` del formulario hasta que el mensaje se cerraba y solo entonces se volvía a la lista.
- T4: `FabClearance` (88 dp) en `MunicionFAB.kt`; `bottom` del `contentPadding` de las cuatro listas y del
  `padding` de los cuatro formularios.
- T5: ktlint, `testAndroidHostTest --rerun` (98), Android, iOS (`--rerun`) y `assembleDebug` OK.

No comprobado: en dispositivo (lo prueba el usuario).

## Deuda vista (fuera de lo pedido)

- Compras (`ORDER BY fecha DESC`) y licencias (`ORDER BY fecha_caducidad ASC`) ordenan el mismo texto
  `dd/MM/yyyy`: las compras salen por día del mes, no por fecha. Arreglo: el mismo patrón que `newestFirst()`.
