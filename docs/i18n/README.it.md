# BrineVault — Laboratorio di Fermentazione, Kimchi e Kombucha

**BrineVault** (`com.northfield.brinevault`) è un'applicazione Android offline-first per il calcolo della fermentazione, pianificazione adattiva dello sfiato di CO2 e registro di sicurezza alimentare `< 4.6 pH`, sviluppata con Kotlin, Jetpack Compose, Material 3, Room, WorkManager e Jetpack Glance.

## Caratteristiche Principali
- **Motore di Salinità Accurato:** Salamoia a immersione `(Verdura + Acqua) * %`, salatura a secco / macerazione `Verdura * %`, correzione della diluizione di equilibrio e proporzioni tè-zucchero-starter per Kombucha 1F/2F.
- **Grafico Interattivo Riempimento e Curva pH:** Scorri tra i giorni di fermentazione per verificare la soglia di sicurezza `< 4.6 pH`, la zona stabile `< 4.2 pH` e il calo dell'attività di CO2.
- **Pianificatore Sfiati Adattivo e Widget Glance:** Promemoria WorkManager dai giorni 1–5 ai giorni 6–21+, con pulsanti di notifica **Sfiato Completato** e widget Glance per la schermata iniziale.
- **BrineVault Pro (Google Play Billing v8):** Abbonamento opzionale (`3,99 €/mese`, `24,99 €/anno`, `49,99 €` a vita) che sblocca controlli fotografici della superficie con Gemini 2.5 Flash, sincronizzazione Cloud Vault e fogli PDF stampabili.

## Compilazione dal Codice Sorgente
```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

## Informativa sulla Privacy
Consulta [PRIVACY_POLICY.it.md](PRIVACY_POLICY.it.md) o visita https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#brine-vault.
