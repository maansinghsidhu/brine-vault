# BrineVault — Laboratório de Fermentação, Kimchi e Kombucha

O **BrineVault** (`com.northfield.brinevault`) é um aplicativo Android offline de fermentação, agendador adaptativo de respiro de CO2 e registro de segurança alimentar `< 4.6 pH` criado com Kotlin, Jetpack Compose, Material 3, Room, WorkManager e Jetpack Glance.

## Principais Recursos
- **Mecanismo de Salinidade Preciso:** Salmoura por imersão `(Vegetais + Água) * %`, salga seca / massa `Vegetais * %`, correção de diluição de equilíbrio e dimensionamento de proporções de chá, açúcar e chá-mãe para Kombucha 1F/2F.
- **Tela Interativa de Curva de Preenchimento e Acidificação de pH:** Arraste pelos dias de fermentação para inspecionar o limite de acidificação `< 4.6 pH`, a zona estável `< 4.2 pH` e a redução diária da atividade de CO2.
- **Agendador Adaptativo de Respiro e Widget Jetpack Glance:** Os lembretes do WorkManager reduzem-se naturalmente dos dias 1–5 aos dias 6–21+, com botões de ação **Respiro Feito** nas notificações e widget na tela inicial.
- **BrineVault Pro (Google Play Billing v8):** Assinatura Pro opcional (`$3.99/mês`, `$24.99/ano`, `$49.99` vitalício) que desbloqueia inspeção de superfície (kahm vs mofo) e fitas de pH com Gemini 2.5 Flash, sincronização Firestore Cloud Vault e planilhas de segurança PDF imprimíveis.

## Compilar a Partir do Código-Fonte
```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

## Política de Privacidade
Consulte [PRIVACY_POLICY.pt-BR.md](PRIVACY_POLICY.pt-BR.md) ou acesse https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#brine-vault.
