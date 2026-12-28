# Política de Privacidad de BrineVault

Fecha de vigencia: 28 de diciembre de 2026  
Desarrollador: Northfield Software LTD (`support@northfieldsoftware.co.uk`)

## 1. Almacenamiento Local
BrineVault almacena tus tarros de fermentación, fórmulas de salinidad, registros de ventilación y lecturas de pH localmente en tu dispositivo utilizando Android Room y DataStore. Puedes usar todas las calculadoras principales, seguimiento de tarros, recordatorios de ventilación, exportación CSV/JSON y el widget de pantalla de inicio completamente sin conexión y sin necesidad de cuenta.

## 2. Sincronización Cloud Opcional y Verificación de Superficie por IA (Pro)
- **Inicio de sesión opcional con Google y sincronización Firestore:** Solo si decides iniciar sesión en los ajustes de la Bóveda, tus registros de tarros, fórmulas, registros de pH y preferencias se sincronizan bajo tu ID de usuario en Google Cloud Firestore.
- **Verificación de fotos por IA opcional (Firebase AI Logic):** Solo cuando seleccionas activamente una foto en la Verificación IA, la imagen se envía a Google Gemini mediante Firebase AI Logic para proporcionar una evaluación visual informativa sobre levadura kahm vs moho o tiras de pH. Las fotos no se venden ni se utilizan para publicidad de terceros.

## 3. Permisos y Facturación
- `POST_NOTIFICATIONS`: Se utiliza exclusivamente para recordatorios locales adaptativos de ventilación de tarros.
- **Google Play Billing:** Las suscripciones y desbloqueos vitalicios son procesados directamente por Google Play; BrineVault nunca almacena datos de tarjetas de pago.

## 4. Eliminación de Datos y Contacto
Puedes eliminar cualquier tarro localmente, cerrar sesión en cualquier momento o solicitar la eliminación de tu cuenta en la nube enviando un correo a `support@northfieldsoftware.co.uk`.
