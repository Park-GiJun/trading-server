# trading-client

모의 거래 클라이언트. Kotlin Multiplatform 이고 루트 Gradle 빌드와 따로 도는 독립 빌드다 ([ADR-0008](../docs/adr/0008-console-frontend-kmp-compose-html.md) · [ADR-0009](../docs/adr/0009-client-platform-layers.md)).
지금 앱은 웹 콘솔(`web`) 하나이고 백엔드에 붙지 않는다. 더미 거래소가 시세 · 호가 · 주문 · 체결 · 정산을 흉내 낸다.

## 실행

`client/` 에서 돌린다. `JAVA_HOME` 이 잡혀 있어야 한다.

```
./gradlew :web:jsBrowserDevelopmentRun --continuous   # http://localhost:19530
./gradlew allTests                                    # contract · core · demo 의 jvmTest + jsNodeTest
./gradlew :web:jsBrowserDistribution                  # web/build/dist/js/productionExecutable
```

## 모듈

의존은 위에서 아래로만 흐른다. `web` → `demo` → `core` → `contract`.

| 모듈 | 타깃 | 담는 것 |
|---|---|---|
| `contract` | js · jvm | 서버 계약을 옮긴 상수. API 경로 · 쿼리 · 헤더(`ApiPaths` · `ApiQuery` · `ApiHeaders`), 에러코드(`ApiErrorCode`), 와이어 enum(`Side` · `OrderType` · `OrderStatus` · `HoldRejectReason`), 거래 규칙 값(`TradingRules`: 주문 금액 상한, 호가 깊이, symbol 형식). F001 과 같은 철자다 |
| `core` | js · jvm | 모델 · 주문 규칙 · 포맷 · 라우트, 화면 문구(`text`: enum 라벨 · `ErrorText`), `TradingApi` 포트와 `ApiException`, 플랫폼 포트(`KeyValueStore` · `EpochClock`), 공통 상태(`SessionStore` · `SymbolListStore` · `ThemeStore`, `StateFlow`), 불러오기 상태 `Load`, 저장 키 `StorageKeys` |
| `demo` | js · jvm | `TradingApi` 의 더미 구현. `DemoExchange` · `DemoListings` · `DemoSnapshot` · `DemoTradingApi`, 시세 틱과 저장을 묶은 `DemoRuntime` |
| `web` | js | 브라우저 콘솔. Compose HTML 화면(`page`), 디자인 시스템 부품(`ui`), 브라우저 어댑터(`platform`: `localStorage` · `Date.now()` · `prefers-color-scheme`), 정적 자원, `nginx.conf` |

새 플랫폼(Android · Windows 데스크톱)은 `client/<platform>` 모듈을 더하고 `core` · `demo` 를 쓴다. 플랫폼은 `KeyValueStore` · `EpochClock` 을 구현하고 화면만 새로 만든다.
공통 모듈이 jvm 으로도 컴파일되므로 `kotlinx.browser` · `kotlin.js.*` 를 `contract` · `core` · `demo` 에 쓰면 빌드가 깨진다.

## 배포

`trading-console` 컨테이너(nginx)로 나간다. 홈서버에서 `127.0.0.1:19530` 으로 열린다.

```
bash deploy/deploy.sh --env-file <env 파일> console
```

`client/` 가 바뀌면 기본 대상 `changed` 가 콘솔을 고른다. Jenkins 잡 `trading-server` 에서 콘솔만 올릴 때는 `SERVICE=console` 을 준다. 자세한 것은 [deploy/README.md](../deploy/README.md).
공개 주소는 `https://sub.gijun.net` 이다. 호스트 nginx 설정의 정본은 `deploy/nginx/sub.gijun.net.conf` 이다.

## 화면 (`web`)

