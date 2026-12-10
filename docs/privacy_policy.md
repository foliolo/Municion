# 🇪🇸 Política de Privacidad (Español)

## 1. Introducción

Esta Política de Privacidad describe cómo **Tu Armería** ("la app", "nosotros") recoge, utiliza y protege tu información. Tu Armería es una aplicación para gestionar documentación de armas, munición, licencias y tiradas conforme a la normativa española de armas. Al usar la app aceptas las prácticas descritas aquí. El tratamiento se rige por el Reglamento (UE) 2016/679 (RGPD) y la Ley Orgánica 3/2018 (LOPDGDD).

**Responsable del tratamiento:** `Alberto Hidalgo García`

**Contacto de privacidad:** `admin@apptolast.com`

## 2. Qué datos recogemos y con qué finalidad

### a) Datos de cuenta
Cuando creas una cuenta o inicias sesión (correo y contraseña, Google o Apple) recogemos tu **correo electrónico**, y si inicias sesión con un proveedor social, tu **nombre** y **foto de perfil**. Se te asigna un **identificador de usuario** único. También es posible usar la app de forma **anónima**.
*Finalidad:* crear y proteger tu cuenta, autenticarte y sincronizar tus datos entre dispositivos. *Base legal:* ejecución del contrato (prestación del servicio).

### b) Contenido que tú creas
La app almacena la información que introduces: **licencias, guías de pertenencia, compras de munición y tiradas**, incluidos datos como números de licencia, de guía y de arma, nombre, DNI, número de abonado, número de seguro, calibres, cupos y **fotografías** de armas, licencias y compras.
*Finalidad:* prestar la funcionalidad principal de la app (llevar tu documentación y cupos al día). *Base legal:* ejecución del contrato.
Estos datos se guardan **localmente en tu dispositivo** y, si tienes sesión iniciada, se **sincronizan de forma cifrada** con la nube (Google Firebase Realtime Database y Firebase Storage) para copia de seguridad y acceso multidispositivo.

### c) Diagnóstico y analítica
Usamos **Google Firebase Crashlytics** (informes de fallos) y **Firebase Analytics** (interacción con la app, eventos de uso, identificadores de dispositivo/instalación).
*Finalidad:* mantener la estabilidad, detectar errores y entender el uso agregado para mejorar la app. *Base legal:* interés legítimo. Los datos sensibles (números de licencia/guía/arma, nombre, DNI, abonado, seguro) **nunca** se envían a la analítica ni a los informes de fallos.

### d) Publicidad
La versión gratuita muestra anuncios mediante **Google AdMob**. AdMob puede recoger el **identificador de publicidad (IDFA)**, datos de interacción con los anuncios y la **ubicación aproximada** (derivada de la IP). En iOS se solicita tu permiso de seguimiento (ATT) y se gestiona el **consentimiento (UMP)** antes de mostrar anuncios personalizados.
*Finalidad:* mostrar y medir publicidad. *Base legal:* consentimiento. Puedes **eliminar los anuncios** con una compra única (ver apartado e) y revocar el consentimiento desde "Opciones de privacidad" en Ajustes o desde los ajustes de seguimiento de tu dispositivo.

### e) Compras dentro de la app
La compra "Quitar anuncios" se gestiona con **RevenueCat**, que recibe tu **historial de compra** y un **identificador de usuario** de la app. El **pago lo procesa Apple/Google**; nosotros **no** recibimos datos de tu tarjeta.
*Finalidad:* gestionar tu compra y el estado "sin anuncios". *Base legal:* ejecución del contrato.

### f) Seguridad anti-abuso
Usamos **Firebase App Check** para verificar que las peticiones provienen de instalaciones legítimas de la app. Esto procesa tokens de integridad del dispositivo, no datos personales identificables.

### g) Permisos del dispositivo
La app solo usa estos permisos cuando tú lo pides y para lo que se indica:
- **Cámara y fotos:** para hacer o elegir la fotografía que adjuntas a una licencia, una guía o una compra. Solo se guarda la imagen que eliges.
- **Calendario:** para crear en el calendario de tu dispositivo dos recordatorios de la caducidad de cada licencia (el día de caducidad y un mes antes) y para borrarlos o actualizarlos cuando editas o eliminas esa licencia. La app pide acceso completo porque iOS no permite borrar eventos con un acceso de solo escritura. No lee ni envía a ningún sitio el resto de tus eventos.

