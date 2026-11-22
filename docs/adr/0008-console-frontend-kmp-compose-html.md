# ADR-0008. 콘솔은 Kotlin Multiplatform JS + Compose HTML 로 만들고, 백엔드 없이 더미 거래소로 먼저 화면을 완성한다

- 상태: Accepted · 2026-11-22
- 관련: [F001 §6 · §10](../design/F001-core-trading-loop.md), [ADR-0001](0001-inherit-reserve-server-skeleton.md), `CLAUDE.md` "모노레포 구조"

## 맥락
- 콘솔(프런트엔드)은 F001 §10 의 M4 다. 백엔드의 주문 → 체결 → 정산 루프(M1)는 아직 만드는 중이라 붙일 API 가 없다.
- 사용자는 화면을 먼저 보고 싶어 한다. 백엔드를 기다리지 않고 화면을 만들되, 나중에 같은 화면이 gateway 에 붙어야 한다.
- sibling 저장소(`reserve-server` · `fds-service` · `lab-server`)의 콘솔은 Kotlin Multiplatform JS + Compose HTML 이고, 개인 디자인 시스템(`@gijunpark/design-system`, `--ds-*`)을 쓴다.

## 결정
- **스택은 Kotlin Multiplatform JS + Compose HTML 1.10.0** 이다. `frontend/` 는 루트 Gradle 빌드에 넣지 않는 독립 빌드다 (자기 `settings.gradle.kts` 와 wrapper). Compose wasm(캔버스)은 쓰지 않는다 (한글 IME).
- **`commonMain` 에 화면과 무관한 것을 둔다**: 모델, 포맷, 라우트, 주문 규칙, API 인터페이스(`TradingApi`), 더미 거래소. `jsNodeTest` 로 테스트한다. `jsMain` 은 화면과 브라우저 API 다.
- **화면은 `TradingApi` 만 부른다.** 지금 구현은 `DemoTradingApi` 하나이고 `Backend.DEMO_MODE` 가 켜져 있다. gateway 에 붙일 때는 같은 인터페이스의 HTTP 구현을 더하고 화면은 고치지 않는다.
- **더미 거래소(`DemoExchange`)는 F001 의 규칙을 그대로 흉내 낸다**: 호가 단위, 대금 묶기(매수는 현금, 매도는 주식), maker 가격 체결, 지정가보다 싸게 체결된 차액 환급, `costBasis` 비례 차감, 취소 때 남은 수량만 해제. seed 와 시각을 주입받는 순수 로직이다. 상태는 메모리에만 있고 새로고침하면 처음으로 돌아간다.
- **디자인 시스템은 패키지 0.3.0 의 생성물을 복사해 커밋한다** (`src/jsMain/resources/ds/` · `fonts/`). 화면 CSS 는 `--ds-*` 토큰과 `.ds-*` 클래스만 쓴다. 데이터 표(주문 내역 · 보유 종목 · 원장)는 `<ds-grid>`, 확인창 · 토스트는 `DsElements.confirm` · `toast` 를 쓴다.
- **화면 배치는 토스증권 웹을 참고한다**: 사이드바 없이 상단 바에 메뉴를 두고, 종목 목록은 순위 · 이름 · 현재가 · 등락률의 넓은 줄, 종목 화면은 큰 현재가 아래 차트 · 호가 · 주문 3단이다. 호가는 가격을 가운데 두고 매도 잔량을 왼쪽, 매수 잔량을 오른쪽에 둔다. 배치만 참고하고 색 · 로고 · 글꼴은 디자인 시스템 것을 쓴다.
- **상승 · 하락 색은 앱의 의미 변수로 둔다**: 상승 · 매수는 `--ds-color-status-danger-*`(빨강), 하락 · 매도는 `--ds-color-status-info-*`(파랑). 국내 시세 화면의 관례다. 디자인 시스템에 값을 더하지 않고 `styles.css` 의 `--tc-*` 가 기존 토큰을 가리킨다.
- 밀도는 디자인 시스템 기본값(comfortable)이다. `<ds-grid>` 만 자기 기본값인 compact 로 그린다. 개발 서버 포트는 19530 이다.

## 대안
- **React + Vite**: 프로필의 다른 선택지다. 이 저장소는 Kotlin 한 언어로 맞추고, 모델 · 규칙을 백엔드와 같은 말로 쓰는 쪽을 골랐다.
- **Compose Multiplatform(wasm · 데스크톱)**: 한 코드로 여러 타깃이 되지만 브라우저에서 캔버스로 그려 한글 입력과 디자인 시스템의 CSS · 웹 컴포넌트를 쓸 수 없다.
- **백엔드가 끝난 뒤 화면을 만든다**: 목이 필요 없지만 화면을 M4 까지 볼 수 없다.
- **고정 JSON 목**: 만들기 쉽지만 주문 → 체결 → 잔고 변화를 눌러 볼 수 없다.

## 결과
- 더미 거래소와 백엔드가 같은 규칙을 두 번 구현한다. 규칙이 바뀌면 둘 다 고쳐야 하고, 어긋나면 화면에서 본 동작과 실제가 달라진다. 백엔드에 붙인 뒤에는 더미 거래소를 데모 전용으로만 남긴다.
- 더미의 상대방은 계좌 밖의 합성 호가다. 총량 보존(F001 §9-1)은 더미에서 성립하지 않는다. 내 계좌 안의 정합성(묶인 현금 = 미체결 매수의 합, 현금 합 = 원장의 합)만 테스트로 지킨다.
- 로그인은 형식만 보는 더미다. 토큰이 없다. gateway 에 붙일 때 로그인 · 토큰 저장 · 만료 처리를 새로 만든다.
- 디자인 시스템 생성물과 Pretendard(woff2 92개, 약 3MB)가 저장소에 들어온다. 버전을 올릴 때는 패키지를 다시 받아 덮어쓰고 `ds/VERSION` 을 고친다.
- 배포(Dockerfile · nginx · compose · Jenkins)는 아직 없다. gateway 에 붙일 때 `reserve-server/frontend` 의 구성을 따른다.
