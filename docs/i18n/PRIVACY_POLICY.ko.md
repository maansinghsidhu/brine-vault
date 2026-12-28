# BrineVault 개인정보 처리방침

시행일: 2026년 12월 28일  
개발자: Northfield Software LTD (`support@northfieldsoftware.co.uk`)

## 1. 로컬 우선 저장소
BrineVault는 Android Room 및 DataStore를 사용하여 발효 용기, 염도 공식, 가스 배출 로그, pH 측정값을 기기에 로컬로 저장합니다. 계정 생성 없이 모든 계산기, 용기 추적, 가스 배출 알림, CSV/JSON 내보내기 및 홈 화면 위젯을 완전 오프라인으로 사용할 수 있습니다.

## 2. 선택적 클라우드 동기화 및 AI 표면 검사 (Pro)
- **선택적 Google 로그인 및 Firestore Vault 동기화:** Vault 설정에서 로그인을 선택한 경우에만 용기 기록, 공식, pH 로그 및 환경 설정이 Google Cloud Firestore의 사용자 고유 ID (`users/{uid}/...`) 아래에 동기화됩니다.
- **선택적 사진 AI 검사 (Firebase AI Logic):** AI 검사에서 사진을 활성화하여 선택한 경우에만 이미지가 Firebase AI Logic을 통해 Google Gemini로 전송되어 정보 제공용 산막효모 vs 곰팡이 또는 pH 시험지 시각적 평가를 제공합니다. 사진은 제3자 광고 목적으로 판매되거나 사용되지 않습니다.

## 3. 권한 및 결제
- `POST_NOTIFICATIONS`: 로컬 적응형 용기 가스 배출 리마인더 전용으로 사용됩니다.
- **Google Play Billing:** 구독 및 평생 소장 구매는 Google Play에서 직접 처리하며, BrineVault는 결제 카드 정보를 절대 저장하지 않습니다.

## 4. 데이터 삭제 및 연락처
언제든지 로컬에서 용기를 삭제하거나, 로그아웃하거나, `support@northfieldsoftware.co.uk`으로 이메일을 보내 클라우드 계정 삭제를 요청할 수 있습니다.
