# ADR-0002: Acceso completo al calendario en iOS

- Estado: aceptada
- Fecha: 2026-12-08
- Decisores: propietario del proyecto (gate `define` de `specs/appstore-resubmission/`, D1, 2026-12-07)

## Contexto

La app crea en el calendario del dispositivo dos avisos por licencia, el día de la caducidad y 30 días
antes, y debe borrarlos o sustituirlos cuando la licencia se borra o se edita. Desde iOS 17, EventKit separa
el acceso de solo escritura del acceso completo. Con solo escritura no se pueden leer ni borrar eventos,
tampoco los que creó la propia app. La app usaba el API deprecado `requestAccessToEntityType` y solo
declaraba `NSCalendarsUsageDescription`.

## Decisión

- En iOS pediremos acceso completo con `requestFullAccessToEvents` y declararemos
  `NSCalendarsFullAccessUsageDescription`, cuyo texto explica que hace falta para borrar los avisos al
  editar o borrar una licencia. La política de privacidad lo explica también.
- Solo se pide el permiso cuando hay avisos que crear. Borrar usa el acceso ya concedido (`hasAccess`), así
  que borrar una licencia o convertirla en tipo A nunca muestra el diálogo (fix de converge, 2026-12-08).
- En Android basta `WRITE_CALENDAR`: los avisos se borran con un `delete` por selección, sin consultar el
  proveedor (consultar exige `READ_CALENDAR`; T42).

## Consecuencias

### Positivas
- Editar y borrar licencias deja el calendario limpio, sin duplicados ni eventos huérfanos.
- Un único permiso por plataforma, pedido solo cuando aporta algo al usuario.

### Negativas
- El acceso completo permite leer todo el calendario; App Review puede preguntar por qué hace falta.
  La justificación va en `Info.plist`, en la política de privacidad y en las notas de revisión.

## Alternativas consideradas

- Acceso de solo escritura — no permite borrar ni sustituir los avisos: al editar se acumulan duplicados.
- Guardar el identificador de cada evento en Room — exige migración y sigue necesitando leer el calendario
  para validar que el evento existe.
