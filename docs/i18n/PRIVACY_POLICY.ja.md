# BrineVault プライバシーポリシー

発効日: 2026年12月28日  
開発者: Northfield Software LTD (`support@northfieldsoftware.co.uk`)

## 1. ローカルファーストストレージ
BrineVault は、Android Room と DataStore を使用して、発酵ジャー、塩分計算式、げっぷログ、pH測定値をデバイス上にローカル保存します。アカウント作成なしで、すべての計算機、ジャートラッキング、げっぷリマインダー、CSV/JSONエクスポート、ホーム画面ウィジェットを完全にオフラインでご利用いただけます。

## 2. オプションのクラウド同期 & AI表面チェック (Pro)
- **オプショナルなGoogleサインイン & Firestore Vault同期:** Vault設定内でサインインを選択した場合にのみ、ジャーの記録、計算式、pHログ、環境設定が、Google Cloud Firestore内のユーザー固有ID (`users/{uid}/...`) のもとで同期されます。
- **オプショナルな写真AIチェック (Firebase AI Logic):** AIチェックで写真を選択した場合にのみ、画像がFirebase AI Logicを介してGoogle Geminiに送信され、産膜酵母とカビ、またはpH試験紙の視覚的評価が提供されます。写真は第三者への広告目的での販売や利用はされません。

## 3. 権限と課金
- `POST_NOTIFICATIONS`: ローカルでの適応型ジャーげっぷリマインダー専用に使用されます。
- **Google Play Billing:** サブスクリプションおよび買い切り版の購入は Google Play が直接処理するため、BrineVault が決済カード情報を保存することはありません。

## 4. データの削除と連絡先
いつでもローカルのジャーを削除したり、サインアウトしたり、`support@northfieldsoftware.co.uk` にメールを送信してクラウドアカウントの削除を依頼することができます。
