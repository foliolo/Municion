# Journal — Arranque sin saltos antes de conocer la sesión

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

Diseño aprobado por el usuario («Me parece buena propuesta. Impleméntala y corrige ambas plataformas»): API SplashScreen en Android, launch screen + pantalla de arranque idénticos en iOS, regla de primera pantalla sin rama por defecto. Spec, plan y tasks se escriben ya aprobados.

## Implementación — 2026-12-08

- T1 rojo: 6 tests de `StartDestinationTest` fallan con `NotImplementedError` (declaraciones vacías). T2 verde: 82/82.
- T3–T6 hechos; T7: ktlint, `testAndroidHostTest --rerun` (82), Android, iOS (`--rerun`), `assembleDebug` y build de simulador sin parámetros OK; la app iOS lleva `UILaunchScreen` con `LaunchBackground` y `LaunchLogo` en `Assets.car`.
