# Spec — Corrección de defectos para el reenvío a App Store

- Slug: `appstore-resubmission`
- Estado: `implementado`
- Ticket: `n/a`
- Tipo: bug
- Plataformas: iOS, que es lo que ve el revisor; Android comparte todo salvo AC1, AC3 y AC6

Resumen: seis defectos que un revisor alcanza en 4.0.1 (calendario, compra, tutorial, privacidad, notificaciones y borrado de cuenta) quedan corregidos sin código oculto ni ramas por entorno.

## Comportamiento actual

- CUANDO un usuario de iOS guarda una licencia ENTONCES no se pide acceso al calendario, no se crea ningún evento y la tarjeta de permiso no aparece.
- CUANDO se crean eventos de caducidad ENTONCES no llevan alarma, se duplican al editar y, en licencias tipo A, caen en el año 3000.
- CUANDO se guarda una compra sin tocar «Lugar de compra», que muestra «Tienda», ENTONCES falla con «Selecciona el lugar de compra».
- CUANDO se abre Ajustes → Ayuda → Tutorial ENTONCES se ven 8 capturas antiguas de Android.
- CUANDO se busca la política de privacidad dentro de la app ENTONCES no hay enlace.
- CUANDO el usuario inicia sesión ENTONCES se pide permiso de notificaciones sin ninguna función visible que lo use.
- CUANDO un usuario de email o Google sin login reciente borra su cuenta ENTONCES el borrado falla.

## Fuera de alcance

- Reinicio anual del cupo, icono de sync que desaparece y etiquetas con idiomas mezclados: otro spec.
- Metadatos, capturas, notas de revisión y texto de la política de privacidad: se corrigen fuera del código.
- Alarma en los eventos de Android.
- La infraestructura de notificaciones push se queda; solo se quita la petición automática.

## Criterios de aceptación

### Esperado (el arreglo)

- [ ] AC1 CUANDO un usuario de iOS sin decidir guarda una licencia o pulsa «Permitir» ENTONCES iOS pide acceso completo al calendario.
- [ ] AC2 CUANDO hay acceso y se guarda una licencia ENTONCES existen dos eventos a las 09:00: el día de caducidad y 30 días antes.
- [ ] AC3 CUANDO se crea un evento de caducidad en iOS ENTONCES lleva una alarma a la hora del evento.
- [ ] AC4 CUANDO se edita una licencia ENTONCES quedan solo los eventos de la caducidad nueva.
- [ ] AC5 CUANDO la licencia no caduca (tipo A o sin fecha) ENTONCES no se crea ningún evento.
- [ ] AC6 CUANDO en iOS falta el acceso completo ENTONCES el formulario muestra la tarjeta; «Permitir» pide acceso o, si se denegó, abre Ajustes.
- [ ] AC7 CUANDO se borra una licencia ENTONCES se borran sus eventos y no los de otra licencia con la misma fecha.
- [ ] AC8 CUANDO se guarda una compra nueva sin tocar «Lugar de compra» ENTONCES se guarda con lugar «Tienda».
- [ ] AC9 CUANDO se edita una compra antigua sin lugar ENTONCES el formulario muestra «Tienda» y guarda sin error.
- [ ] AC10 CUANDO se abre Ajustes ENTONCES no hay entrada Tutorial ni sección Ayuda.
- [ ] AC11 CUANDO se abre Ajustes ENTONCES «Política de privacidad» siempre está visible y abre https://albertohidalgo.apptolast.com/es/privacy/tu-armeria.
- [ ] AC12 CUANDO el usuario inicia sesión o abre la app ENTONCES no se pide permiso de notificaciones.
- [ ] AC13 CUANDO un usuario de email confirma el borrado ENTONCES se le pide la contraseña antes de borrar.
- [ ] AC14 CUANDO un usuario de Google confirma el borrado ENTONCES vuelve a iniciar sesión con Google antes de borrar.
- [ ] AC15 CUANDO la reautenticación falla o se cancela ENTONCES la cuenta sigue intacta y se muestra un mensaje.

### Sin cambios (debe seguir funcionando)

- [ ] AC16 CUANDO un usuario de Apple borra su cuenta ENTONCES se reautentica con Apple y se revoca su token.
- [ ] AC17 CUANDO se elige «Campo de tiro» ENTONCES la compra no descuenta cupo.
- [ ] AC18 CUANDO hay formulario de consentimiento ENTONCES «Opciones de privacidad» sigue en Ajustes.
- [ ] AC19 CUANDO el calendario falla o no hay permiso ENTONCES la licencia se guarda o se borra igual.
- [ ] AC20 CUANDO en Android falta el permiso de calendario ENTONCES la tarjeta de permiso funciona como hoy.

## Preguntas abiertas

- Q1 ¿Se quita también en Android la petición automática de notificaciones (AC12)? — **resuelto: sí**.
- Q2 Si el acceso al calendario ya se denegó en iOS, ¿«Permitir» abre Ajustes (AC6)? — **resuelto: sí**.
- Q3 ¿Reautenticar siempre antes de borrar (AC13, AC14) o solo cuando el servidor lo exige? — **resuelto: siempre**.
