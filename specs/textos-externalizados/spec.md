# Spec — Textos de la UI externalizados

- Slug: `textos-externalizados`
- Estado: `implementado`
- Ticket: #64
- Plataformas: Android · iOS

Resumen: Todo texto visible de la app sale de los recursos en español e inglés y los ViewModels exponen recursos con
argumentos, no texto; con el sistema en inglés la app deja de mezclar idiomas.

## Problema

Unos 150 textos están escritos en español dentro del código común: avisos, errores, etiquetas de formularios y
descripciones para lector de pantalla. Con el sistema en inglés salen junto a etiquetas en inglés, y TalkBack y
VoiceOver los leen igual. Lo señaló la auditoría para App Store; versión sugerida 4.2.0.

## Objetivos

- Quien tiene el sistema en inglés usa la app en un solo idioma, también con lector de pantalla.
- Un texto escrito a mano en la UI se detecta en las pruebas, antes de llegar a la tienda.

## Fuera de alcance

- Datos guardados que se ven: «Sin marca» y similares del sync, la modalidad «Precisión» y las notas de los
  recordatorios de calendario, que son la clave con la que se borran.
- Textos del shell nativo: permisos de `Info.plist` en iOS y `androidApp`; van en un ticket aparte.
- Selector de idioma dentro de la app e idiomas nuevos.
- Separar formularios y migración en contenido sin estado para darles `@Preview`.
- Que el estado de formulario común absorba el del formulario de sugerencias (Q2).
- Borrar claves antiguas sin uso de los ficheros de textos.

## Criterios de aceptación

- [ ] AC1 CUANDO se revisa el código común ENTONCES ningún texto visible, tampoco las descripciones para lector de
  pantalla, está escrito fuera de las `@Preview` (#64 AC1).
- [ ] AC2 CUANDO existe un texto ENTONCES tiene versión en español (`values/`, por defecto) y en inglés (`values-en/`),
  con los mismos argumentos (#64 AC2).
- [ ] AC3 CUANDO un ViewModel expone un mensaje o un error ENTONCES es un recurso con sus argumentos, nunca texto (#64 AC3).
- [ ] AC4 CUANDO el sistema está en español ENTONCES cada pantalla muestra los textos de hoy, salvo lo que cambian AC5–AC8.
- [ ] AC5 CUANDO un texto lleva una cantidad (registros por revisar, días hasta caducar, unidades, elementos tras
  sincronizar) ENTONCES concuerda en número en los dos idiomas.
- [ ] AC6 CUANDO guardar, borrar, sincronizar o entrar falla por un error técnico ENTONCES sale un mensaje traducido,
  nunca el texto interno del error.
- [ ] AC7 CUANDO guardar una compra supera el cupo ENTONCES el error dice las unidades pedidas y el cupo disponible.
- [ ] AC8 CUANDO entrar falla por una causa conocida (cuenta inexistente, credenciales, contraseña débil, cuenta ya
  creada, red, demasiados intentos, cancelado, proveedor no configurado) ENTONCES sale su mensaje traducido.
- [ ] AC9 CUANDO se borra una compra sin ajustar el cupo ENTONCES sale su aviso propio y no el de borrado, como hoy.

## Preguntas abiertas

- Q1 ¿Se traducen las marcas «Google» y «Apple»? — decidido: no; recurso no traducible en `values/` (plan D6).
- Q2 ¿El estado común de formularios absorbe el de sugerencias (deuda de `sugerencias-y-valoracion`)? — decidido: no
  aquí; ese PR aún no tiene código. Se revisa cuando exista.
- Q3 ¿Check de CI para literales nuevos (opcional en #64)? — decidido: sí, como prueba que ya corre en CI (plan D7).
- Q4 ¿Los errores técnicos conservan su texto interno? — decidido: no; mensaje traducido y el error a Crashlytics (plan D3).
- Q5 ¿Carpetas de idioma? — decidido: español en `values/` e inglés en `values-en/`, como el repo; #64 copia la regla
  genérica, que las invierte (plan D1).
