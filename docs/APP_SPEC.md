# BrineVault (`brine-vault`) — Bespoke Commercial Google Play Specification

- **Global Portfolio Number:** App #86 of 150 (Wave 3 · Position #26/30)
- **Package ID:** `com.northfield.brinevault`
- **Google Play Title (`<= 30` chars):** `BrineVault: Ferment & Brine`
- **Cluster & Pillar:** `C3` — Specialty Beverage, Fermentation, Pizza, BBQ & Precision Culinary Labs (Pillar C — High-Habit Prosumer, Study, Mastery & Creator Workbenches)
- **Research Rubric Score:** **93/100**
- **Firebase Blaze Project:** `fleet-04-maani`
- **Identity Platform Auth Tenant ID (`FIREBASE_TENANT_ID`):** `brine-vault-2scg5`
- **Named Cloud Firestore Database ID (`FIRESTORE_DATABASE_ID`):** `brine-vault`
- **Privacy Policy URL:** `https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#brine-vault`

---

## 1. Market Research & Competitor Gap Evidence
- **Value Proposition:** Lacto-fermentation, kimchi & kombucha brine salinity %, burp timer & pH vault
- **Competitor Gap Verified:** Play Store fermentation users report that existing trackers are either beer/wine gravity clones unsuited for solid-state lacto-ferments (kimchi, kraut, hot sauce) or glorified note apps with unreliable burp notifications. Fermenters need weight-accurate brine salinity %, pH food-safety logging (<4.6 Botulism threshold), and dependable burp reminders.
- **Primary ASO Keyword:** `fermentation brine calculator`
- **Secondary ASO Keywords:** `kimchi salt percentage calculator`, `lacto fermentation tracker`, `kombucha batch log`

## 2. Strictly Bespoke UX & Visual Identity (ZERO Starter Templates Allowed)
- **UX Navigation Paradigm (Build Ground-Up):** **Jar-Card Grid & Milestone Rail**
- **Design Archetype:** Organic Calm
- **Verified Light/Dark Brand Palette (`>= 4.5:1` WCAG Contrast):**
  - Light Surface: `#F5F8F2` · Dark Surface: `#101512`
  - Primary Accent: `#2E6F40` · Secondary Accent: `#B84A24`
- **Typography Pairing:** Outfit (Rounded Display) + JetBrains Mono (Tabular % Salt & pH Readings) (use `fontFeatureSettings = "tnum"` on all numeric metrics/calculators).
- **Signature Custom Compose `Canvas` / Interactive Control:** Interactive Jar-Fill & pH Acidification Curve Canvas showing safe <4.6 pH target zone and daily CO2 activity taper
- **Native Android Superpower:** Jetpack Glance Jar-Burp & Day-Count Widget plus Actionable Burp-Done Notification that logs gas release and schedules the next interval without opening the app
- **Permissions Policy:** `android.permission.POST_NOTIFICATIONS`

## 3. Core Pure-Kotlin Domain Engine
Precision weight-based salinity engine supporting both submersion brine (Salt_g = (VegWeight_g + WaterWeight_g) * TargetSalinity%) and dry-salting/mash (Salt_g = VegWeight_g * TargetSalinity%) plus equilibrium dilution corrections; kombucha 1F/2F tea-sugar-starter ratio scaler; food-safety pH threshold monitor (<4.6 safe acidification, <4.2 shelf-stable); and adaptive WorkManager burp-interval decay scheduler (frequent days 1-5, tapering days 6-21).

## 4. Two-Tier Commercial Value & Monetization (Google Play Billing Library v8)

### Generous Free Tier (100% Offline-Capable, Zero Forced Login, Zero Ads)
- 100% offline ad-free brine salinity % (submersion & dry-mash) and kombucha batch ratio calculator
- Active ferment jar tracker with reliable local WorkManager burp reminders and pH safety curve chart
- Preset salinity library for kimchi, sauerkraut, lacto-hot sauce, pickles, and tepache
- QR/text batch label and CSV fermentation log export

### High-Converting Paid Pro Tier (`com.android.billingclient:billing-ktx:8.0.0`)
- **Play Billing Product IDs & Pricing:**
  - Monthly Subscription (`brinevault_pro_monthly`): `$3.99/mo`
  - Annual Subscription (`brinevault_pro_yearly`): `$24.99/yr` *(highlighted best-value plan)*
  - Lifetime One-Time Unlock (`brinevault_pro_lifetime`): `$49.99`
- **Pro Features:**
- AI surface-film & recipe-ratio photo assistant via Firebase AI Logic (gemini-2.5-flash)
- Multi-device cellar/pantry ferment vault sync via Firebase Auth and Cloud Firestore
- Printable jar-label & batch safety PDF sheet with pH curve and ingredient percentages
- Unlimited archived batch history, seasonal ambient-temp fermentation analytics, and strain/chili comparison matrix
- **Firebase AI Logic (`com.google.firebase:firebase-ai` -> `gemini-2.5-flash`):**
  Jar-surface & kahm-vs-mold photo checker via gemini-2.5-flash (with explicit non-medical/conservative discard-when-in-doubt safety disclaimers) plus pH-strip color reference assist from Photo Picker images.
  *(Must support deterministic offline/CI preview fallback when `google-services.json` is absent in untrusted PR CI or device is offline, and live `Firebase.ai.generativeModel("gemini-2.5-flash")` when `google-services.json` is present!)*
- **Multi-Device Cloud Sync (Identity Platform Tenant + Named Firestore DB):**
  - Tenant-scoped `FirebaseAuth`: `FirebaseAuth.getInstance().apply { tenantId = BuildConfig.FIREBASE_TENANT_ID }` + Google Credential Manager sign-in (strictly optional in Settings/Sync — never block cold start!).
  - Named `FirebaseFirestore`: `FirebaseFirestore.getInstance(FirebaseApp.getInstance(), BuildConfig.FIRESTORE_DATABASE_ID)` syncing owner-scoped collections (`ferment_jars`, `brine_formulas`, `ph_check_logs`) under `/users/{uid}/records/<collection>/items/{docId}`, `/users/{uid}/backups/{docId}`, `/users/{uid}/preferences/{docId}`, and `/users/{uid}/ai_history/{docId}`.

## 5. Required Skills for This App's Dedicated Builder Chat
- `android-design-craft`
- `ui-ux-craft`
- `firebase-ai-logic-basics`
- `firebase-auth-basics`
- `firestore-rules-author`
- `backend-resilience`
- `android-qa-testing`
- `android-release-aso`

## 6. Mandatory Maestro KVM E2E Flows
- `.maestro/01-brine-salinity-and-jar-creation.yaml`
- `.maestro/02-burp-reminder-and-ph-safety-log.yaml`
- `.maestro/03-pro-jar-photo-ai-and-vault-sync.yaml`