### h) Mensajes de soporte
Si nos envías una sugerencia, un error o un comentario desde Ajustes, guardamos en tu cuenta el **tipo y el texto del mensaje**, la **fecha**, el **idioma** de la app y tu **identificador de usuario** y, si dejas marcada la casilla «Incluir datos técnicos», la **versión de la app, la plataforma, la versión del sistema y el modelo del dispositivo**. Nos llega por correo electrónico a `admin@apptolast.com` junto con el **correo de tu cuenta**, si tiene uno, para poder responderte; si usas la app de forma anónima no podremos contestarte.
*Finalidad:* atender y responder tu mensaje y mejorar la app. *Base legal:* consentimiento (el envío es voluntario).

## 3. Encargados y terceros

Compartimos datos con los proveedores que prestan estos servicios, actuando como encargados del tratamiento:
- **Google** (Firebase Auth, Realtime Database, Storage, Analytics, Crashlytics, App Check, Cloud Functions; AdMob; UMP; Google Workspace, el correo con el que recibimos y respondemos los mensajes de soporte).
- **RevenueCat** (gestión de compras).
- **Apple** (proceso de pago y, en su caso, Inicio de sesión con Apple).

No vendemos tus datos personales.

## 4. Transferencias internacionales

Algunos proveedores (Google, RevenueCat) tratan datos en servidores fuera del Espacio Económico Europeo, incluido Estados Unidos. Estas transferencias se amparan en las garantías adecuadas previstas por el RGPD (p. ej. Cláusulas Contractuales Tipo).

## 5. Conservación de los datos

Conservamos tus datos mientras mantengas la cuenta. Si **eliminas tu cuenta** desde la app, se borran tus datos locales y se solicita el borrado de tus datos en la nube. Los informes de fallos y la analítica se conservan durante periodos limitados según las políticas de Google. Los mensajes de soporte se guardan en tu cuenta mientras exista y se borran con ella; la copia que recibimos por correo se conserva como máximo 24 meses.

## 6. Tus derechos

Tienes derecho a **acceder, rectificar, suprimir, limitar, oponerte y portar** tus datos, y a **retirar el consentimiento** en cualquier momento. Puedes ejercerlos:
- Desde la app: editar o borrar tus registros y **eliminar tu cuenta** (Ajustes → Eliminar cuenta).
- Escribiéndonos a `admin@apptolast.com`.

También puedes reclamar ante la **Agencia Española de Protección de Datos (AEPD)** — www.aepd.es.

## 7. Seguridad

Aplicamos medidas técnicas y organizativas razonables (cifrado en tránsito, autenticación, App Check). Ningún sistema es 100 % seguro, pero los datos más sensibles se mantienen preferentemente en tu dispositivo.

## 8. Menores

La app está dirigida a personas adultas titulares de licencias o documentación de armas y **no está destinada a menores de edad**. No recogemos conscientemente datos de menores.

## 9. Cambios en esta política

Podemos actualizar esta política. Publicaremos la versión vigente en esta misma URL e indicaremos la fecha de "última actualización".

## 10. Contacto

Para cualquier cuestión sobre privacidad: `admin@apptolast.com`.

---
---

# 🇬🇧 Privacy Policy (English)

## 1. Introduction

This Privacy Policy explains how **Tu Armería** ("the app", "we") collects, uses and protects your information. Tu Armería is an app for managing firearms documentation, ammunition, licences and shooting events in compliance with Spanish firearms regulations. By using the app you agree to the practices described here. Processing is governed by Regulation (EU) 2016/679 (GDPR) and Spanish Organic Law 3/2018.

**Data controller:** `Alberto Hidalgo García`

**Privacy contact:** `admin@apptolast.com`

## 2. What data we collect and why

### a) Account data
When you create an account or sign in (email and password, Google or Apple) we collect your **email address**, and, if you sign in with a social provider, your **name** and **profile photo**. You are assigned a unique **user identifier**. You may also use the app **anonymously**.
*Purpose:* to create and secure your account, authenticate you and sync your data across devices. *Legal basis:* performance of a contract (providing the service).

### b) Content you create
The app stores the information you enter: **licences, firearm ownership permits (guías), ammunition purchases and shooting events**, including data such as licence, permit and weapon numbers, name, national ID (DNI), subscriber number, insurance number, calibres, quotas and **photos** of firearms, licences and purchases.
*Purpose:* to provide the app's core functionality (keeping your documentation and quotas up to date). *Legal basis:* performance of a contract.
This data is stored **locally on your device** and, if you are signed in, **securely synced** to the cloud (Google Firebase Realtime Database and Firebase Storage) for backup and multi-device access.

