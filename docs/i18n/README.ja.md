# BrineVault — 乳酸発酵・キムチ・コンブチャ 塩分ラボ

**BrineVault** (`com.northfield.brinevault`) は、Kotlin、Jetpack Compose、Material 3、Room、WorkManager、Jetpack Glance を使用して構築された、オフラインファーストの発酵カリキュレーター、適応型CO2げっぷスケジューラー、および `< 4.6 pH` 食品安全性ログアプリです。

## 主な機能
- **重量ベースの塩分計算エンジン:** 浸漬塩水 `(野菜 + 水) * %`、ドライソルト・マッシュ `野菜 * %`、希釈補正、コンブチャ 1F/2F 比率スケーリングに対応。
- **インタラクティブなジャー充填 & pH酸性化曲線キャンバス:** 発酵日数をスクラブして、`< 4.6 pH` 安全基準、`< 4.2 pH` 常温保存ゾーン、CO2の減少を確認。
- **適応型げっぷスケジューラー & Jetpack Glance ウィジェット:** 1日目〜5日から6日目〜21日目以降へと自動調整されるWorkManager通知、アクション付き**げっぷ完了**通知、ホーム画面ウィジェット。
- **BrineVault Pro (Google Play Billing v8):** Gemini 2.5 Flash ジャー表面（産膜酵母 vs カビ）およびpH試験紙写真チェック、マルチデバイス Firebase Cloud Vault 同期、および印刷可能なPDF安全シートを解除するオプションのProメンバーシップ（月額¥580、年額¥3,600、買い切り¥7,400）。

## ソースコードからビルド
```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

## プライバシーポリシー
[PRIVACY_POLICY.ja.md](PRIVACY_POLICY.ja.md) を読むか、https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#brine-vault をご覧ください。
