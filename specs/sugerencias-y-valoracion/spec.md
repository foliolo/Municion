# Spec — Sugerencias desde la app y valorar la app

- Slug: `sugerencias-y-valoracion`
- Estado: `implementado`
- Ticket: #75
- Plataformas: Android · iOS · backend (reglas de Realtime Database y Cloud Function)

Resumen: Desde Ajustes se envía una sugerencia, un error o un comentario que se guarda en la cuenta y llega por correo a
admin@apptolast.com, listo para responder; «Valorar la app» abre la ficha de reseñas de la tienda.

## Problema

La app no tiene vía de contacto ni acceso para valorarla: quien encuentra un error o tiene una idea no sabe dónde contarlo.

## Objetivos

- Contactar con el equipo sin salir de la app, recibir la respuesta por correo y valorar la app en un toque.

## Fuera de alcance

- Pedir la reseña dentro de la app en un momento natural (Play In-App Review, `SKStoreReviewController`): otro issue.
- Guardar mensajes en cola sin conexión, adjuntar capturas, ver los mensajes enviados o responder desde la app.
- Desplegar, crear secretos, registrar el dominio en Apple y rellenar las etiquetas de las tiendas: pasos del propietario (PR).

## Criterios de aceptación

- [ ] AC1 CUANDO se abre Ajustes ENTONCES hay una sección «Ayuda y comentarios» con «Enviar sugerencias o comentarios» y
  «Valorar la app».
- [ ] AC2 CUANDO falta el tipo o el mensaje no tiene de 10 a 2000 caracteres ENTONCES no se envía y el campo muestra su
  error traducido; un contador muestra los caracteres escritos.
- [ ] AC3 CUANDO se envía con «Incluir datos técnicos» marcada (por defecto) ENTONCES van versión y build de la app,
  plataforma, versión del sistema y modelo, que la casilla enseña; desmarcada, ninguno de los cinco.
- [ ] AC4 CUANDO el envío termina bien ENTONCES el mensaje queda guardado en la cuenta y se vuelve a Ajustes al momento con
  un agradecimiento.
- [ ] AC5 CUANDO no hay conexión o el envío falla ENTONCES el formulario sigue abierto, conserva el texto y muestra un error
  claro; reintentar no duplica el mensaje.
- [ ] AC6 CUANDO se guarda un mensaje ENTONCES en menos de un minuto llega a admin@apptolast.com un correo con tipo,
  mensaje, datos técnicos, identificador del usuario y fecha, cuya respuesta va al correo de la cuenta.
- [ ] AC7 CUANDO se intenta escribir en la cuenta de otro, leer mensajes ajenos, enviar campos no válidos, editar o borrar
  un mensaje, o enviar dos en menos de un minuto ENTONCES el servidor lo rechaza; pasados 10 mensajes en 24 horas, los
  siguientes se guardan sin generar correo.
- [ ] AC8 CUANDO se borra la cuenta ENTONCES se borran sus mensajes guardados en Firebase.
- [ ] AC9 CUANDO se pulsa «Valorar la app» ENTONCES se abre la ficha de reseñas de la tienda de esa plataforma; sin la app
  de la tienda, su web.
- [ ] AC10 CUANDO la app está en español o en inglés ENTONCES sección y formulario salen en ese idioma, cada control tiene
  etiqueta de accesibilidad y hay vistas previas de cada estado.
- [ ] AC11 CUANDO se lee la política de privacidad (es/en) ENTONCES explica los mensajes, su conservación y el proveedor de
  correo; el PR lista las etiquetas de App Store y Play que actualiza el propietario.
- [ ] AC12 CUANDO la app sincroniza licencias, guías, compras y tiradas con las reglas nuevas ENTONCES funciona como hoy.
- [ ] AC13 CUANDO la cuenta es anónima (sin correo) ENTONCES el mensaje se guarda y el correo llega sin dirección de
  respuesta, indicándolo.

## Preguntas abiertas

- Q1 ¿Proveedor de correo? — decidido: la cuenta de Google Workspace de apptolast.com por SMTP (plan D1).
- Q2 ¿Respuestas a «Ocultar mi correo» de Apple? — decidido: el propietario registra el dominio en Apple Developer.
- Q3 ¿Retención? — decidido: en Firebase mientras exista la cuenta; el buzón se purga a mano a los 24 meses.
- Q4 ¿Tope por día natural o por 24 horas? — decidido: últimas 24 horas, 10 correos por usuario.
- Q5 ¿Tipo marcado por defecto? — decidido: ninguno; hay que elegirlo (AC2). La sección va entre Privacidad y Cuenta.
- Q6 Un envío fallido sin conexión puede llegar al volver la red — decidido: se acepta; la clave estable evita duplicados.
