# trading-console

모의 거래 콘솔. Kotlin Multiplatform JS + Compose HTML 이고 루트 Gradle 빌드와 따로 도는 독립 빌드다 ([ADR-0008](../docs/adr/0008-console-frontend-kmp-compose-html.md)).
지금은 백엔드에 붙지 않는다. 더미 거래소가 시세 · 호가 · 주문 · 체결 · 정산을 흉내 낸다.

## 실행

`frontend/` 에서 돌린다. `JAVA_HOME` 이 잡혀 있어야 한다.

```
./gradlew jsBrowserDevelopmentRun --continuous   # http://localhost:19530
./gradlew jsNodeTest                             # commonTest
./gradlew jsBrowserDistribution                  # build/dist/js/productionExecutable
```

## 배포

`trading-console` 컨테이너(nginx)로 나간다. 홈서버에서 `127.0.0.1:19530` 으로 열린다.

```
docker compose -f deploy/docker-compose.yml --env-file deploy/.env up -d --build console
```

Jenkins 잡 `trading-server` 에서는 `SERVICE=console` 을 고른다.
공개 주소는 `https://sub.gijun.net` 이다. 호스트 nginx 설정의 정본은 `deploy/nginx/sub.gijun.net.conf` 이다.

## 화면

| 주소 | 화면 | 로그인 |
|---|---|---|
| `/` | 종목 목록 | 없어도 됨 |
| `/stocks/{symbol}` | 종목 상세: 1분 캔들, 체결, 호가, 주문 | 주문만 필요 |
| `/orders` | 주문 내역, 취소 | 필요 |
| `/account` | 현금, 보유 종목, 원장 | 필요 |
| `/login` | 로그인 · 가입 (더미) | - |

주문 · 잔고 · 원장은 브라우저 `localStorage`(`trading-demo-state`)에 남는다. 시세는 새로고침마다 같은 seed 로 다시 시작한다. 화면 아래 "처음 상태로 되돌리기"로 지운다.
로그인은 형식만 보는 더미이고 `trading-demo-user` 에 이메일을 둔다.

## 구조

| 위치 | 담는 것 |
|---|---|
| `commonMain/.../model` · `format` · `nav` | 모델, 주문 규칙, 숫자 · 시각 포맷, 라우트 |
| `commonMain/.../api` | `TradingApi` 인터페이스. 화면은 이것만 부른다 |
| `commonMain/.../demo` | `DemoExchange`(더미 거래소) · 시드 종목 · `DemoSnapshot`(계좌 쪽 저장본) |
| `jsMain/.../ui` | 디자인 시스템을 감싼 공통 부품 (`DsGrid`, `Button`, `Avatar`, `Shell`, `CandleChart`) |
| `jsMain/.../page` | 화면 |
| `jsMain/resources/listings` | 종목 대표 이미지(`<SYMBOL>.webp`, 256px)와 만들 때 쓴 지시문 `prompts.json`. FLUX 로 만들었다 |
| `jsMain/resources/ds` · `fonts` | `@gijunpark/design-system` 0.3.0 생성물. 직접 고치지 않는다 |

## 규칙

- 화면 CSS(`styles.css`)는 `--ds-*` 토큰만 쓴다. 숫자 · hex 를 직접 쓰지 않는다. 앱 변수는 `--tc-*` 이고 기존 토큰을 가리키기만 한다.
- 상승 · 매수는 빨강, 하락 · 매도는 파랑이다.
- 배치는 토스증권 웹을 참고한다 (상단 바, 순위형 종목 목록, 차트 · 호가 · 주문 3단). 색 · 로고는 가져오지 않는다.
- 소스에 주석을 쓰지 않는다.
- 금액 · 수량은 `Long` 이다. `<ds-grid>` 에 넘길 때만 숫자로 바꾼다.
