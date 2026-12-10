# Spec — iOS guarda deleted como booleano

- Slug: `deleted-booleano`
- Estado: `implementado`
- Ticket: GitHub #76
- Tipo: bug
- Plataformas: iOS (escritura) · Android (lectura)

Resumen: iOS guarda la marca de borrado de licencias, guías, compras y tiradas como 0/1 en vez de true/false;
arreglado, iOS envía true/false, ambas plataformas leen los dos formatos y cada iPhone corrige una vez sus registros.

## Comportamiento actual

- CUANDO iOS guarda, edita o borra una licencia, guía, compra o tirada ENTONCES la base remota guarda la marca de
  borrado como 0 o 1.
- CUANDO Android guarda el mismo tipo de registro ENTONCES la guarda como true o false: conviven dos formatos.
- CUANDO un iPhone tiene más de 50 cambios pendientes de subir ENTONCES sube 50 y deja el resto para otra apertura.

## Fuera de alcance

- Exigir true/false en las reglas remotas (criterio 5 del ticket): rechazaría a los iPhones con 4.1.0; va a un issue.
- Comprobar en el simulador de iOS que la base remota guarda true/false: no aprobado este sprint.
- Resubir desde Android, o corregir los datos con scripts contra producción.
- Registros incompletos, dañados o heredados sin fecha de modificación: conservan su formato actual.
- Separar el formato local de los registros de su formato remoto.

## Criterios de aceptación

### Esperado (el arreglo)

- [ ] AC1 CUANDO un dispositivo descarga un registro con la marca de borrado 0 o 1 ENTONCES el registro no se pierde
  ni cuenta como ilegible: 1 es borrado y 0 es activo.
- [ ] AC2 CUANDO iOS guarda, edita o borra una licencia, guía, compra o tirada ENTONCES envía la marca de borrado
  como true o false, igual que Android.
- [ ] AC3 CUANDO Android o iOS leen la marca de borrado como true/false, 1/0 o ausente ENTONCES la interpretan igual:
  true y 1 es borrado; false, 0 y ausente es activo.
- [ ] AC4 CUANDO un iPhone con la versión corregida completa su primera sincronización ENTONCES vuelve a subir una vez
  cada registro completo con fecha de modificación, borrados incluidos.
- [ ] AC5 CUANDO un registro está incompleto, dañado o sin fecha de modificación ENTONCES la resubida no lo sube.
- [ ] AC6 CUANDO la resubida ya se hizo para ese usuario en ese iPhone ENTONCES las sincronizaciones siguientes no la
  repiten; otro usuario en el mismo iPhone hace la suya.
- [ ] AC7 CUANDO falla la descarga de alguna de las cuatro colecciones ENTONCES no se resube nada y se reintenta en la
  siguiente sincronización.
- [ ] AC8 CUANDO un iPhone tiene más de 50 cambios pendientes ENTONCES los sube todos en la misma sincronización,
  salvo que falle la red.

### Sin cambios (debe seguir funcionando)

- [ ] AC9 CUANDO Android guarda, edita o borra un registro ENTONCES envía true o false como hoy y nunca resube.
- [ ] AC10 CUANDO quedan cambios pendientes guardados por la versión 4.1.0 ENTONCES se suben tras actualizar, sin
  perderse.
- [ ] AC11 CUANDO un registro se resube ENTONCES no cambia en el dispositivo ni cambia su fecha de modificación, y los
  demás dispositivos no lo descargan como un cambio nuevo.

## Preguntas abiertas

- Q1 ¿Resubir también desde Android? — decidido: no; los usuarios solo de Android nunca tuvieron 0/1.
- Q2 ¿Marca de «resubida hecha» local o compartida en la base remota? — decidido: local, por usuario.
- Q3 ¿Hace falta una lectura tolerante nueva? — decidido: no, si AC1 confirma que hoy no se pierde nada; si falla, `change`.
