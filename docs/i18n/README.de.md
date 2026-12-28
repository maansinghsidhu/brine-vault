# BrineVault — Gärlabor, Kimchi & Kombucha

**BrineVault** (`com.northfield.brinevault`) ist eine Offline-Gärungs-App für Android, ein adaptiver CO2-Entlüftungsplaner und ein `< 4.6 pH`-Lebensmittelsicherheits-Protokoll, entwickelt mit Kotlin, Jetpack Compose, Material 3, Room, WorkManager und Jetpack Glance.

## Hauptmerkmale
- **Gewichtgenaue Salinitäts-Engine:** Tauchsalzlake `(Gemüse + Wasser) * %`, Trockensalzung / Maische `Gemüse * %`, Verdünnungskorrekturen und Kombucha 1F/2F Tee-Zucker-Ansatz-Verhältnis-Skalierung.
- **Interaktives Glas-Füllstand- & pH-Säuerungskurven-Canvas:** Scrolle durch Gärtage, um den `< 4.6 pH`-Säuerungsschwellenwert, die regalstabile `< 4.2 pH`-Zone und den täglichen CO2-Aktivitätsrückgang zu prüfen.
- **Adaptiver Entlüftungsplaner & Jetpack Glance Widget:** WorkManager-Erinnerungen reduzieren sich natürlich von Tag 1–5 bis Tag 6–21+, mit interaktiven **Entlüftung erledigt**-Benachrichtigungstasten und einem Startbildschirm-Widget.
- **BrineVault Pro (Google Play Billing v8):** Optionale Pro-Mitgliedschaft (`$3.99/Mo`, `$24.99/Jahr`, `$49.99` lebenslang) für Gemini 2.5 Flash Glasoberflächen- (Kahm vs. Schimmel) & pH-Streifen-Fotochecks, multidirektionale Firebase Cloud Tresor Synchronisation und druckbare PDF-Sicherheitsblätter.

## Aus dem Quellcode bauen
```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

## Datenschutzrichtlinie
Siehe [PRIVACY_POLICY.de.md](PRIVACY_POLICY.de.md) oder besuche https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#brine-vault.
