# BrineVault — Lacto-Fermentation, Kimchi & Kombucha Brine Lab

**BrineVault** (`com.northfield.brinevault`) is an offline-first Android fermentation calculator, adaptive CO2 burp scheduler, and `< 4.6 pH` food-safety log built with Kotlin, Jetpack Compose, Material 3, Room, WorkManager, and Jetpack Glance.

## Core Features
- **Weight-Accurate Salinity Engine:** Submersion brine `(Veg + Water) * %`, dry-salting / pepper mash `Veg * %`, equilibrium dilution correction, and Kombucha 1F/2F tea-sugar-starter ratio scaling.
- **Interactive Jar-Fill & pH Acidification Curve Canvas:** Scrub across fermentation days to inspect the `< 4.6 pH` acidification threshold, `< 4.2 pH` shelf-stable zone, and daily CO2 activity taper.
- **Adaptive Burp Scheduler & Jetpack Glance Widget:** WorkManager reminders taper naturally from Days 1–5 to Days 6–21+, with actionable **Burp Done** notification buttons and a home-screen Glance widget.
- **BrineVault Pro (Google Play Billing v8):** Optional Pro membership (`$3.99/mo`, `$24.99/yr`, `$49.99` lifetime) unlocking Gemini 2.5 Flash jar-surface (kahm vs mold) & pH-strip photo checks, multi-device Firebase Cloud Vault sync, and printable PDF safety sheets.

## Build From Source
```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

## Privacy Policy
Read [PRIVACY_POLICY.md](PRIVACY_POLICY.md) or visit https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#brine-vault.
