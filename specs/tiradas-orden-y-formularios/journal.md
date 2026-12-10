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

### 2026-12-10

Primer converge de este spec (issue #65). Revisado sobre `develop` = 4.1.0 (`42076b0`) leyendo el código
actual; el cambio es `cc372de`, ya publicado.

- Checks: los mismos que en `arranque-sin-sesion` ese día, todos en verde (98 tests y 0 fallos, iOS sin avisos
  nuevos). Este spec aporta `TiradaOrderTest` 4/4.
- Trazabilidad por criterio:
  - AC1 → `newestFirst` (`Tirada.kt:119-124`) aplicado en `TiradaRepository.kt:27`, la única fuente de
    `TiradaViewModel.tiradas` (`TiradaOrderTest` AC1 ×2).
  - AC2 → `compareByDescending(nullsFirst())`, que deja al final las tiradas sin fecha (AC2). AC3 →
    `thenByDescending { it.id }` (AC3).
  - AC4 → `onSaved` en los cuatro formularios (`TiradaFormScreen.kt:51-55` y sus equivalentes), cableado en
    `MunicionNavHost.kt:68-96`. `MainScreen.kt:206-210` hace `popBackStack()` y muestra el snackbar en su
    `rememberCoroutineScope`, que sobrevive al formulario. Sin test de host (es composición): revisado en el
    código, falta el dispositivo.
  - AC5 → la rama `FormUiState.Error` de cada formulario sigue mostrando el snackbar sin navegar
    (`TiradaFormScreen.kt:56-59`).
  - AC6 → `FabClearance` = 88 dp (`MunicionFAB.kt:23`) va en el `contentPadding` de las cuatro listas y en el
    `padding` de los cuatro formularios:
    - Listas: `TiradasScreen.kt:100`, `LicenciasScreen.kt:100`, `GuiasScreen.kt:101` y `ComprasScreen.kt:110`.
    - Formularios: `TiradaFormScreen.kt:72`, `LicenciaFormScreen.kt:96`, `GuiaFormScreen.kt:77` y
      `CompraFormScreen.kt:82`.
    - Sin test de host: falta el dispositivo.
- Diseño:
  - Los formularios ya no reciben `NavHostController`.
  - Sin `shortcut:`, `runBlocking`/`GlobalScope`, colores fijos ni tests borrados o debilitados.
  - Sin strings nuevas: los mensajes de guardado ya existían.
- Observaciones, no bloqueantes (no se añaden tareas):
  - `TiradaDao.kt:16` conserva `ORDER BY fecha DESC`. Ya no decide nada (el orden lo pone `newestFirst`) y hace
    pensar que sí. Arreglo: quitarlo al resolver #63.
  - Las cuatro `*ListContent` que recibieron `FabClearance` no tienen `@Preview` (igual que en
    `arranque-sin-sesion`).
- Deuda ya registrada como issue: #63 (orden de compras y licencias, la «Deuda vista» de este journal) y #64 (los
  textos de los formularios están escritos en el código, p. ej. `TiradaFormScreen.kt:78`).
- No comprobado: AC1–AC6 en teléfono y tableta, Android e iOS. Necesita dispositivo, sin aprobación en este
  converge. Los pasos están en `specs/verificacion-4.1.0.md`.
- Veredicto: convergido. `spec.md`, `plan.md` y `tasks.md` pasan a `implementado`.

## Excepciones

<Lo que se deja sin hacer a sabiendas, con el motivo y qué lo desbloquearía. Los problemas previos del
repositorio que bloquean un check van aquí, para no confundirlos con deuda de esta feature. También los
checks de dispositivo que el usuario no aprobó, con el comando exacto.>

### 2026-12-10 — prueba en dispositivo sin hacer

La estrategia de test deja AC4–AC6 a una prueba visual del propietario en teléfono y tableta, que no tiene comando.
El converge del 2026-12-10 no tenía aprobación para usar dispositivos. Se desbloquea con la verificación del
propietario siguiendo `specs/verificacion-4.1.0.md`.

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
