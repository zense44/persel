# 📦 택배함 (Parcel Box)

문자(SMS)로 오는 택배 알림을 자동으로 읽어 한곳에 모아 주고, **배송 완료 다음 날 00:00 이후 자동으로 정리**해 주는 진우님 전용 독립 Android 앱입니다.

- **앱 이름**: 택배함
- **applicationId**: `com.parcelbox.app`
- **버전**: `1.0.0` (versionCode 1)
- **저장소**: `zense44/persel`
- **빌드 도구**: AGP `8.13.2` · Kotlin `2.2.21` · Compose BOM `2025.12.01` · compileSdk/targetSdk `36` · minSdk `26` · Room `2.8.5` · WorkManager `2.12.0`
- **런타임**: Android 8.0(API 26) 이상

> 메모 글래스(`memo-glass-android`) · 지하철 글래스(`subway-glass-android`)와는 분리된 독립 APK 프로젝트입니다.

---

## ✨ 기능

| # | 기능 | 설명 |
|---|------|------|
| 1 | **프리미엄 다크 UI** | 배경 `#0A0A0C`, 보더리스 카드 `#141418` / `#1C1C22`, 헤어라인 `rgba(255,255,255,0.06)`, 아이스 블루 `#7DD3FC`, 라운드 20~24dp, 직접 그린 벡터 아이콘(`ui/ParcelIcons.kt`), 하단 3탭 `배송중 · 완료됨 · 설정`. |
| 2 | **여러 택배사 통합 조회** | CJ대한통운 · 한진택배 · 롯데택배 · 로젠택배 · 우체국택배 · CU편의점택배 · GS25편의점택배 · 경동택배 · 대신택배 · DHL · FedEx · UPS · 해외직구(관세청 유니패스) 13곳(`core/CarrierCatalog.kt`). |
| 3 | **택배 카드** | 택배사 배지 · 품목명 · 운송장번호(원터치 복사) · 상태(`등록됨/집하/이동중/배달출발/배송완료/통관중`) · 최근 이벤트 시각 · `상세 조회` · `배송 완료` · 해외직구 `유니패스 통관 조회`. |
| 4 | **상세 조회** | 내장 WebView 로 택배사 공식 조회 페이지를 열고(막히면 기본 브라우저 버튼), 스마트택배(SweetTracker) API 키를 입력하면 **실시간 JSON 조회**로 상태를 갱신. 해외직구는 유니패스 통관 조회. |
| 5 | **수동 추가 (`+` FAB)** | 운송장번호 붙여넣기 → 택배사 자동 추정(1Z·EMS·롯데 2144/2145·우체국 13자리), 택배사 선택, 품목명, 해외직구 화물관리번호(선택), **문자 원문 붙여넣기 자동 파싱**. |
| 6 | **문자 자동 등록** | `SmsReceiver`(RECEIVE_SMS) 가 택배 문자를 받으면 `ParcelSmsParser` 가 택배사·운송장번호(10~14자리, 하이픈 제거)·품목명·상태를 추출해 등록. 멀티파트 문자도 합쳐서 처리. |
| 7 | **문자 정밀 파서** | CJ·한진·롯데·로젠·우체국·CU/GS25·경동·대신·DHL/FedEx/UPS·쿠팡·알리/테무·관세청 유니패스 문자 대응. 인증번호(OTP)·광고(수신거부/광고 표기)·카드/은행 문자·휴대폰/대표번호 오탐 차단. |
| 8 | **지난 문자 스캔** | `READ_SMS` 로 최근 30일 문자를 훑어 택배 문자를 일괄 등록하고, 같은 운송장번호는 자동으로 병합(상태 역행 방지, 완료 시각 보존). |
| 9 | **알림 접근(선택)** | `NotificationListenerService` 로 카카오톡 알림톡의 택배 알림도 자동 인식(직접 켰을 때만). |
| 10 | **앱 내 권한 관리** | 홈 상단 권한 배지 + `권한 관리` 화면: 문자 수신 · 문자 읽기 · 알림(Android 13+ POST_NOTIFICATIONS) · 알림 접근(선택) 일괄/개별 허용, 영구 거부 시 앱 설정 딥링크, **Android 13+ "제한된 설정 허용" 안내 카드**. |
| 11 | **배송 완료 다음 날 자동 삭제** | `AutoCleanupPolicy`(Asia/Seoul 기준 완료일 다음 날 00:00 이후) + `AutoCleanupWorker`(WorkManager 6시간 주기, 첫 실행은 다음 자정) + 앱 실행 시 즉시 정리 + 완료 카드 `삭제 예정: 내일 삭제 / D-0` 배지 + `지금 바로 정리` 버튼 + 자동 삭제 ON/OFF(기본 ON). |
| 12 | **설정 탭** | 문자 자동 등록 ON/OFF · 자동 삭제 ON/OFF · 스마트택배 API 키(마스킹 저장) · 최근 30일 다시 스캔 · 권한 관리 · 완료 항목 전체 삭제(두 번 탭 확인). |

---

## 📁 프로젝트 구조

