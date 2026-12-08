# ADR-0003: Reautenticar siempre antes de borrar la cuenta

- Estado: aceptada
- Fecha: 2026-12-08
- Decisores: propietario del proyecto (gate `define` de `specs/appstore-resubmission/`, Q3 y D2, 2026-12-07)

## Contexto

Firebase rechaza borrar una cuenta (`requires-recent-login`) si el último inicio de sesión no es
reciente. Solo los usuarios de Apple se reautenticaban (además hay que revocar su token). Los de correo y
Google podían fallar al borrar, y App Review comprueba el borrado de cuenta (guía 5.1.1(v)). En iOS,
GitLive devuelve esos errores como códigos numéricos, poco fiables para decidir cuándo reintentar.

## Decisión

- Antes de borrar, la app reautentica siempre a cualquier usuario con sesión: correo y contraseña con un
  diálogo de contraseña, Google con un nuevo inicio de sesión de Google y Apple con Sign in with Apple
  (más la revocación de su token). Un solo camino, sin depender del código de error del servidor.
- Si la reautenticación falla o se cancela, la cuenta queda intacta y se muestra un mensaje.
- El borrado de los datos en la nube lo hace la extensión `firebase/delete-user-data` al borrarse el
  usuario de Auth.

## Consecuencias

### Positivas
- El borrado de cuenta funciona siempre, en las dos plataformas, sin esperar un error del servidor.
- La lógica vive en `DeleteAccountUseCase` (commonMain) con tests en `commonTest`.

### Negativas
- Un paso más para el usuario incluso cuando la sesión es reciente.
- Una cuenta con Apple y Google vinculados se reautentica con Apple primero. En Android no hay Sign in
  with Apple, así que esa cuenta no puede borrarse desde Android (ya pasaba antes).

## Alternativas consideradas

- Reautenticar solo tras `requires-recent-login` — depende de códigos de error que en iOS llegan como
  números y obliga a dos caminos (intento y reintento).
