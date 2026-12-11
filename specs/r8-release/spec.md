# Spec — R8 en la build de release de Android

- Slug: `r8-release`
- Estado: `implementado`
- Ticket: GitHub #74
- Plataformas: Android

Resumen: la build de release de Android sale reducida y ofuscada por R8, con el fichero de mapeo en Play y en
Crashlytics, el mismo comportamiento que hoy y el tamaño del APK medido antes y después.

## Problema

La 4.1.0 se publica sin optimizar: el APK pesa unos 35 MB y lleva código y recursos que no usa. Activar R8
sin cuidado rompe lo que depende de nombres en tiempo de ejecución y deja los fallos ilegibles en Crashlytics
y en Play. Hay que activarlo antes del próximo release, con una red de seguridad que no dependa del móvil.

## Objetivos

- Descarga y actualización más ligeras para quien instala la app.
- Fallos de producción legibles pese a la ofuscación.

## Fuera de alcance

- Publicar en AAB (#73, aplazado): se sigue subiendo APK.
- iOS (no usa R8) y la build de debug.
- Cambiar cómo la interfaz reconoce la pantalla actual (queda como deuda de diseño, ver plan).
- Perfiles de arranque (Baseline/Startup Profiles).
- Reducir las reglas amplias que traen las propias librerías.

## Criterios de aceptación

- [ ] AC1 CUANDO se genera el APK de release ENTONCES R8 reduce y ofusca el código, elimina los recursos no usados y deja el fichero de mapeo.
- [ ] AC2 CUANDO una lane de fastlane sube una versión a Play ENTONCES sube también el fichero de mapeo de esa versión.
- [ ] AC3 CUANDO se genera el APK de release ENTONCES el fichero de mapeo llega a Crashlytics sin pasos manuales.
- [ ] AC4 CUANDO la app de release navega entre pestañas, formularios y ajustes ENTONCES barras, botones flotantes y banner salen igual que en debug.
- [ ] AC5 CUANDO un usuario actualiza desde la 4.1.0 ENTONCES su cola de sincronización pendiente, sus tareas periódicas en segundo plano y las claves de sus datos en Firebase siguen funcionando.
- [ ] AC6 CUANDO se revisan las reglas de R8 del proyecto ENTONCES ninguna duplica las de una librería ni conserva un paquete entero, y cada una dice por qué existe.
- [ ] AC7 CUANDO un APK de release incumple lo que piden AC4 o AC5 ENTONCES la lane de fastlane se detiene antes de subir a Play.
- [ ] AC8 CUANDO se pasa la regresión completa con el APK de release en un móvil real ENTONCES login (email, Google), sync en ambos sentidos, CRUD de las 4 entidades, fotos, calendario, anuncios y compra/restauración de «Quitar anuncios» funcionan.
- [ ] AC9 CUANDO termina el cambio ENTONCES el tamaño del APK de release antes y después queda anotado.

## Preguntas abiertas

- Q1 ¿Se ejecuta AC8 en este sprint? — decidido: no (dispositivo no aprobado); queda como No comprobado y el owner pasa la checklist del plan antes de publicar.
- Q2 ¿Se activa R8 también en debug? — decidido: no; debug sigue sin R8 para depurar y compilar rápido.
- Q3 ¿Pueden las builds de release locales subir su mapeo a Crashlytics? — decidido: sí; va asociado a esa build y no afecta a producción.
