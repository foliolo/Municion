# Spec — Workflows de publicación con ensayo

- Slug: `workflows-publicacion`
- Estado: `implementado`
- Ticket: GitHub #66
- Plataformas: Android · iOS (CI de publicación)

Resumen: se sigue publicando al empujar un tag `vX.Y.Z`; se añade un ensayo manual que compila y firma sin
subir nada, y una subida correcta a TestFlight deja de marcarse como fallida.

## Problema

Los flujos de publicación de CI nunca se han ejecutado: 4.1.0 se subió a mano. Nadie sabe si funcionan
con los secretos reales, y un tag `v*` los dispara sin red. Además, la subida a TestFlight se marca como
fallida aunque haya ido bien, y reintentarla gasta un número de build.

## Objetivos

- Crear un tag es un paso de confianza, porque antes se ensayó lo mismo sin publicar.
- El resultado de una subida a TestFlight es fiable.

## Fuera de alcance

- Publicar en formato AAB (#73, aplazado por el dueño) y adoptar Play App Signing.
- Promocionar a producción, enviar a revisión, metadatos y capturas.
- Ejecutar el ensayo en CI con los secretos reales: lo lanza el dueño (AC2).
- El flujo de compilación de PR y la versión de Xcode del runner.

## Criterios de aceptación

- [ ] AC1 CUANDO se empuja un tag `vX.Y.Z` ENTONCES Android sube a la pista interna como borrador e iOS a TestFlight, con esa versión.
- [ ] AC2 CUANDO el dueño lanza el ensayo en CI con los secretos reales ENTONCES los dos flujos acaban en verde, con binario firmado y sin subir nada.
- [ ] AC3 CUANDO la herramienta de subida de Apple imprime el error del fichero de reanudación y luego «UPLOAD SUCCEEDED with no errors» ENTONCES la subida cuenta como correcta, en local y en CI.
- [ ] AC4 CUANDO se lee la sección «Releases» del `CLAUDE.md` ENTONCES describe el tag, el ensayo y los comandos locales vigentes.
- [ ] AC5 CUANDO se lanza un flujo a mano sin tocar las opciones ENTONCES es un ensayo y no sube nada a ninguna tienda.
- [ ] AC6 CUANDO se ensaya desde una rama ENTONCES se compila el código de esa rama, aunque el tag aún no exista.
- [ ] AC7 CUANDO se pide a mano una subida real desde algo que no es el propio tag ENTONCES el flujo falla antes de compilar.
- [ ] AC8 CUANDO el tag no tiene la forma `vX.Y.Z` ENTONCES los dos flujos fallan antes de compilar.
- [ ] AC9 CUANDO la credencial de Google Play no sirve ENTONCES el flujo Android falla, en vez de seguir con el número de versión 1.
- [ ] AC10 CUANDO falta la firma de Android ENTONCES el flujo falla, en vez de dar por bueno un APK sin firmar.
- [ ] AC11 CUANDO se construye el binario iOS ENTONCES su versión es la del tag y su build el siguiente libre de TestFlight; si no, falla antes de subir.
- [ ] AC12 CUANDO acaba un ensayo ENTONCES el log muestra la versión y el número de build que se habrían subido.
- [ ] AC13 CUANDO se usan los comandos locales de subida de Android e iOS ENTONCES suben igual que hoy: APK borrador a la pista interna y build a TestFlight.

## Preguntas abiertas

- Q1 ¿Publicar por tag o solo a mano? — **resuelto (dueño, 2026-12-10): por tag `v*`, con ensayo manual**.
- Q2 ¿Ejecuta el agente el ensayo en CI con secretos reales? — **resuelto: no este sprint; AC2 queda «No comprobado» con instrucciones en el plan**.
- Q3 ¿Se admiten sufijos tipo `-rc1` en el tag? — **resuelto: no; App Store solo acepta versiones numéricas**.
- Q4 ¿Comprueba el ensayo la huella del certificado Android? — **resuelto: no; solo que el APK salga firmado (hueco en `journal.md`)**.
- Q5 ¿Además de actualizar fastlane, consultar App Store Connect tras un error de subida? — **resuelto: no (D4 del plan)**.
