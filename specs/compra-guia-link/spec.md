# Spec — Enlace compra–guía estable entre dispositivos

- Slug: `compra-guia-link`
- Estado: `implementado`
- Ticket: `n/a`
- Tipo: bug
- Plataformas: Android · iOS (reproducido en el simulador de iOS el 2026-12-07)

Resumen: Tras reinstalar, cambiar de dispositivo o cerrar y abrir sesión, las compras pierden su guía y no se pueden
borrar ni editar; arreglado, cada compra encuentra siempre su guía, y una compra sin guía se borra con un aviso.

## Comportamiento actual

- CUANDO el usuario entra en una instalación limpia, o tras cerrar sesión, ENTONCES sus compras no encuentran su guía.
- CUANDO borra una de esas compras ENTONCES la compra sigue en la lista y no aparece ningún mensaje.
- CUANDO abre una de esas compras ENTONCES ve «Cupo disponible 0 / 0», campos vacíos, y no puede guardar.
- CUANDO otra guía coincide por casualidad con la referencia de la compra ENTONCES el cupo cambia en esa otra guía.

## Fuera de alcance

- Reasignar a mano una compra a otra guía.
- Marcar en la lista las compras sin guía.
- Reinicio anual del cupo (hoy no se aplica nunca).
- Recalcular el gastado de una guía a partir de sus compras.
- Corregir compras que una edición anterior ya enlazó a una guía equivocada.

## Criterios de aceptación

### Esperado (el arreglo)

- [ ] AC1 CUANDO las guías se descargan de nuevo (instalación limpia, otro dispositivo o nueva sesión) ENTONCES cada
  compra con enlace estable encuentra su guía, y se muestra completa, se edita y se borra.
- [ ] AC2 CUANDO se descarga una compra de una versión antigua sin enlace estable ENTONCES encuentra la guía antigua a
  la que apuntaba.
- [ ] AC3 CUANDO una compra reciente llega sin enlace estable ENTONCES se trata como compra sin guía; nunca se adivina.
- [ ] AC4 CUANDO otra guía tiene la misma referencia local que la guía de la compra ENTONCES el cupo solo cambia en la
  guía enlazada.
- [ ] AC5 CUANDO se borra una compra cuya guía no existe en el dispositivo ENTONCES la compra se borra, ningún cupo
  cambia y se avisa de que el cupo no se ha ajustado.
- [ ] AC6 CUANDO se abre una compra cuya guía no existe ENTONCES el formulario muestra sus datos y avisa de que su guía
  no está disponible.
- [ ] AC7 CUANDO se intenta guardar una compra cuya guía no existe ENTONCES no se guarda y se muestra el mismo aviso.
- [ ] AC8 CUANDO se guarda una compra antigua editada ENTONCES queda con enlace estable a su guía.

### Sin cambios (debe seguir funcionando)

- [ ] AC9 CUANDO se crea una compra de tienda ENTONCES sus unidades se descuentan del cupo de la guía elegida, y se
  rechaza si exceden el disponible.
- [ ] AC10 CUANDO se crea, edita o borra una compra de campo de tiro ENTONCES el cupo no cambia.
- [ ] AC11 CUANDO se edita una compra cambiando unidades o lugar ENTONCES el cupo se ajusta como hoy en las cuatro
  transiciones tienda/campo de tiro.
- [ ] AC12 CUANDO se borra una compra de tienda con guía ENTONCES se borra y su guía recupera esas unidades.
- [ ] AC13 CUANDO la guía de una compra está borrada ENTONCES la compra se edita y se borra como hoy.

## Preguntas abiertas

- Q1 ¿Se puede guardar una compra cuya guía no existe? — recomendado: no; se bloquea con aviso (AC7) y se puede borrar.
