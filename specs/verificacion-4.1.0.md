# Verificación en dispositivo — 4.1.0

- Issue: #65. Specs: `appstore-resubmission`, `compra-guia-link`, `arranque-sin-sesion` y `tiradas-orden-y-formularios`.
- Estado: pendiente del propietario. Con todo marcado, las cuatro specs pasan a `Estado: hecho` y se cierra #65.
- Cuenta: una de prueba tuya, nunca la demo de App Review. Build de 4.1.0 (TestFlight o pista interna) o Debug.

## 1. Borrado de cuenta — `appstore-resubmission` T39, ADR 0003

Ajustes → Eliminar cuenta. Siempre pide reautenticar. Al cancelar o fallar, la cuenta sigue y sale un mensaje. Al
completar, vuelve al login y en la consola de Firebase desaparecen el usuario de Auth, `users/<uid>` (Realtime
Database) y `v3_userdata/<uid>/` (Storage). La extensión `delete-user-data` tarda unos segundos.

- [ ] iOS, email y contraseña: pide la contraseña y una errónea no borra.
- [ ] iOS, Google: vuelve a pedir Google y cancelar no borra. Usa un iPhone físico: el simulador no tiene cuentas.
- [ ] iOS, Apple: vuelve a pedir Apple y la app sale de Ajustes → Apple ID → Iniciar sesión con Apple.
- [ ] Android, email y contraseña.
- [ ] Android, Google.
- Android no tiene Apple. Por eso una cuenta con Apple y Google no puede borrarse desde Android: ya se sabe (ADR 0003).

## 2. Resto de `appstore-resubmission` T39 (iOS)

- [ ] AC6: con el acceso al calendario denegado, «Permitir» en el formulario de licencia abre los Ajustes de iOS.
- [ ] AC18: en España, con el formulario de consentimiento, Ajustes muestra «Opciones de privacidad» y lo abre.
- [ ] AC9 (solo si tienes una compra de 3.x sin lugar): se abre con «Tienda» y se guarda sin error.

## 3. Arranque sin sesión — `arranque-sin-sesion` T9 (Android físico)

En un Android 12 o posterior y en uno con API 26–30 (ruta de compatibilidad del splash; vale un emulador).

- [ ] Sin sesión (instalación limpia, o cerrar sesión y forzar el cierre): el splash muestra fondo crema y el logo
  nítido de 96 dp hasta el login. Nunca asoman Licencias, las barras, el FAB ni el banner. Si sale el
  consentimiento, al contestarlo llega el login.
- [ ] Modo oscuro: splash y login con fondo oscuro, sin destello blanco. Logo sin recortar ni pixelar.
- [ ] Con sesión, arranque en frío: del splash a Licencias, sin ver un instante «No hay licencias».
- [ ] Al volver de segundo plano no reaparece el splash.
- [ ] Al iniciar o cerrar sesión con la app abierta, va una sola vez a Licencias o al login.

## 4. Listas y formularios — `tiradas-orden-y-formularios` (teléfono y tableta, Android e iOS)

- [ ] Tres tiradas del mismo año con fechas 20/11, 04/12 y 03/11 salen como 04/12, 20/11, 03/11. Con la misma
  fecha sale primero la creada después.
- [ ] Al guardar una licencia, una guía, una compra y una tirada se vuelve a la lista al instante, con el mensaje
  de guardado encima.
- [ ] Al guardar con un campo obligatorio vacío, el formulario sigue abierto y muestra el error.
- [ ] Al final de las cuatro listas y de los cuatro formularios, el último elemento queda por encima del FAB,
  también con el banner visible.

## 5. Compra↔guía — `compra-guia-link` (Android; iOS ya se vio en simulador, T37)

- [ ] Cierra sesión, vuelve a entrar y abre una compra. Muestra el cupo de su guía (no «0 / 0»), y al guardarla
  solo cambia el gastado de esa guía.

## 6. «Quitar anuncios» (cuenta distinta de la demo)

- [ ] iOS, sandbox: al comprar se van el banner y los nativos. Tras reinstalar, «Restaurar compra» los quita.
- [ ] Android, con un tester de licencias en la pista interna: igual.

## Cierre

- [ ] Todo lo anterior está marcado: T9 y T39 en sus `tasks.md`, `Estado: hecho` en las cuatro specs y #65 cerrado.