| 주소 | 화면 | 로그인 |
|---|---|---|
| `/` | 종목 목록: 정렬, 등락 필터, 관심 종목만 보기 | 없어도 됨 |
| `/stocks/{symbol}` | 종목 상세: 1분 캔들, 체결, 호가, 주문 | 주문만 필요 |
| `/orders` | 주문 내역, 취소 | 필요 |
| `/account` | 현금, 보유 종목, 원장 | 필요 |
| `/login` | 로그인 · 가입 (더미) | - |

주문 · 잔고 · 원장은 브라우저 `localStorage`(`trading-demo-state`)에 남는다. 시세는 새로고침마다 같은 seed 로 다시 시작한다. 화면 아래 "처음 상태로 되돌리기"로 지운다.
로그인은 형식만 보는 더미이고 `trading-demo-user` 에 이메일을 둔다.
관심 종목(`trading-watchlist`)과 최근 본 종목(`trading-recent`)도 `localStorage` 에 둔다. "처음 상태로 되돌리기"는 이 둘을 지우지 않는다.

모든 화면 왼쪽에 사이드바가 있다: 종목 찾기, 주 메뉴(미체결 주문 수), 내 자산 요약, 관심 종목, 최근 본 종목, 로그인 상태 · 테마 전환. 768px 이하에서는 상단 바의 메뉴 버튼으로 연다.

## 구조

| 위치 | 담는 것 |
|---|---|
| `web/.../Backend` · `Session` · `StockLists` · `Theme` | `core` · `demo` 의 공통 상태를 Compose 상태로 옮겨 화면에 내주는 얇은 껍데기. 화면은 `Backend.api`(`TradingApi`)만 부른다 |
| `web/.../ui` | 디자인 시스템을 감싼 공통 부품 (`DsGrid`, `Button`, `Avatar`, `Shell`(사이드바), `CandleChart`) |
| `web/.../page` | 화면 |
| `web/src/jsMain/resources/listings` | 종목 대표 이미지(`<SYMBOL>.webp`, 256px)와 만들 때 쓴 지시문 `prompts.json`. FLUX 로 만들었다 |
| `web/src/jsMain/resources/icons` | 앱 아이콘(32 · 192 · 512px, apple-touch-icon)과 지시문 `prompts.json`. FLUX 로 만들었다 |
| `web/src/jsMain/resources/ds` · `fonts` | `@gijunpark/design-system` 0.3.0 생성물. 직접 고치지 않는다 |

## 규칙

- 화면 CSS(`styles.css`)는 `--ds-*` 토큰만 쓴다. 숫자 · hex 를 직접 쓰지 않는다. 앱 변수는 `--tc-*` 이고 기존 토큰을 가리키기만 한다.
- 상승 · 매수는 빨강, 하락 · 매도는 파랑이다.
- 배치는 왼쪽 사이드바 + 본문이다. 사이드바는 디자인 시스템의 셸 토큰(`--ds-shell-sidebar-*` · `--ds-nav-item-*`)을 쓴다. 본문의 순위형 종목 목록과 차트 · 호가 · 주문 3단은 토스증권 웹을 참고했다. 색 · 로고는 가져오지 않는다.
- 종목을 더하거나 고칠 때는 `DemoListings` 와 `infra/db/stock/V*.sql` 의 symbol · 이름 · 호가 단위 · 기준가를 같이 맞추고 그림을 `listings/` 에 넣는다.
- 서버 계약 값(경로 · 에러코드 · enum 이름)은 `contract` 에만 적는다. 화면 코드에 문자열로 쓰지 않는다. 바뀌면 F001 을 먼저 고친다.
- 화면 문구(라벨 · 에러 · 거절 사유)는 `core` 의 `text` 에 둔다. 저장 키는 `StorageKeys` 에 둔다. `index.html` 의 테마 스크립트만 `trading-theme` 을 직접 쓴다(첫 그리기 전에 테마를 맞추려고).
- 소스에 주석을 쓰지 않는다.
- 금액 · 수량은 `Long` 이다. `<ds-grid>` 에 넘길 때만 숫자로 바꾼다.
