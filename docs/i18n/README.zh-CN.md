# BrineVault — 乳酸发酵、泡菜与红茶菌盐水实验室

**BrineVault** (`com.northfield.brinevault`) 是一款离线优先的 Android 发酵计算器、自适应 CO2 排气调度器以及 `< 4.6 pH` 食品安全日志应用，采用 Kotlin、Jetpack Compose、Material 3、Room、WorkManager 和 Jetpack Glance 构建。

## 核心功能
- **重量精准的盐度引擎：** 浸没式盐水 `(蔬果 + 水) * %`、干盐/腌制捣碎 `蔬果 * %`、平衡稀释修正以及红茶菌 1F/2F 茶-糖-母茶比例缩放。
- **互动式发酵罐装填与 pH 酸化曲线画布：** 拖动跨越发酵天数，以检查 `< 4.6 pH` 安全阈值、`< 4.2 pH` 货架稳定区以及每日 CO2 活性递减。
- **自适应排气调度器与 Jetpack Glance 小组件：** WorkManager 提醒从第 1-5 天到第 6-21+ 天自然递减，带有操作性**排气完成**通知按钮和桌面 Glance 小组件。
- **BrineVault Pro (Google Play Billing v8)：** 可选的 Pro 会员资格（包月 ¥28/月、包年 ¥168/年、永久买断 ¥348），解锁 Gemini 2.5 Flash 发酵罐表面（产膜酵母 vs 霉菌）及 pH 试纸照片检查、多设备 Firebase Cloud Vault 云同步和可打印的 PDF 安全表。

## 从源码构建
```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

## 隐私政策
阅读 [PRIVACY_POLICY.zh-CN.md](PRIVACY_POLICY.zh-CN.md) 或访问 https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#brine-vault。