```
parcel-box-android/
├── build.gradle.kts / settings.gradle.kts / gradle.properties
├── gradlew / gradlew.bat / gradle/wrapper/        # Gradle 8.13 래퍼
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml                # SMS receiver · NotificationListener · 권한
│       │   ├── res/                               # 테마 · 색 · 문자열 · 런처/알림 아이콘
│       │   └── java/com/parcelbox/app/
│       │       ├── ParcelBoxApp.kt                # 수동 DI (AppContainer)
│       │       ├── MainActivity.kt
│       │       ├── core/                          # CarrierCatalog · ParcelSmsParser · AutoCleanupPolicy · ParcelMerger
│       │       ├── data/                          # Room Entity/DAO/DB · Repository · 설정 · 모델
│       │       ├── api/                           # SweetTrackerClient · SweetTrackerParser
│       │       ├── sms/                           # SmsReceiver · RecentSmsScanner · ParcelNotificationListener
│       │       ├── notification/                  # ParcelNotifier (자동 등록 알림)
│       │       ├── work/                          # AutoCleanupWorker · CleanupScheduler
│       │       ├── permissions/                   # PermissionsManager
│       │       ├── ui/                            # MainScreen · 3탭 · 카드 · 추가 시트 · 상세/웹뷰/권한 오버레이 · ViewModel · Icons
│       │       ├── ui/theme/Theme.kt
│       │       └── util/                          # MiniJson · Secrets · Formatters · Clipboard
│       └── test/java/com/parcelbox/app/
│           ├── core/ParcelSmsParserTest.kt        # 31 tests
│           ├── core/AutoCleanupPolicyTest.kt      # 14 tests
│           ├── core/CarrierCatalogTest.kt         # 15 tests
│           ├── core/ParcelMergerTest.kt           # 8 tests
│           └── api/SweetTrackerParserTest.kt      # 6 tests
```

---

## 🔧 빌드 · 테스트

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

GitHub Actions 워크플로(`.github/workflows/build-apk.yml`)는 Pickle GitHub App 에 `workflows` 권한이 없어 저장소에 자동 push 하지 않았습니다.
GitHub 웹에서 **Add file → Create new file** 로 `.github/workflows/build-apk.yml` 을 만든 뒤 아래 내용을 붙여넣으면 `push` 때마다 테스트 + Debug APK 가 빌드됩니다.

```yaml
name: Build Debug APK

on:
  push:
  workflow_dispatch:

permissions:
  contents: read

jobs:
  build:
    runs-on: ubuntu-latest

    steps:
      - name: Checkout
        uses: actions/checkout@v4

      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '17'

      - name: Set up Android SDK
        uses: android-actions/setup-android@v4

      - name: Install Android SDK packages
        run: |
          sdkmanager --install "platforms;android-36" "build-tools;36.0.0" "build-tools;35.0.0" "platform-tools"
          yes | sdkmanager --licenses > /dev/null || true

      - name: Set up Gradle
        uses: gradle/actions/setup-gradle@v4

      - name: Make gradlew executable
        run: chmod +x ./gradlew

      - name: Run unit tests and build debug APK
        run: ./gradlew :app:testDebugUnitTest :app:assembleDebug --stacktrace --no-daemon

      - name: Upload debug APK artifact
        uses: actions/upload-artifact@v4
        with:
          name: parcel-box-debug-apk
          path: app/build/outputs/apk/debug/*.apk
          if-no-files-found: error
          retention-days: 30
```

---

## 🔐 권한

| 권한 | 용도 | 필수 |
|------|------|------|
| `RECEIVE_SMS` | 택배 문자가 오면 자동 등록 | 자동 등록 사용 시 |
| `READ_SMS` | 최근 30일 택배 문자 일괄 스캔 | 스캔 사용 시 |
| `POST_NOTIFICATIONS` | 새 택배 자동 등록 알림 (Android 13+) | 선택 |
| 알림 접근(NotificationListenerService) | 카카오톡 알림톡 택배 알림 자동 인식 | 선택 |
| `INTERNET` | 택배사 공식 조회 WebView · 스마트택배 API | 조회 사용 시 |

- API 키는 `SharedPreferences` 에만 저장하고 화면에는 `••••1234` 로 마스킹합니다.
- Android 13+ 에서 직접 설치한 APK 는 '알림 접근'이 **제한된 설정**에 막힐 수 있어, 권한 관리 화면에 `앱 정보 → ⋮ → 제한된 설정 허용` 안내 카드를 넣었습니다.

---

## 🧪 단위 테스트 (JVM · 외부 의존 없음)

- `ParcelSmsParserTest` — 택배사별 실제 한국 문자, 하이픈/공백 변형, 광고·OTP·카드/은행·휴대폰 번호 오탐 차단, 배송완료/배달출발/집하/통관/등록/이동중 상태 감지, 쿠팡·알리·테무·유니패스.
- `AutoCleanupPolicyTest` — 같은 날 유지, 자정 직전/직후, 다음 날 삭제, 자동 삭제 OFF 유지, 미완료 유지, deliveredAt 없음 유지, Asia/Seoul 타임존 검증, 배지 문구.
- `CarrierCatalogTest` — 13개 택배사 카탈로그, 키워드 판별(짧은 ASCII 단어 경계), 운송장 형식 추론, 번호 정규화, 공식 조회 URL 치환·인코딩, 유효성 검사, 스마트택배 코드.
- `ParcelMergerTest` — 중복 운송장 병합(역행 방지, deliveredAt 기록, 품목명/택배사 보완).
- `SweetTrackerParserTest` — 스마트택배 JSON 응답 파싱·오류 메시지·상태 매핑.
