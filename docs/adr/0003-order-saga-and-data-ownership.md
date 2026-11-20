# ADR-0003. 돈은 account, 주문 상태는 order, 체결은 engine이 갖고 주문은 사가로 흐른다

- 상태: Proposed · 2026-11-19
- 관련: [F001 §4 · §7 · §8](../design/F001-core-trading-loop.md), [ADR-0002](0002-discovery-and-config-server.md), [ADR-0006](0006-engine-output-order-absorbed-by-quantity.md), `CLAUDE.md` "가장 중요한 규칙 1 · 2"

## 맥락
- 서비스 여섯(ADR-0002) 가운데 주문 하나에 `order` · `account` · `engine` 셋이 걸린다. 주문을 받는 곳, 돈을 묶는 곳, 체결하는 곳이 다르다.
- 상태 변경은 Kafka로만 한다(규칙 1). 그래서 주문 하나가 여러 서비스를 한 트랜잭션으로 묶을 수 없다.
- 돈이 걸린 값을 두 서비스가 고치면 총량 보존을 증명할 곳이 없어진다.

## 결정
- **현금 · 보유 수량 · 매입 원가 · 대금 묶기는 `account-service`만 바꾼다.** 엔진은 잔고를 모르고, 주문 서비스는 잔고를 묻지 않는다.
- **주문 상태는 `order-service`만 바꾼다.** 엔진의 `book_order`는 호가창용 사본이다.
- **호가창 · 엔진 시퀀스 · 체결 기록은 `engine-service`만 만든다.**
- **주문은 코레오그래피 사가로 흐른다**: `order.placed`(userId 키) → `account.hold.placed / rejected` → `order.submitted`(symbol 키) → `engine.trade.executed` · `engine.order.cancelled` → 정산 · 상태 전이. 오케스트레이터 서비스는 두지 않는다.
- **묶지 않은 주문은 엔진에 가지 않는다.** `order.submitted`는 `hold.placed`를 받은 뒤에만 나간다. 그래서 엔진은 잔고를 검증하지 않아도 된다.
- **파티션 키**: 계좌를 바꾸는 요청은 `userId`, 엔진의 입출력은 `symbol`. 파티션 수는 F001 §7 표로 고정하고 늘리지 않는다.
- 서비스가 다른 서비스의 값이 필요하면(상장 종목의 호가 단위 · 기준가) 이벤트를 받아 `listing_copy`로 둔다. M1에는 서비스 간 동기 HTTP가 없다.

## 대안
- **order-service가 account에 HTTP로 잔고를 묻고 엔진에 바로 넘긴다**: 지연이 줄지만 조회와 실제 묶기 사이에 경쟁이 생기고, 묶기가 결국 메시지로 가야 해 같은 사가가 된다.
- **엔진이 잔고를 갖는다(거래소식 일체형)**: 체결과 정산이 한 트랜잭션이 되어 단순하지만, 돈과 호가창이 한 프로세스에 섞이고 서비스를 나눈 목적(ADR-0002)과 맞지 않는다.
- **오케스트레이터(order-service가 사가 상태 기계를 갖는다)**: 흐름이 한 곳에 보이지만 M1의 단계 수(묶기 → 제출 → 체결)로는 코레오그래피로 충분하다. 단계가 늘면 다시 본다.

## 결과
- 주문 API는 202로 접수만 한다. 체결은 조회로 확인한다.
- `account-service`는 `userId` 파티션(묶기)과 `symbol` 파티션(정산)을 함께 소비한다. 같은 계좌 행에 두 리스너가 쓰므로 잔고 변경은 조건부 UPDATE와 CHECK 제약으로 지킨다.
- `order.submitted`와 `order.cancel.requested`는 토픽이 달라 순서가 보장되지 않는다. 엔진이 먼저 온 취소를 `cancel_request`로 기억한다 (F001 §8.3).
- 사가의 한 단계가 늦으면 주문이 `PENDING` · `CANCEL_REQUESTED`에 머문다. 이것은 지연이지 누락이 아니다.