### c) Diagnostics and analytics
We use **Google Firebase Crashlytics** (crash reports) and **Firebase Analytics** (app interaction, usage events, device/installation identifiers).
*Purpose:* to keep the app stable, detect bugs and understand aggregate usage to improve the app. *Legal basis:* legitimate interest. Sensitive fields (licence/permit/weapon numbers, name, DNI, subscriber, insurance) are **never** sent to analytics or crash reports.

### d) Advertising
The free version shows ads through **Google AdMob**. AdMob may collect the **advertising identifier (IDFA)**, ad interaction data and **approximate location** (derived from IP). On iOS we request your tracking permission (ATT) and manage **consent (UMP)** before showing personalized ads.
*Purpose:* to display and measure advertising. *Legal basis:* consent. You can **remove ads** with a one-time purchase (see e) and withdraw consent from "Privacy options" in Settings or from your device's tracking settings.

### e) In-app purchases
The "Remove ads" purchase is handled by **RevenueCat**, which receives your **purchase history** and an app **user identifier**. **Payment is processed by Apple/Google**; we do **not** receive your card details.
*Purpose:* to manage your purchase and the "ad-free" status. *Legal basis:* performance of a contract.

### f) Anti-abuse security
We use **Firebase App Check** to verify that requests come from legitimate installs of the app. This processes device integrity tokens, not identifiable personal data.

### g) Device permissions
The app only uses these permissions when you ask it to, and only for the purpose described:
- **Camera and photos:** to take or choose the photo you attach to a licence, a firearm permit or a purchase. Only the image you choose is stored.
- **Calendar:** to create two reminders of each licence's expiry in your device's calendar (on the expiry date and one month before) and to delete or update them when you edit or delete that licence. The app asks for full access because iOS does not allow deleting events with write-only access. It does not read or send anywhere any of your other events.

### h) Support messages
If you send us a suggestion, a bug report or a comment from Settings, we store in your account the **message type and text**, the **date**, the app **language** and your **user identifier** and, if you leave the "Include technical data" box ticked, the **app version, platform, system version and device model**. It reaches us by email at `admin@apptolast.com` together with your **account's email address**, if it has one, so that we can reply; if you use the app anonymously we cannot reply to you.
*Purpose:* to handle and answer your message and to improve the app. *Legal basis:* consent (sending it is voluntary).

## 3. Processors and third parties

We share data with the providers that deliver these services, acting as data processors:
- **Google** (Firebase Auth, Realtime Database, Storage, Analytics, Crashlytics, App Check, Cloud Functions; AdMob; UMP; Google Workspace, the email service we use to receive and answer support messages).
- **RevenueCat** (purchase management).
- **Apple** (payment processing and, where applicable, Sign in with Apple).

We do not sell your personal data.

## 4. International transfers

Some providers (Google, RevenueCat) process data on servers outside the European Economic Area, including the United States. These transfers rely on the appropriate safeguards required by the GDPR (e.g. Standard Contractual Clauses).

## 5. Data retention

We keep your data for as long as you maintain your account. If you **delete your account** from the app, your local data is erased and deletion of your cloud data is requested. Crash reports and analytics are retained for limited periods according to Google's policies. Support messages are kept in your account for as long as it exists and are deleted with it; the copy we receive by email is kept for at most 24 months.

## 6. Your rights

You have the right to **access, rectify, erase, restrict, object to and port** your data, and to **withdraw consent** at any time. You can exercise these rights:
- In the app: edit or delete your records and **delete your account** (Settings → Delete account).
- By contacting us at `admin@apptolast.com`.

You may also lodge a complaint with the **Spanish Data Protection Agency (AEPD)** — www.aepd.es — or your local supervisory authority.

## 7. Security

We apply reasonable technical and organizational measures (encryption in transit, authentication, App Check). No system is 100% secure, but the most sensitive data is kept primarily on your device.

## 8. Children

The app is intended for adults who hold firearms licences or documentation and is **not directed to children**. We do not knowingly collect data from minors.

## 9. Changes to this policy

We may update this policy. The current version will be posted at this same URL with the "last updated" date.

## 10. Contact

For any privacy questions: `admin@apptolast.com`.
