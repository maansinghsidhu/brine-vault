# BrineVault — Laboratoire de Fermentation, Kimchi & Kombucha

**BrineVault** (`com.northfield.brinevault`) est une application de fermentation Android hors ligne, un planificateur adaptatif de dégagement de CO2 et un journal de sécurité alimentaire `< 4.6 pH` créé avec Kotlin, Jetpack Compose, Material 3, Room, WorkManager et Jetpack Glance.

## Fonctionnalités Principales
- **Moteur de Salinité Précis :** Saumure par immersion `(Légumes + Eau) * %`, salage à sec / purée `Légumes * %`, correction de dilution par équilibre et mise à l'échelle des proportions de thé, sucre et thé mère pour Kombucha 1F/2F.
- **Courbe Interactive de Remplissage et d'Acidification pH :** Glissez à travers les jours de fermentation pour inspecter le seuil d'acidification `< 4.6 pH`, la zone stable `< 4.2 pH` et le déclin quotidien de l'activité du CO2.
- **Planificateur Adaptatif de Dégagement & Widget Jetpack Glance :** Les rappels WorkManager s'ajustent naturellement des jours 1–5 aux jours 6–21+, avec des boutons de notification interactifs **Rot effectué** et un widget d'écran d'accueil Glance.
- **BrineVault Pro (Google Play Billing v8) :** Abonnement Pro optionnel (`3,99 $/mois`, `24,99 $/an`, `49,99 $` à vie) débloquant l'inspection de surface par Gemini 2.5 Flash (kahm vs moisissure) et bandelettes pH, la synchronisation Cloud Vault multi-appareil et les fiches de sécurité PDF imprimables.

## Compiler à partir du Code Source
```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

## Politique de Confidentialité
Consultez [PRIVACY_POLICY.fr.md](PRIVACY_POLICY.fr.md) ou visitez https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#brine-vault.
