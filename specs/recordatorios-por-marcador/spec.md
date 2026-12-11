# Spec — Recordatorios identificados por un marcador estable

- Slug: `recordatorios-por-marcador`
- Estado: `implementado`
- Ticket: GitHub #89
- Tipo: bug
- Plataformas: Android · iOS (desde 4.1.0; visto al definir #64)

Resumen: Si cambia el idioma del dispositivo, editar o borrar una licencia deja sus avisos de caducidad huérfanos o
duplicados en el calendario. Arreglado, cada aviso lleva una referencia fija a su licencia y se borra en cualquier idioma.

## Comportamiento actual

- CUANDO el usuario cambia el idioma del dispositivo y edita la caducidad de una licencia ENTONCES los avisos antiguos
  siguen en el calendario junto a los nuevos.
- CUANDO el usuario cambia el idioma del dispositivo y borra una licencia ENTONCES sus avisos siguen en el calendario.

## Fuera de alcance

- Avisos de una licencia editada o borrada en otro dispositivo: siguen como hoy.
- Avisos que el usuario movió a otro día o creados en otra zona horaria: siguen como hoy.
- Añadir la referencia a los avisos ya creados sin que se edite su licencia.
- Traducir las notas del aviso: siguen sin depender del idioma.

## Criterios de aceptación

AC1–AC4 son los del ticket #89, con su numeración.

### Esperado (el arreglo)

- [ ] AC1 CUANDO se edita o se borra una licencia, también una recién creada, después de cambiar el idioma ENTONCES sus
  avisos anteriores desaparecen del calendario.
- [ ] AC2 CUANDO se edita o se borra una licencia con avisos creados por una versión anterior ENTONCES esos avisos
  desaparecen, también si el idioma cambió desde entonces.
- [ ] AC4 CUANDO un evento de ese día lleva la referencia de la licencia, o exactamente sus notas antiguas, ENTONCES se
  identifica como aviso de esa licencia; cualquier otro evento, no.
- [ ] AC5 CUANDO se crea un aviso ENTONCES sus notas muestran la licencia como hoy y, en una línea aparte, una
  referencia opaca de la app, igual en cualquier idioma.

### Sin cambios (debe seguir funcionando)

- [ ] AC3 CUANDO el acceso al calendario está denegado ENTONCES guardar, editar o borrar una licencia no cambia ningún
  evento del calendario.
- [ ] AC6 CUANDO se edita o se borra una licencia ENTONCES los eventos del usuario y los avisos de otras licencias
  siguen en el calendario.
- [ ] AC7 CUANDO se guarda una licencia con caducidad ENTONCES hay dos avisos a las 9:00, el día de caducidad y 30 días
  antes, con el título en el idioma del dispositivo.

## Preguntas abiertas

- Q1 ¿La referencia se ve en las notas? — decidido: sí, una línea corta y neutra; Android e iOS no comparten un campo
  oculto.
- Q2 ¿Se borran los avisos antiguos creados en otro idioma? — decidido: sí, por sus notas exactas, sin mirar el título.
- Q3 ¿Se buscan los avisos de una licencia en cualquier fecha? — decidido: no; solo en los días de sus fechas conocidas,
  como hoy.
- Q4 ¿Se reescriben los avisos ya creados? — decidido: no; se sustituyen la próxima vez que se edita la licencia.
