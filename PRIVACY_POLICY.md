# BrineVault Privacy Policy

Effective Date: December 28, 2026  
Developer: Northfield Software LTD (`support@northfieldsoftware.co.uk`)

## 1. Local-First Storage
BrineVault stores your fermentation jars, brine salinity formulas, burp logs, and pH readings locally on your device using Android Room and DataStore. You can use all core calculators, jar tracking, burp reminders, CSV/JSON export, and the home screen widget completely offline with zero account required.

## 2. Optional Cloud Sync & AI Surface Check (Pro)
- **Optional Google Sign-In & Firestore Vault Sync:** Only if you choose to sign in inside Vault Settings, your jar records, formulas, pH logs, and preferences are synced under your tenant-scoped user ID (`users/{uid}/...`) in Google Cloud Firestore.
- **Optional Photo AI Check (Firebase AI Logic):** Only when you actively pick a photo in AI Check, the image is sent to Google Gemini via Firebase AI Logic to provide an informational kahm-vs-mold or pH-strip visual assessment. Photos are not sold or used for third-party advertising.

## 3. Permissions & Billing
- `POST_NOTIFICATIONS`: Used solely for local adaptive jar-burp reminders.
- **Google Play Billing:** Subscriptions and lifetime unlocks are processed directly by Google Play; BrineVault never stores payment card details.

## 4. Data Deletion & Contact
You can delete any jar locally, sign out at any time, or request cloud account deletion by emailing `support@northfieldsoftware.co.uk`.
