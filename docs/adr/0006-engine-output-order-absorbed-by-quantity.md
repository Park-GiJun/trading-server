# ADR-0006. 엔진 출력의 순서 비보장은 소비자가 수량으로 흡수한다

- 상태: Accepted · 2026-11-20
- 관련: [F001 §5.2 · §5.3 · §7 · §8.3 · §9](../design/F001-core-trading-loop.md), [ADR-0003](0003-order-saga-and-data-ownership.md), [ADR-0005](0005-matching-engine-state.md)

## 맥락
- 엔진은 `engine.trade.executed.v1`과 `engine.order.cancelled.v1`을 낸다. 키는 둘 다 `symbol`이지만 토픽이 달라, `order-service` · `account-service`가 받는 순서는 엔진이 낸 순서와 다를 수 있다.
- 예: 10주 주문에서 엔진이 3주 체결(seq 10) → 남은 7주 취소(seq 11)를 냈는데 소비자가 취소를 먼저 처리한다. 취소를 받는 즉시 주문을 `CANCELLED`(종료)로 두면 늦게 온 체결을 버리게 되고, 수량 보존(F001 §9-5)이 깨진다. `order_hold`도 `RELEASED` 뒤에 정산이 온다.
- `TradingTopics`는 "토픽 1개 = 이벤트 1종"(`eventTypeOf`)을 규약으로 둔다.
- 엔진으로 들어가는 방향(`order.submitted` · `order.cancel.requested`)은 엔진이 `cancel_request`로 흡수한다 (ADR-0003 · ADR-0005). 이 ADR은 나오는 방향이다.

## 결정
- **토픽은 합치지 않는다.** 1토픽 1이벤트 규약을 지키고, 순서 비보장은 소비자가 수량으로 흡수한다.
- **`engine.order.cancelled.v1` payload에 `filledQuantity`를 더한다.** 취소 시점까지 엔진에서 그 주문이 체결된 누적 수량이다. `cancelledQuantity`는 그대로 둔다. 필드 추가이므로 `v1`이다.
- **`order-service`는 수량으로 종료를 판단한다.** `filled_quantity + cancelled_quantity = quantity`가 될 때만 종료 상태로 간다. 취소를 받으면 `cancelled_quantity`를 적고, 로컬 `filled_quantity`가 이벤트의 `filledQuantity`와 같으면 `CANCELLED`, 작으면 `CANCEL_REQUESTED`에 머물며 늦은 체결을 기다린다. `CANCELLED` 뒤에 체결이 오는 경로는 없다.
- **`account-service`는 `remaining_quantity`로 `order_hold`를 끝낸다.** 체결과 취소가 각각 `remaining_quantity`를 줄이고, 0이 되면 `cancelled_quantity > 0`이면 `RELEASED`, 아니면 `SETTLED`. 해제 금액은 매수 `limit_price × cancelledQuantity`, 매도 `cancelledQuantity` 주로 순서와 무관하다.
- `stock-service`는 이미 `last_trade_id` · `sequence`로 오래된 이벤트를 무시한다. 바꾸지 않는다.

## 대안
- **엔진 출력을 토픽 하나(`engine.book.event.v1`)로 합쳐 파티션 순서로 보장한다**: 같은 `symbol` 키의 체결 · 취소가 한 파티션에 들어가 엔진이 낸 순서대로 도착한다. 소비자 로직이 단순해지지만 토픽 하나에 이벤트 여러 종이 섞여 1토픽 1이벤트 규약(`TradingTopics.eventTypeOf`)이 깨지고, 체결만 필요한 소비자도 모든 이벤트를 받아 걸러야 한다. 고르지 않았다.
- **소비자가 엔진 `sequence`로 재정렬한다(앞 번호가 올 때까지 보류)**: 순서는 맞출 수 있지만 `sequence`는 종목 전체에 매겨져 주문 하나의 빈 번호를 알 수 없고, 보류 버퍼가 새 상태가 된다.
- **취소 이벤트에 수량을 더하지 않고 `filled + cancelled = quantity`만 본다**: 판단은 같지만 소비자가 이벤트만으로 엔진 쪽 누적 체결을 확인할 수 없다. `filledQuantity`를 두면 `filledQuantity + cancelledQuantity = quantity`를 계약 수준에서 검증할 수 있다.

## 결과
- 취소 이벤트가 마지막 체결보다 먼저 오면 주문은 잠시 `CANCEL_REQUESTED`, `order_hold`는 `HELD`에 머문다. 지연이지 누락이 아니다.
- 수량 보존(F001 §9-5)은 "그 주문의 엔진 이벤트를 모두 처리한 뒤 세 곳의 값이 같다"는 뜻이 된다. 처리 도중의 차이는 허용한다.
- 정산과 해제가 서로의 결과를 보지 않으므로, 두 이벤트의 처리 순서를 바꾼 테스트로 같은 끝 상태가 나오는지 확인할 수 있다.
- M3에서 시장가 주문의 남은 수량 취소도 같은 `engine.order.cancelled.v1`을 쓰면 같은 규칙으로 흡수된다.
