# Spec — Orden de tiradas, guardado de formularios y margen del FAB

- Slug: `tiradas-orden-y-formularios`
- Estado: `implementado`
- Ticket: `n/a`
- Plataformas: Android · iOS

Resumen: petición de un usuario de la app (tiradas en orden cronológico) y dos ajustes del propietario: volver a
la lista al guardar sin esperar al snackbar, y que el FAB no tape el último elemento de listas y formularios.

## Contexto

- Las tiradas se ordenaban con `ORDER BY fecha DESC`, pero `fecha` es texto `dd/MM/yyyy`: se ordenaba por el día
  (20 nov, 04 dic, 03 nov).
- Al guardar un formulario se esperaba a que el snackbar se cerrara (~4 s) para volver a la lista.
- Ni las listas ni los formularios reservaban espacio bajo el FAB.

## Criterios de aceptación

- [x] AC1 CUANDO se abre la lista de tiradas ENTONCES aparecen de la más reciente a la más antigua por su fecha.
- [x] AC2 CUANDO una tirada no tiene fecha válida ENTONCES aparece al final.
- [x] AC3 CUANDO dos tiradas tienen la misma fecha ENTONCES aparece primero la creada después.
- [x] AC4 CUANDO se guarda un formulario (licencia, guía, compra o tirada) ENTONCES se vuelve a la lista en el
  acto y el mensaje de guardado se muestra sobre la lista.
- [x] AC5 CUANDO un formulario no se puede guardar ENTONCES se queda abierto y muestra el error, como hoy.
- [x] AC6 CUANDO se hace scroll hasta el final de una lista o de un formulario ENTONCES el último elemento queda
  por encima del FAB.

## Fuera de alcance

- El orden de compras y licencias (mismo defecto de texto en `ORDER BY`): se anota en el journal.

## Preguntas abiertas

- Ninguna. Orden elegido: la más reciente primero, como ya pretendía la consulta y como las compras.
