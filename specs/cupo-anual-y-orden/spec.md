# Spec — Cupo anual por año natural y orden por fecha

- Slug: `cupo-anual-y-orden`
- Estado: `implementado`
- Ticket: #60, #63
- Tipo: bug
- Plataformas: Android · iOS

Resumen: El gastado de las guías no se reinicia al cambiar de año y las listas se ordenan por el texto de la fecha.
Arreglado, el gastado suma las compras de tienda del año más un ajuste manual de ese año, y las listas siguen la fecha.

## Comportamiento actual

- CUANDO empieza un año nuevo ENTONCES el gastado de cada guía sigue sumando las compras de años anteriores.
- CUANDO dos dispositivos registran compras a la vez ENTONCES su gastado puede divergir.
- CUANDO se listan compras o licencias ENTONCES el orden sigue el texto `dd/MM/yyyy`: 20/11/2025 antes que 04/12/2025.

## Fuera de alcance

- Cambiar cupos por guía o por tipo de arma, y los cartuchos sin límite de escopeta (art. 136.4 RD 989/2015).
- Tareas programadas y avisos de fin de año.
- Ajustes de años anteriores, y los que hagan versiones antiguas de la app después de actualizar.

## Criterios de aceptación

### Esperado (el arreglo)

- [ ] AC1 CUANDO una guía tiene compras de tienda de años anteriores ENTONCES no cuentan en su gastado ni en su cupo.
- [ ] AC2 CUANDO se abre la app en un año nuevo, el día que sea ENTONCES el gastado ya cuenta solo ese año.
- [ ] AC3 CUANDO dos dispositivos han sincronizado las mismas guías y compras ENTONCES muestran el mismo gastado.
- [ ] AC4 CUANDO se actualiza la app con datos existentes ENTONCES no se pierde nada y en 2026 cada guía muestra su
  gastado de antes, o sus compras de tienda de 2026 si suman más.
- [ ] AC5 CUANDO el usuario fija la munición gastada de una guía ENTONCES se muestra ese valor este año; al siguiente
  solo cuentan las compras nuevas.
- [ ] AC6 CUANDO, tras fijarla, registra una compra de tienda de este año ENTONCES el gastado sube esas unidades.
- [ ] AC7 CUANDO fija un valor menor que sus compras de tienda de este año ENTONCES no se guarda y se avisa con esa suma.
- [ ] AC8 CUANDO se registra o edita una compra de tienda fechada en otro año ENTONCES no consume cupo de este año ni se
  rechaza por él.
- [ ] AC9 CUANDO una versión anterior de la app descarga una guía guardada por esta ENTONCES ve el gastado de este año.
- [ ] AC10 CUANDO se listan las compras ENTONCES van de la fecha más reciente a la más antigua.
- [ ] AC11 CUANDO se listan las licencias ENTONCES van de la caducidad más próxima a la más lejana; las que no caducan,
  detrás.
- [ ] AC12 CUANDO una compra o una licencia tiene una fecha inválida ENTONCES va al final de su lista.
- [ ] AC13 CUANDO dos compras o dos licencias tienen la misma fecha ENTONCES el orden es estable: en compras, primero la
  creada después; en licencias, la creada antes.

### Sin cambios (debe seguir funcionando)

- [ ] AC14 CUANDO una compra de tienda de este año excede el cupo disponible ENTONCES se rechaza al crearla o editarla.
- [ ] AC15 CUANDO se crea, edita o borra una compra de campo de tiro ENTONCES el gastado no cambia.
- [ ] AC16 CUANDO se borra una compra de tienda cuya guía no está en el dispositivo ENTONCES se borra con el aviso de hoy.
- [ ] AC17 CUANDO se listan las tiradas ENTONCES siguen el orden de hoy.

## Preguntas abiertas

- Q1 ¿Qué año es el del cupo? (la ley no lo define) — decidido: natural, 1 ene–31 dic, hora del dispositivo; a confirmar.
- Q2 ¿Se puede fijar un gastado menor que las compras del año? — decidido: no (AC7); se corrigen las compras.
- Q3 ¿De qué año es el gastado guardado por versiones ≤ 4.1? — decidido: de 2026, aunque se actualice en 2027.
