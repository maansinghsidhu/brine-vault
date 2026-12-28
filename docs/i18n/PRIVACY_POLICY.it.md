# Informativa sulla Privacy di BrineVault

Data di entrata in vigore: 28 dicembre 2026  
Sviluppatore: Northfield Software LTD (`support@northfieldsoftware.co.uk`)

## 1. Archiviazione Locale (Local-First)
BrineVault memorizza i tuoi barattoli di fermentazione, formule di salinità, registri di sfiato e letture di pH localmente sul tuo dispositivo tramite Android Room e DataStore. Puoi utilizzare tutti i calcolatori, il tracciamento dei barattoli, i promemoria di sfiato, l'esportazione CSV/JSON e il widget della schermata iniziale completamente offline senza alcun account richiesto.

## 2. Sincronizzazione Cloud Facoltativa & Controllo AI (Pro)
- **Accesso Google e Sincronizzazione Firestore Vault Facoltativi:** Solo se scegli di effettuare l'accesso nelle Impostazioni Vault, i tuoi record dei barattoli, le formule, i registri pH e le preferenze vengono sincronizzati sotto il tuo ID utente tenant (`users/{uid}/...`) in Google Cloud Firestore.
- **Controllo AI delle Foto Facoltativo (Firebase AI Logic):** Solo quando selezioni attivamente una foto nel controllo AI, l'immagine viene inviata a Google Gemini tramite Firebase AI Logic per fornire una valutazione visiva informativa (lieviti kahm vs muffa o strisce pH). Le foto non vengono vendute né utilizzate per pubblicità di terze parti.

## 3. Autorizzazioni e Fatturazione
- `POST_NOTIFICATIONS`: Utilizzato esclusivamente per promemoria locali di sfiato barattoli adattivi.
- **Google Play Billing:** Gli abbonamenti e gli sblocchi a vita sono elaborati direttamente da Google Play; BrineVault non memorizza mai i dettagli delle carte di pagamento.

## 4. Cancellazione dei Dati e Contatti
Puoi eliminare qualsiasi barattolo localmente, uscire dall'account in qualsiasi momento o richiedere la cancellazione dell'account cloud inviando un'e-mail a `support@northfieldsoftware.co.uk`.
