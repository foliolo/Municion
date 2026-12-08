# Spec — Arranque sin saltos antes de conocer la sesión

- Slug: `arranque-sin-sesion`
- Estado: `aprobado`
- Ticket: `n/a`
- Tipo: bug
- Plataformas: Android · iOS

Resumen: al abrir la app sin sesión se ve un instante la pantalla de Licencias vacía y luego salta al login;
arreglado, la app muestra una pantalla de arranque continua hasta saber si hay sesión.

## Comportamiento actual

- CUANDO se abre la app y Firebase aún no ha dicho si hay sesión (`AuthState.Loading`) ENTONCES se monta la
  navegación en Licencias (vacía, con barras y FAB), porque `MainScreen` trata `Loading` como `else -> Licencias`.
- CUANDO después Firebase responde «sin sesión» ENTONCES la app salta de Licencias al login.
- CUANDO se arranca en Android ENTONCES se ve una ventana en blanco del tema genérico; en iOS, un launch screen
  vacío (`UILaunchScreen {}`).

## Fuera de alcance

- El contenido de las pantallas de login, migración y listas.
- Animaciones del splash más allá del icono por defecto de Android.

## Criterios de aceptación

### Esperado (el arreglo)

- [ ] AC1 CUANDO el estado de sesión es desconocido ENTONCES no se monta ninguna pantalla de la app (ni login ni
  listas): solo la pantalla de arranque.
- [ ] AC2 CUANDO se resuelve sin sesión (o con error) ENTONCES la primera pantalla es el login, sin pasar por
  Licencias.
- [ ] AC3 CUANDO se resuelve con sesión ENTONCES la primera pantalla es Licencias; con cuenta anónima antigua,
  la migración.
- [ ] AC4 CUANDO se arranca en Android ENTONCES el splash del sistema (API SplashScreen de AndroidX, fondo del
  tema) se mantiene hasta que se conoce la sesión.
- [ ] AC5 CUANDO se arranca en iOS ENTONCES el launch screen muestra el fondo y el logo de la app, y la pantalla
  de arranque de Compose es idéntica (mismo fondo, logo de 96 pt centrado, esquinas de 20 pt), sin saltos.
- [ ] AC6 CUANDO el sistema está en modo oscuro ENTONCES splash, launch screen y pantalla de arranque usan el
  fondo oscuro del tema.

### Sin cambios (debe seguir funcionando)

- [ ] AC7 CUANDO se inicia sesión o se cierra ENTONCES la navegación a Licencias o al login funciona como hoy.
- [ ] AC8 CUANDO la app vuelve de segundo plano ENTONCES no vuelve a mostrarse la pantalla de arranque.

## Preguntas abiertas

- Ninguna (diseño aprobado por el usuario el 2026-12-08).
