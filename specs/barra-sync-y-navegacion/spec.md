# Spec — Barra de sincronización y navegación por rutas tipadas

- Slug: `barra-sync-y-navegacion`
- Estado: `implementado`
- Ticket: #62, #67, #68, #69, #71, #84
- Tipo: bug
- Plataformas: Android · iOS

Resumen: Tras sincronizar desaparece el botón, las pestañas apilan entradas tras el login, las listas dicen «vacío»
al sincronizar, asoma el banner con la compra, la pantalla se reconoce por texto y girar el móvil resincroniza.

## Comportamiento actual

- CUANDO termina una sincronización, bien o con error ENTONCES el botón de sincronizar no vuelve hasta reiniciar (#62).
- CUANDO se inicia sesión sin cerrar la app ENTONCES cada cambio de pestaña apila una entrada y «atrás» las recorre (#67).
- CUANDO se inicia sesión en una instalación limpia ENTONCES las listas dicen «no hay registros» mientras llegan (#68).
- CUANDO quien compró «Quitar anuncios» abre la app ENTONCES puede ver un fotograma del hueco del banner (#69).
- CUANDO una pantalla se reconoce por el texto de su ruta ENTONCES falla con argumentos o en iOS, como ya pasó (#71).
- CUANDO en Android se gira el móvil o cambia el tema con sesión ENTONCES arranca otra sincronización completa (#84).

## Fuera de alcance

- Externalizar los textos de los botones de añadir y de los avisos de sincronización (#64, PR aparte).
- Un indicador de carga nuevo en el cuerpo de las listas (Q2), y cambiar los avisos o los estados de sincronización.
- Rediseñar la sincronización para poder probarla entera: deuda en `journal.md`.

## Criterios de aceptación

### Esperado (el arreglo)

- [ ] AC1 CUANDO no hay sincronización en curso, acabara como acabara la última ENTONCES la barra de las listas muestra
  el botón de sincronizar; durante una, el indicador de progreso (#62 AC1).
- [ ] AC2 CUANDO la última sincronización falló y se pulsa el botón ENTONCES se sincroniza de nuevo (#62 AC2).
- [ ] AC3 CUANDO corren las pruebas automáticas ENTONCES una cubre la regla estado de sincronización → barra (#62 AC3).
- [ ] AC4 CUANDO se inicia sesión sin cerrar la app y se cambia de pestaña ENTONCES la pila no crece (#67 AC1).
- [ ] AC5 CUANDO después se pulsa «atrás» ENTONCES desde otra pestaña vuelve a Licencias y desde Licencias sale, como al
  arrancar con sesión (#67 AC2).
- [ ] AC6 CUANDO una lista está vacía mientras se sincroniza ENTONCES muestra la carga, no el mensaje de vacío (#68 AC1).
- [ ] AC7 CUANDO la sincronización termina sin datos ENTONCES se muestra el mensaje de vacío (#68 AC2).
- [ ] AC8 CUANDO la compra «Quitar anuncios» está en caché ENTONCES el hueco del banner no se ve nunca, ni al abrir (#69 AC1).
- [ ] AC9 CUANDO la app decide qué pantalla está a la vista ENTONCES usa el tipo de la ruta, nunca su texto (#71 AC1).
- [ ] AC17 CUANDO se gira el móvil o cambia el tema con sesión ENTONCES no arranca otra sincronización (#84 AC1).
- [ ] AC18 CUANDO corren las pruebas automáticas ENTONCES una cubre la regla «sincronizar una vez por sesión» (#84 AC3).

### Sin cambios (debe seguir funcionando)

- [ ] AC10 CUANDO se vuelve a una pestaña ENTONCES conserva su estado, como hoy (#67 AC3).
- [ ] AC11 CUANDO falla la sincronización con la lista vacía ENTONCES salen el mensaje de vacío y el aviso de error (#68 AC3).
- [ ] AC12 CUANDO una lista con datos se sincroniza ENTONCES sigue mostrando sus datos (vecino de #68).
- [ ] AC13 CUANDO no hay compra «Quitar anuncios» ENTONCES el banner se ve como hoy (#69 AC2).
- [ ] AC14 CUANDO corren las pruebas del marco de pantalla ENTONCES pasan, adaptadas al tipo de ruta (#71 AC2).
- [ ] AC15 CUANDO se abre una lista, un formulario o ajustes en iOS ENTONCES salen su título, el añadir y el guardar (#71 AC3).
- [ ] AC16 CUANDO arranca la app o cambia la pantalla ENTONCES barras, botón y banner aciertan desde el primer fotograma
  (arranque-sin-sesion AC10).
- [ ] AC19 CUANDO empieza una sesión, al arrancar o al entrar, con el mismo usuario u otro ENTONCES se sincroniza (#84 AC2).

## Preguntas abiertas

- Q1 ¿La carga de AC6 solo en la primera sincronización? — decidido: en cualquiera con la lista vacía; sin estado extra.
- Q2 ¿Qué se ve durante esa carga? — decidido: la carga de hoy (cuerpo en blanco) más el progreso de la barra (AC1).
