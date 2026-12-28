# BrineVault — 락토 발효, 김치 및 콤부차 염도 연구소

**BrineVault** (`com.northfield.brinevault`)는 Kotlin, Jetpack Compose, Material 3, Room, WorkManager 및 Jetpack Glance로 빌드된 오프라인 우선 Android 발효 계산기, 적응형 CO2 가스 배출 스케줄러, `< 4.6 pH` 식품 안전 로그 앱입니다.

## 핵심 기능
- **중량 정확한 염도 엔진:** 침전식 소금물 `(채소 + 물) * %`, 건식 소금 / 매시 `채소 * %`, 평형 희석 보정, 콤부차 1F/2F 차-설탕-스타터 비율 스케일링.
- **인터랙티브 용기 채우기 & pH 산성화 곡선 캔버스:** 발효 일수를 스크롤하여 `< 4.6 pH` 안전 임계값, `< 4.2 pH` 상온 보관 가능 구간, 일일 CO2 활성도 감소 추이를 확인.
- **적응형 가스 배출 스케줄러 & Jetpack Glance 위젯:** 1일~5일부터 6일~21일 이후로 자연스럽게 테이퍼링되는 WorkManager 리마인더, 실행 가능한 **배출 완료** 알림 버튼 및 홈 화면 Glance 위젯.
- **BrineVault Pro (Google Play Billing v8):** Gemini 2.5 Flash 용기 표면(산막효모 vs 곰팡이) 및 pH 시험지 사진 검사, 멀티 디바이스 Firebase Cloud Vault 동기화, 인쇄 가능한 PDF 안전 시트를 잠금 해제하는 선택적 Pro 멤버십 (월간 ₩4,900, 연간 ₩32,000, 평생 ₩65,000).

## 소스코드 빌드
```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

## 개인정보 처리방침
[PRIVACY_POLICY.ko.md](PRIVACY_POLICY.ko.md)를 읽거나 https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#brine-vault를 방문하세요.
