# BrineVault 隐私政策

生效日期：2026 年 12 月 28 日  
开发者：Northfield Software LTD (`support@northfieldsoftware.co.uk`)

## 1. 本地优先存储
BrineVault 使用 Android Room 和 DataStore 在您的设备本地存储发酵罐、盐度公式、排气日志和 pH 读数。您可以完全离线使用所有核心计算器、发酵罐追踪、排气提醒、CSV/JSON 导出和桌面小组件，无需任何账号。

## 2. 可选云端同步与 AI 表面检查 (Pro)
- **可选 Google 登录与 Firestore 地窖同步：** 只有当您选择在地窖设置中登录时，您的发酵罐记录、公式、pH 日志和偏好设置才会同步到 Google Cloud Firestore 中您的租户专属用户 ID (`users/{uid}/...`) 下。
- **可选照片 AI 检查（Firebase AI Logic）：** 只有当您在 AI 检查中主动选择照片时，图像才会通过 Firebase AI Logic 发送给 Google Gemini，以提供供参考的产膜酵母与霉菌或 pH 试纸视觉评估。照片不会被出售或用于第三方广告。

## 3. 权限与计费
- `POST_NOTIFICATIONS`：专用于本地自适应发酵罐排气提醒。
- **Google Play 计费：** 订阅和永久买断均由 Google Play 直接处理；BrineVault 绝不存储支付卡号信息。

## 4. 数据删除与联系方式
您可以随时在本地删除任何发酵罐、退出登录，或通过发送电子邮件至 `support@northfieldsoftware.co.uk` 请求删除云端账号。
