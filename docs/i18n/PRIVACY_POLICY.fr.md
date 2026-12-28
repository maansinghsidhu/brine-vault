# Politique de Confidentialité de BrineVault

Date d'entrée en vigueur : 28 décembre 2026  
Développeur : Northfield Software LTD (`support@northfieldsoftware.co.uk`)

## 1. Stockage Local
BrineVault stocke vos bocaux de fermentation, vos formules de salinité, vos journaux de dégagement et vos lectures de pH localement sur votre appareil à l'aide d'Android Room et DataStore. Vous pouvez utiliser tous les calculateurs, le suivi des bocaux, les rappels de rot, l'export CSV/JSON et le widget d'écran d'accueil entièrement hors ligne et sans compte requis.

## 2. Synchronisation Cloud Optionnelle et Contrôle IA de Surface (Pro)
- **Connexion Google optionnelle et synchronisation Firestore :** Uniquement si vous choisissez de vous connecter dans les paramètres du Coffre, vos enregistrements de bocaux, formules, journaux de pH et préférences sont synchronisés sous votre ID utilisateur sur Google Cloud Firestore.
- **Contrôle photo par IA optionnel (Firebase AI Logic) :** Uniquement lorsque vous sélectionnez activement une photo dans le Contrôle IA, l'image est envoyée à Google Gemini via Firebase AI Logic pour fournir une évaluation visuelle informative sur le voile de kahm vs moisissure ou les bandelettes pH. Les photos ne sont ni vendues ni utilisées pour la publicité tierce.

## 3. Autorisations et Facturation
- `POST_NOTIFICATIONS` : Utilisé exclusivement pour les rappels locaux adaptatifs de dégagement de gaz des bocaux.
- **Google Play Billing :** Les abonnements et déblocages à vie sont traités directement par Google Play ; BrineVault ne stocke jamais les détails de cartes bancaires.

## 4. Suppression des Données et Contact
Vous pouvez supprimer n'importe quel bocal localement, vous déconnecter à tout moment ou demander la suppression de votre compte cloud en envoyant un e-mail à `support@northfieldsoftware.co.uk`.
