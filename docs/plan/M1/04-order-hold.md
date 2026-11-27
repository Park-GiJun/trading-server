# M1-04. 주문 접수 · 대금 묶기 · OPEN / REJECTED

> 근거: [F001 §5.2 · §5.3 · §6 · §7 · §8.2 · §9](../../design/F001-core-trading-loop.md) · [ADR-0003](../../adr/0003-order-saga-and-data-ownership.md) · [ADR-0007](../../adr/0007-outbox-relay.md) · [ADR-0012](../../adr/0012-api-version-by-header.md). 선행: 01, 03의 stock 1~7.
> 끝나면: 상장 종목에 낸 주문이 접수되고, account가 대금을 묶거나 거절하고, 주문이 `OPEN`(→ `order.order.submitted.v1` 발행) 또는 `REJECTED`가 된다.
> 순서: 거래 흐름을 따른다 ([M1 "진행 순서"](../M1-core-loop.md)). 주문 접수(1·2) → order 종목 사본(3) → account 묶기(4·5) → order 상태 전이(6) → 조회(7) → 확인(8).

## 현황 (2026-11-27)

- order 도메인(`OrderModel` · `OrderEventModel` · `ListingCopyModel`)과 표(`orders` · `order_event` · `listing_copy`)는 `15f4ab3`에 들어갔다. account의 `OrderHoldModel` · `OrderHoldTable`은 03-9 · 03-10에서 함께 썼다.
- 주문 접수는 PR #27(`5f163e5`)로 들어갔다. order의 `listing_copy`를 채우는 리스너가 없어서 지금은 모든 주문이 404 `LISTING_NOT_FOUND`다.
- 계좌 개설(03-13)은 흐름 순서상 이 단계 뒤다. 그 전까지 실제 흐름의 묶기는 전부 `ACCOUNT_NOT_OPENED`로 거절된다. 성공 갈래는 테스트에서 계좌 행을 직접 넣어 확인한다.

## 단계

**order-service**

- [x] 1. 도메인 · 표: `OrderModel`(`place` · `holdPlaced` · `reject` …), `OrderEventModel`, `ListingCopyModel`, `OrderTable` · `OrderEventTable` · `ListingCopyTable` + 왕복 테스트
- [x] 2. 주문 접수 `POST /api/orders` (버전 1): `X-User-Id` · `Idempotency-Key` 헤더, 202 `orderId` · `status`. `orders`(PENDING) · `order_event`(PLACED) · outbox(`order.order.placed.v1`, 키 `userId`)를 한 트랜잭션에 적는다. 같은 (회원, 키)는 본문이 같으면 처음 주문, 다르면 422 `IDEMPOTENCY_KEY_REUSED`. 사본에 `LISTED`가 아닌 종목은 404 `LISTING_NOT_FOUND`. VO로 만들 수 없는 값은 400 `INVALID_ORDER` (PR #27)
- [ ] 3. 리스너 `stock.listing.listed.v1` → order `listing_copy` upsert(`status = LISTED`) + `processed_event` (한 트랜잭션). 깨진 레코드는 `ContractViolationException` → DLT

**account-service**

- [ ] 4. 영속 포트 · 어댑터: 계좌 현금 조건부 묶기(`available_cash >= held_amount`), 보유 수량 조건부 묶기(`available_quantity >= quantity`), `order_hold` 넣기, `account_event`(`HOLD`) 넣기. 조건이 맞지 않으면 0행을 바꾼다
- [ ] 5. 리스너 `order.order.placed.v1` → 대금 묶기 → outbox `account.hold.placed.v1` 또는 `account.hold.rejected.v1`(`INSUFFICIENT_CASH` · `INSUFFICIENT_QUANTITY` · `ACCOUNT_NOT_OPENED`) + `processed_event` (한 트랜잭션). 거절도 멱등 기록을 남긴다

**order-service**

- [ ] 6. 리스너 `account.hold.placed.v1` → `PENDING → OPEN` + `order_event`(`HOLD_PLACED`) + outbox `order.order.submitted.v1`(키 `symbol`) / `account.hold.rejected.v1` → `PENDING → REJECTED` + 거절 사유 + `order_event`(`HOLD_REJECTED`). 둘 다 `processed_event`와 한 트랜잭션
- [ ] 7. 조회: `GET /api/orders?status=&symbol=&cursor=` · `GET /api/orders/{orderId}` (남의 주문 · 없는 주문 404 `ORDER_NOT_FOUND`)
- [ ] 8. 확인: 아래 "확인 기준"

## 정한 것

| # | 항목 | 정한 값 | 어디에 | 쓰는 단계 |
|---|---|---|---|---|
| 1 | `processed_event.consumer`에 넣는 값 | `<서비스 이름>.<리스너 이름>`, 리스너 이름은 토픽의 `<subject>-<event>`. 이 단계의 값: `order-service.listing-listed` · `account-service.order-placed` · `order-service.hold-placed` · `order-service.hold-rejected` | F001 §7 | 3 · 5 · 6 |
| 2 | `account_event.seq`를 동시 쓰기에서 매기는 법 | 먼저 `account` 행을 UPDATE해(현금이 바뀌면 조건부 UPDATE, 아니면 `version = version + 1`만) 행 잠금을 잡고, 그 계좌의 `max(seq) + 1`부터 쓴다. 0행이면 거절이고 원장 줄을 쓰지 않는다 | F001 §5.2 | 4 |

## 확인 기준

- 상장 이벤트를 받은 뒤 그 종목의 주문은 202 `PENDING`이다. 같은 상장 이벤트를 두 번 받아도 사본은 한 행이다.
- 계좌가 없는 회원의 주문: `account.hold.rejected.v1`(`ACCOUNT_NOT_OPENED`)이 나가고 주문은 `REJECTED` · 거절 사유가 있다. `order.order.submitted.v1`은 나가지 않는다.
- 현금이 충분한 매수: `available_cash`가 `price × quantity`만큼 줄고 `reserved_cash`가 그만큼 는다. `order_hold`가 `HELD`, `account_event`에 `HOLD` 한 행, 주문은 `OPEN`, outbox에 `order.order.submitted.v1` 한 행.
- 현금이 모자란 매수 · 수량이 모자란 매도: 잔고가 그대로이고 주문은 `REJECTED`(`INSUFFICIENT_CASH` · `INSUFFICIENT_QUANTITY`).
- 같은 `order.order.placed.v1` · `hold.placed` · `hold.rejected`를 두 번 넣어도 잔고 · 주문 상태 · outbox 행 수가 그대로다.
- 총량 보존: 묶기 전후로 계좌의 `available_cash + reserved_cash`와 종목별 `available_quantity + reserved_quantity`가 같다 (F001 §9-1).
- `OrderArchitectureTest` · `AccountArchitectureTest` 통과.
