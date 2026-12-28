# Política de Privacidade do BrineVault

Data de Vigência: 28 de dezembro de 2026  
Desenvolvedor: Northfield Software LTD (`support@northfieldsoftware.co.uk`)

## 1. Armazenamento Local
O BrineVault armazena seus potes de fermentação, fórmulas de salinidade, registros de respiro e leituras de pH localmente no seu dispositivo usando Android Room e DataStore. Você pode usar todos os calculadores principais, controle de potes, lembretes de respiro, exportação CSV/JSON e o widget da tela inicial totalmente offline e sem necessidade de conta.

## 2. Sincronização em Nuvem Opcional e Verificação de Superfície por IA (Pro)
- **Login opcional com Google e sincronização Firestore:** Apenas se você optar por entrar nas configurações do Cofre, seus registros de potes, fórmulas, registros de pH e preferências serão sincronizados sob o seu ID de usuário no Google Cloud Firestore.
- **Verificação de fotos por IA opcional (Firebase AI Logic):** Apenas quando você seleciona ativamente uma foto na Verificação de IA, a imagem é enviada ao Google Gemini via Firebase AI Logic para fornecer uma avaliação visual informativa sobre levedura kahm vs mofo ou fitas de pH. As fotos não são vendidas ou usadas para publicidade de terceiros.

## 3. Permissões e Faturamento
- `POST_NOTIFICATIONS`: Utilizada exclusivamente para lembretes locais adaptativos de respiro de potes.
- **Google Play Billing:** Assinaturas e desbloqueios vitalícios são processados diretamente pelo Google Play; o BrineVault nunca armazena dados de cartões de pagamento.

## 4. Exclusão de Dados e Contato
Você pode excluir qualquer pote localmente, sair da conta a qualquer momento ou solicitar a exclusão de sua conta na nuvem enviando um e-mail para `support@northfieldsoftware.co.uk`.
