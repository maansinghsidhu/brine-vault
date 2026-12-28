# BrineVault Datenschutzrichtlinie

Datum des Inkrafttretens: 28. Dezember 2026  
Entwickler: Northfield Software LTD (`support@northfieldsoftware.co.uk`)

## 1. Lokale Speicherung
BrineVault speichert deine Gärgläser, Salinitätsformeln, Entlüftungsprotokolle und pH-Messungen lokal auf deinem Gerät mithilfe von Android Room und DataStore. Du kannst alle Kernrechner, Glasverfolgung, Entlüftungserinnerungen, CSV/JSON-Export und das Startbildschirm-Widget komplett offline und ohne Konto verwenden.

## 2. Optionale Cloud-Synchronisation & KI-Oberflächencheck (Pro)
- **Optionale Google-Anmeldung & Firestore-Tresor-Sync:** Nur wenn du dich in den Tresor-Einstellungen anmeldest, werden deine Glasdatensätze, Formeln, pH-Protokolle und Einstellungen unter deiner Tenant-User-ID in Google Cloud Firestore synchronisiert.
- **Optionaler KI-Fotocheck (Firebase AI Logic):** Nur wenn du aktiv ein Foto im KI-Check auswählst, wird das Bild über Firebase AI Logic an Google Gemini gesendet, um eine informative visuelle Kahmhefe-vs-Schimmel- oder pH-Streifen-Bewertung bereitzustellen. Fotos werden weder verkauft noch für Werbung Dritter verwendet.

## 3. Berechtigungen & Abrechnung
- `POST_NOTIFICATIONS`: Wird ausschließlich für lokale, adaptive Gär-Entlüftungserinnerungen verwendet.
- **Google Play Billing:** Abonnements und lebenslange Freischaltungen werden direkt von Google Play abgewickelt; BrineVault speichert niemals Zahlungskartendaten.

## 4. Datenlöschung & Kontakt
Du kannst jedes Glas lokal löschen, dich jederzeit abmelden oder die Löschung deines Cloud-Kontos per E-Mail an `support@northfieldsoftware.co.uk` anfordern.
