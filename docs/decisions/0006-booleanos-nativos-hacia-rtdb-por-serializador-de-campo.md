# ADR-0006: Booleanos nativos hacia RTDB por serializador de campo

- Estado: aceptada
- Fecha: 2026-12-10
- Decisores: propietario del proyecto (gates `define` y `tasks` de `specs/deleted-booleano/`, 2026-12-10)

## Contexto

iOS 4.1.0 guarda la marca de borrado (`deleted`) de licencias, guías, compras y tiradas como 0/1 en Realtime
Database; Android la guarda como true/false. La escritura pasa por GitLive (`setValue(entity)`), cuyo encoder deja
el `Boolean` de Kotlin tal cual en el mapa. En iOS, Kotlin/Native lo entrega a Firebase como un `NSNumber` que no es
el singleton `CFBoolean`, y Firebase iOS solo envía true/false para ese singleton.

Restricciones: la entidad de Room es también el formato remoto; el outbox serializa la entidad a JSON y el drenado
depende de la espera online/offline de GitLive 2.4.0 (retenido a propósito); la lógica solo-iOS no se puede probar en
el host. GitLive 2.4.0 ya lee 0/1 como booleano, así que la lectura no necesita cambios.

## Decisión

- Usaremos un serializador propio en el campo `deleted` de las cuatro entidades (`RtdbBooleanSerializer`, descriptor
  primitivo `BOOLEAN`). Con el encoder de GitLive delega en `SpecialValueSerializer` de GitLive y entrega el valor que
  devuelve `expect fun rtdbBoolean`: el `Boolean` en Android y `NSNumber.numberWithBool` (el `CFBoolean`) en iOS. Con
  cualquier otro encoder, como el `Json` del outbox, escribe un booleano normal.
- Declararemos `dev.gitlive:firebase-common-internal` (misma versión que GitLive, ya presente en runtime) para compilar
  contra `SpecialValueSerializer`, `encode` y `decode`. Es API interna: aviso en `libs.versions.toml`.
- Todo campo booleano nuevo que se sincronice con RTDB usará `RtdbBooleanSerializer`; un test lo exige para las
  cuatro entidades.
- La lectura sigue siendo la de GitLive (`decodeBoolean` acepta Boolean y Number), fijada con tests de
  caracterización.

## Consecuencias

### Positivas
- Arregla la causa en el único camino de escritura a RTDB, sin tocar el datasource ni la espera de GitLive.
- La costura (`NativeBooleanSerializer` con un mapeo inyectable) se prueba en commonTest: el valor nativo llega al
  mapa de GitLive.
- El formato del outbox no cambia: los cambios pendientes de 4.1.0 se suben tras actualizar.

### Negativas
- Depende de API interna de GitLive; al subir GitLive puede romperse (los tests del serializador fallarían en el host).
- Que el `CFBoolean` llegue intacto a Firebase iOS (supuesto A1) no se puede comprobar sin dispositivo; hay un informe
  en contra en el Slack de Kotlin. Hasta verificarlo no se endurecen las reglas.
- La entidad de Room lleva una anotación que solo importa a RTDB (deuda registrada en el journal).

## Alternativas consideradas

- Escribir en iOS con `FIRDatabaseReference` directo — habría que rehacer la espera online/offline de GitLive 2.4.0
  de la que depende el drenado del outbox. Queda como plan B si A1 falla.
- DTOs de escritura separados de las entidades, con mapeo — triplica el cambio y rehace todo el camino de escritura;
  aplazado como deuda de diseño.
- Poner `SpecialValueSerializer` directamente en el campo — su descriptor es de clase y el `Json` del outbox lanzaría.
- Lector tolerante propio en `TolerantParsers` — recibe DTOs ya decodificados y duplicaría lo que GitLive ya hace.
