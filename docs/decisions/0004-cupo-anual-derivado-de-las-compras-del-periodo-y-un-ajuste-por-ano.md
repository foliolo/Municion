# ADR-0004: Cupo anual derivado de las compras del periodo y un ajuste por año

- Estado: aceptada
- Fecha: 2026-12-10
- Decisores: propietario del proyecto (gates `define` y `tasks` de `specs/cupo-anual-y-orden/`, 2026-12-10)

## Contexto

`Guia.gastado` era un contador sin año: cada caso de uso de compra le sumaba o restaba unidades
(`adjustGastado(delta)`). Nunca se reiniciaba al cambiar de año (#60), dos dispositivos que registraban
compras a la vez podían dejar cifras distintas (gana la última escritura de la guía) y el usuario podía
fijarlo a mano desde el formulario de la guía. Las versiones 3.x y 4.1.0 leen y escriben esa columna, y
siguen instaladas. La ley (RD 989/2015, art. 136) fija cartuchos «anuales» por arma sin definir el año.

## Decisión

- El gastado de una guía se deriva al leer: las unidades de sus compras de tienda (no de campo de tiro,
  no borradas, con fecha válida) fechadas en el periodo del cupo, más un ajuste manual de ese periodo. Lo
  calculan funciones puras que reciben `today` (`domain/usecase/AnnualQuota.kt`); el repositorio de guías
  resuelve toda lectura con ellas.
- El periodo es el año natural del dispositivo (`quotaPeriodOf`, único sitio que lo define).
- `Guia` gana `ajusteGastado` y `ajusteAnio` (Room 33→34, solo `ALTER TABLE`). El formulario de la guía
  muestra el gastado del año y guarda la diferencia sobre las compras del año como ajuste de ese año;
  no admite un gastado menor que esas compras (se corrigen las compras).
- La columna `gastado` se mantiene como espejo del efectivo y se escribe en toda escritura de la guía,
  para los clientes ≤ 4.1. Solo se lee como fuente en una guía heredada (`ajusteAnio` nulo): su contador
  cuenta como ajuste del periodo de 2026 (`LEGACY_GASTADO_DATE`), descontadas sus compras de 2026.
- Tras crear, editar o borrar una compra, los casos de uso escriben primero la compra y después la fila
  de la guía recalculada con el ajuste de la guía resuelta antes del cambio (`GuiaQuota.refreshGastado`).
  La comprobación del cupo es una sola: las unidades extra que la compra toma de este año.

## Consecuencias

### Positivas
- El año nuevo empieza solo, sin tareas programadas ni escrituras, el día que se abra la app.
- Dos dispositivos con las mismas guías y compras muestran lo mismo: el espejo no interviene.
- Una compra fechada en otro año no consume ni libera el cupo de este.
- Las versiones antiguas siguen viendo el gastado del año en `gastado`, y 4.1.0 decodifica las guías
  nuevas (GitLive ignora las claves que no conoce; lo fija `GuiaDtoCompatTest`).

### Negativas
- Toda lectura de guía combina con las compras (volumen pequeño, sin índice nuevo).
- En 2026 una guía heredada muestra su contador de hoy aunque incluya compras de años anteriores; se
  corrige en el formulario. Desde el 1/1/2027 solo cuentan compras y ajustes de 2027.
- Si una versión ≤ 4.1 vuelve a escribir la guía, borra los campos de ajuste y la guía vuelve a heredada.
- Cambiar a un periodo por guía o por licencia obliga a cambiar la firma de `quotaPeriodOf` y el
  significado de `ajusteAnio`.

## Alternativas consideradas

- Reiniciar el contador (`resetAllGastado`) al detectar año nuevo: depende de abrir la app, dos
  dispositivos reinician y suben a la vez, y borra los ajustes del usuario.
- Calcular el ajuste heredado dentro de la migración: no cubre guías heredadas que llegan por sync a una
  instalación nueva, y obliga a repetir en SQL la fecha, el enlace compra-guía y el filtro de campo de tiro.
- Normalizar la guía heredada con el periodo de `today`: si la versión se instala en 2027, todo el contador
  viejo se atribuiría a 2027.
- Permitir un ajuste negativo: dejaría sacar compras reales del cupo legal.
