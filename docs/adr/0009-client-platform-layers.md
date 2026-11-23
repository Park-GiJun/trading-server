# ADR-0009. 클라이언트는 `client/` 하나의 빌드에서 계약 · 공통 · 어댑터 · 플랫폼 앱 계층으로 나눈다

- 상태: Accepted · 2026-11-23
- 관련: [ADR-0008](0008-console-frontend-kmp-compose-html.md) (스택 · 화면 · 배포는 그대로, 위치와 소스 구조를 이 ADR 이 대체한다), [F001 §3 · §6 · §7](../design/F001-core-trading-loop.md)

## 맥락
- 콘솔은 `frontend/` 의 KMP 모듈 하나였다. `commonMain` 에 모델 · 규칙 · 더미 거래소가, `jsMain` 에 화면과 브라우저 API 가 섞여 있었다.
- 웹 말고 Android 앱이나 Windows 데스크톱 앱이 더해질 수 있다. `frontend` 라는 이름은 그때 맞지 않고, 모듈 하나에서는 웹 전용 코드가 공통 코드에 새어 들어와도 빌드가 막지 않는다.
- 서버 계약(API 경로 · 헤더 · 에러코드 · enum 이름)이 화면 코드 곳곳에 문자열로 흩어져 있었다 (`"INVALID_ORDER"`, `"INSUFFICIENT_CASH"`, `localStorage` 키).
- 세션 · 관심 종목 · 최근 본 종목 · 테마 · 더미 상태 저장은 규칙은 플랫폼과 무관한데 `localStorage` 를 직접 불러 웹에만 있었다.

## 결정
- **위치는 `client/` 다.** 루트 Gradle 빌드에 넣지 않는 독립 빌드이고(자기 `settings.gradle.kts` · wrapper · `gradle/libs.versions.toml`), 그 안에 모듈을 둔다. 의존 방향은 아래로만 흐른다.

| 모듈 | 패키지 | 담는 것 | 의존 | 타깃 |
|---|---|---|---|---|
| `contract` | `com.gijun.trading.client.contract` | 서버와의 약속을 옮긴 상수: API 경로 · 쿼리 이름(F001 §6), 헤더, 에러코드(F001 §6), 와이어 enum(`Side` · `OrderType` · `OrderStatus` · `HoldRejectReason`, F001 §3 · §5.3 · §7) | 없음 | js · jvm |
| `core` | `com.gijun.trading.client.core` | 모델, 주문 규칙, 포맷, 라우트, 화면 문구(enum 라벨 · 에러 문구), `TradingApi` 포트와 `ApiException`, 플랫폼 포트(`KeyValueStore` · `EpochClock`), 그 위의 공통 상태(`SessionStore` · `SymbolListStore` · `ThemeStore`), 불러오기 상태 `Load` | `contract`, coroutines, serialization | js · jvm |
| `demo` | `com.gijun.trading.client.demo` | `TradingApi` 의 더미 구현: `DemoExchange` · `DemoListings` · `DemoSnapshot` · `DemoTradingApi`, 시세 틱 · 저장을 묶은 `DemoRuntime` | `core` | js · jvm |
| `web` | `com.gijun.trading.client.web` | 브라우저 앱: Compose HTML 화면, 디자인 시스템 부품, 브라우저 어댑터(`localStorage` · history · `prefers-color-scheme`), 정적 자원, `nginx.conf` | `core`, `demo`, Compose | js |

- **`contract` 의 값은 서버 문서와 같은 이름 · 같은 철자다.** 문서에 없는 값은 넣지 않는다. 계약이 바뀌면 F001 을 먼저 고치고 이 모듈을 따라 바꾼다. 백엔드의 `libs/contracts` 는 JVM 전용(Jackson)이라 공유하지 않고, 같은 값을 클라이언트 쪽에서 다시 적는다.
- **라벨 · 문구는 `contract` 에 두지 않는다.** 와이어 enum 은 이름만 갖고, 한국어 라벨과 에러 · 거절 문구는 `core` 의 `text` 가 확장 속성으로 붙인다. 플랫폼마다 같은 문구를 쓴다.
- **공통 모듈은 `jvm()` 타깃도 함께 빌드한다.** 브라우저 API(`kotlinx.browser`, `kotlin.js.Date`)가 공통 코드에 들어오면 jvm 컴파일이 깨진다. jvm 타깃은 데스크톱 앱이 들어올 자리이기도 하다. Android 타깃(AGP)은 앱을 만들 때 더한다.
- **플랫폼이 주는 것은 포트로 받는다.** 키-값 저장은 `KeyValueStore`, 현재 시각은 `EpochClock` 이다. 웹은 `localStorage` · `Date.now()` 로 구현한다. 저장 키는 `core` 의 `StorageKeys` 한 곳에 둔다.
- **공통 상태는 `StateFlow` 로 낸다.** 웹은 `Dispatchers.Unconfined` 로 구독해 Compose 상태로 옮겨 읽는다(값을 바꾼 그 자리에서 화면 상태도 바뀐다). Android · 데스크톱 Compose 는 같은 흐름을 `collectAsState` 로 읽는다.
- **오류 처리는 공통이다.** `TradingApi` 구현은 실패를 `ApiException(code, message)` 로 던진다. `code` 는 서버의 `error.code` 문자열이고 `ApiErrorCode.of(code)` 로 아는 코드를 고른다. 화면은 `Load` 를 받고 문구는 `core` 의 `ErrorText` 가 정한다.
- **배포 이미지 이름과 컨테이너는 그대로다** (`trading-console`). 빌드 컨텍스트는 `client/`, 결과물은 `client/web/build/dist/js/productionExecutable` 이다.

## 대안
- **백엔드 `libs/contracts` 를 KMP 로 바꿔 클라이언트와 공유한다**: 값이 한 곳에 모이지만 백엔드 모듈이 KMP 플러그인 · Jackson 분리를 떠안고, 루트 빌드와 독립 빌드를 잇는 복합 빌드가 필요하다. 지금 클라이언트가 쓰는 계약은 HTTP 경로와 enum 이름 정도라 다시 적는 비용이 작다.
- **`frontend/` 모듈 하나를 유지하고 패키지로만 나눈다**: 파일은 덜 옮기지만 방향을 빌드가 막지 못한다.
- **Compose Multiplatform 으로 화면까지 공유한다**: ADR-0008 의 이유(브라우저 캔버스, 한글 IME, 디자인 시스템 CSS)가 그대로라 화면은 플랫폼마다 따로 둔다. 공유는 화면 아래 계층까지다.

## 결과
- 새 플랫폼 앱은 `client/<platform>` 모듈로 더하고 `core` · `demo`(나중에 HTTP 구현)를 쓴다. 화면만 새로 만든다.
- 계약 값이 서버(Kotlin `libs/contracts` · F001)와 클라이언트(`client/contract`) 두 곳에 있다. F001 이 정본이고, 바꿀 때 둘 다 고친다.
- 원장 종류(`account_event.event_type`)는 F001 에 `GRANT` 만 정해져 있다. 클라이언트의 `LedgerType`(`GRANT` · `BUY` · `SELL`)은 더미의 화면 모델이라 `core` 에 두고, 서버가 값을 정하면 `contract` 로 옮긴다.
- 공통 모듈의 테스트는 `jsNodeTest` 와 `jvmTest` 둘 다로 돈다 (`./gradlew allTests`).
