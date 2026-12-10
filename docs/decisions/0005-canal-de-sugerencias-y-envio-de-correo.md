# ADR-0005: Canal de sugerencias y envío de correo

- Estado: aceptada
- Fecha: 2026-12-10
- Decisores: propietario del proyecto (gates `define` y `tasks` de `specs/sugerencias-y-valoracion/`, 2026-12-10)

## Contexto

La app no tenía vía de contacto (#75): quien encontraba un error o tenía una idea no sabía dónde contarlo. El
repositorio es público, así que nada que lleve credenciales puede vivir en el cliente, y hasta ahora el proyecto no
tenía backend propio: solo Firebase (Auth, Realtime Database, Storage) con reglas.

En Realtime Database un permiso concedido en un nodo padre no lo revoca ningún hijo, y `.validate` no se evalúa en los
borrados. El `.write` que había en `users/$uid` dejaba al cliente editar o borrar cualquier cosa de su cuenta, así que no
se podía imponer «solo crear» ni un límite de envíos.

## Decisión

- Un mensaje se guarda en `users/{uid}/feedback/{id}` con una sola actualización multiruta que escribe también
  `users/{uid}/feedbackMeta/lastAt` (marca del servidor) y `feedbackMeta/lastId` (la clave del mensaje).
- Reglas por rama: el `.write` de `users/$uid` baja a `users/$uid/db`, donde escribe la sincronización, y a
  `settings/ads_removed`, que escriben las versiones 3.x. Las rutas de las versiones 1.x y 2.x fuera de `db/` dejan de
  aceptarse. `feedback/$id` solo admite crear, con tipos y longitudes validados, `createdAt` y `lastAt` iguales a `now`
  y `lastId === $id`. `lastAt` no se puede borrar y exige un minuto desde el anterior. Así queda un mensaje por
  escritura y por minuto.
- Una Cloud Function de 2.ª generación (`onValueCreated` en `us-central1`, la región de la instancia, Node 24, sin
  reintentos) manda cada mensaje por SMTP con la cuenta de Google Workspace (contraseña de aplicación en Secret
  Manager: `SMTP_USER`, `SMTP_PASSWORD`) a admin@apptolast.com, con `Reply-To` al correo de la cuenta de Firebase Auth
  si existe.
- Tope de correo: la función cuenta los mensajes del usuario con `createdAt` de las últimas 24 horas y solo envía si
  son 10 o menos; los demás quedan guardados sin correo. Es fiable porque el cliente no puede editar ni borrar mensajes
  y `createdAt` lo pone el servidor.
- Retención: los mensajes viven en la cuenta mientras exista y se borran con ella (extensión `delete-user-data` sobre
  `users/{UID}`); el buzón se purga a mano a los 24 meses.

## Consecuencias

### Positivas
- El usuario contacta sin salir de la app y recibe la respuesta por correo; el equipo tiene registro de cada mensaje.
- Las reglas expresan por rama qué escribe el cliente: un nodo nuevo bajo `users/$uid` necesita su regla explícita.
- La función está aislada y probada sin Firebase (dependencias inyectadas), y las reglas, en el emulador, en CI.

### Negativas
- Cambia el modelo de permisos bajo `users/$uid`: las versiones 1.x y 2.x ya no pueden escribir fuera de `db/`.
- Primer backend de servidor del proyecto: hay que desplegarlo, vigilar sus logs y mantener Node y dependencias.
- Pasos manuales del propietario: secretos, despliegue de reglas y función antes que la app, registro del dominio en
  el relay de correo de Apple y etiquetas de privacidad de las tiendas.
- Con App Check sin imponer, un script con un token válido puede escribir como el cliente; el límite por minuto, un
  mensaje por escritura y el tope de 24 horas lo acotan.

## Alternativas consideradas

- `mailto:` desde el cliente — depende de que haya una app de correo configurada y no deja registro.
- Un servicio de correo transaccional — otro encargado del tratamiento y otra cuenta que mantener.
- Firestore para los mensajes — un segundo producto de base de datos solo para esto.
- Un contador en `feedbackMeta` para el tope — estado duplicado que exige transacciones; contar por `createdAt` basta.
- Un nodo fuera de `users/{uid}` — sobreviviría al borrado de la cuenta.
- Dejar el `.write` en `users/$uid` y validar solo con `.validate` — permitía editar, borrar y saltarse el límite.
