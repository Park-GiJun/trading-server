# M1-01. 이벤트 계약 · outbox · 멱등 소비

> 근거: [F001 §7 · §9-9](../../design/F001-core-trading-loop.md) · [ADR-0003](../../adr/0003-order-saga-and-data-ownership.md) · [ADR-0006](../../adr/0006-engine-output-order-absorbed-by-quantity.md) · `CLAUDE.md` "Kafka 규칙" · "공유 모듈 세 개". 선행: M0.
> 끝나면: 어느 서비스든 페이로드 타입을 import해 이벤트를 outbox에 적고, relay가 보내고, 소비자가 멱등 기록과 함께 처리할 수 있다. 도메인 로직은 아직 없다.
> 순서: 값 타입(1) → 페이로드(2~4) → 스냅샷(5) → outbox 설계(6) → outbox 코드(7·8) → 멱등 소비(9) → 리스너 기반(10) → 확인(11).

## 현황 (2026-11-22)

- `libs/contracts`에는 `TradingTopics`(상수 10개 · 파티션 수 · `withDlt`) · `EventEnvelope` · `ContractJson` · `UserId` · `Money`가 있다. 페이로드 타입은 없다.
- `outbox` · `processed_event` 표는 다섯 DB의 `V1__init.sql`에 있다. 이 표를 쓰는 코드는 없다.
- `libs/shared`에 `TransactionPort` · `ExposedTransactionAdapter` · `KafkaTopicVerifier` · `TradingKafkaAutoConfiguration`이 있다.
- 페이로드의 이름 · 위치는 `../fds-service/docs/conventions/naming-convention.md`를 따른다: `<Subject><Event>V<N>`, 이벤트당 파일 하나, `libs/contracts/.../message/`.

## 단계

- [x] 1. 공유 값 타입 `contracts/vo/`: `Symbol` · `Side` · `OrderType` (F001 §3). `SymbolTest` · `SideTest` · `OrderTypeTest` (사용자, 테스트는 Claude)
- [x] 2. 페이로드 `contracts/message/`: `UserRegisteredV1` · `ListingListedV1` (스냅샷 테스트 포함)
- [x] 3. 값 타입 `vo/OrderId` · `TradeId` · `Price` · `TickSize` · `Quantity` · `Amount` · `EngineSequence` · `HoldRejectReason`(`Money`는 `Amount`로 바꾼다)과 `EventIds`(접두사를 한 곳에 두고 `UserRegisteredV1` · `ListingListedV1` · stock 어댑터의 `eventIdOf`를 옮긴다, F001 §3 · §7). 페이로드: `OrderPlacedV1` · `HoldPlacedV1` · `HoldRejectedV1` · `OrderSubmittedV1` · `CancelRequestedV1`
- [x] 4. 페이로드: `TradeExecutedV1` · `OrderCancelledV1` · `BookChangedV1`(+ 호가 한 줄 `vo/BookLevel`, F001 §3 · §7)
- [x] 5. `ContractSnapshotTest`와 `src/test/resources/snapshots/<topic>.json` 10개: 직렬화 = 스냅샷, 스냅샷 → 원래 값, 모르는 필드 무시, 필수 필드 누락 · `null` 실패, `eventId`가 F001 §7 규칙과 같고 64자 이하
- [x] 6. outbox relay 설계를 ADR로 적는다: [ADR-0007](../../adr/0007-outbox-relay.md) (Claude)
- [x] 7. `libs/shared`: `OutboxTable` + `OutboxAppender`(같은 트랜잭션 안에서 호출, 빈으로 등록), `OutboxTableTest`(embedded-postgres). 포트는 서비스마다 `<Agg>CommandMessagePort`로 두고 그 어댑터가 `OutboxAppender`를 쓴다 (첫 예: stock `ListingCommandMessagePort`)
- [x] 8. `libs/shared`: outbox relay (`id` 순으로 읽기 → `KafkaTemplate.send()` ack 대기 → `sent_at` 기록). 실패 때 건너뛰지 않는 것을 테스트로 고정. `config-repo/application.yml`에 `trading.outbox.poll-interval` · `batch-size`
- [x] 9. `libs/shared`: `ProcessedEventTable` + 멱등 기록 포트 · 어댑터(`ProcessedEventPersistencePort.markProcessed(consumer, eventId): Boolean`). 중복은 `INSERT … ON CONFLICT DO NOTHING`(`insertIgnore`)의 들어간 행 수로 판별한다. PK 위반을 잡아 판별하면 PostgreSQL이 트랜잭션을 중단 상태로 두어 COMMIT이 실패한다. `ProcessedEventTableTest` (Claude, 사용자 위임)
- [x] 10. `libs/shared` 공통 Kafka 기반 점검: `AckMode.MANUAL`, `DefaultErrorHandler`(지수 백오프) → `{topic}.DLT`, 인프라 예외는 DLT로 보내지 않는 분류가 `TradingKafkaAutoConfiguration`에 있는지 확인하고 없는 것을 더한다
- [x] 11. 확인: `./gradlew :libs:contracts:test :libs:shared:test spotlessCheck` 통과, 서비스 다섯의 `<Svc>ArchitectureTest` 통과

## 페이로드 표 (F001 §7)

| 토픽 상수 | 타입 | 키 | `eventId` | 필드 |
|---|---|---|---|---|
| `USER_REGISTERED_V1` | `UserRegisteredV1` | `userId` | `user-registered:<userId>` | `userId`, `registeredAt` |
| `LISTING_LISTED_V1` | `ListingListedV1` | `symbol` | `listing-listed:<symbol>` | `symbol`, `name`, `referencePrice`, `listedAt` (`tickSize`는 ADR-0010으로 지웠다) |
| `ORDER_PLACED_V1` | `OrderPlacedV1` | `userId` | `order-placed:<orderId>` | `orderId`, `userId`, `symbol`, `side`, `type`, `price`, `quantity` |
| `HOLD_PLACED_V1` | `HoldPlacedV1` | `userId` | `hold-placed:<orderId>` | `orderId`, `userId`, `side`, `heldAmount`(매수만), `heldQuantity`(매도만). 해당하지 않는 쪽은 `null` |
| `HOLD_REJECTED_V1` | `HoldRejectedV1` | `userId` | `hold-rejected:<orderId>` | `orderId`, `userId`, `reason`(`INSUFFICIENT_CASH` · `INSUFFICIENT_QUANTITY` · `ACCOUNT_NOT_OPENED`) |
| `ORDER_SUBMITTED_V1` | `OrderSubmittedV1` | `symbol` | `order-submitted:<orderId>` | `orderId`, `userId`, `symbol`, `side`, `type`, `price`, `quantity` |
| `CANCEL_REQUESTED_V1` | `CancelRequestedV1` | `symbol` | `cancel-requested:<orderId>` | `orderId`, `symbol`, `requestedAt` |
| `TRADE_EXECUTED_V1` | `TradeExecutedV1` | `symbol` | `trade-executed:<tradeId>` | `tradeId`, `symbol`, `sequence`, `price`, `quantity`, `buyOrderId`, `sellOrderId`, `buyerUserId`, `sellerUserId`, `makerSide`, `executedAt` |
| `ORDER_CANCELLED_V1` | `OrderCancelledV1` | `symbol` | `order-cancelled:<orderId>` | `orderId`, `userId`, `symbol`, `side`, `cancelledQuantity`, `filledQuantity`, `sequence` |
| `BOOK_CHANGED_V1` | `BookChangedV1` | `symbol` | `book-changed:<symbol>-<sequence>` | `symbol`, `sequence`, `bids`(높은 가격부터) · `asks`(낮은 가격부터) 상위 10줄, 한 줄은 `BookLevel(price, quantity)` |

## 확인 기준

- 페이로드 10개가 각자의 스냅샷 파일과 왕복한다. 금액 · 수량은 JSON 정수, 시각은 ISO-8601 문자열, `userId` · `symbol`은 문자열이다.
- `OrderPlacedV1`과 `OrderSubmittedV1`은 필드가 같아도 타입이 따로다.
- `libs/contracts`에 Spring · Kafka · R2DBC import가 없다.
- outbox에 적은 행이 Kafka에 한 번 이상 나가고, relay가 죽었다 살아나도 빠지는 행이 없다. 보내는 순서는 `id` 순이다.
- 같은 `(consumer, eventId)`를 두 번 기록하면 두 번째는 중복으로 판별되고 도메인 변경 없이 끝난다.
- 소스에 주석이 없다 (Konsist).

## 리스너 오류 분류 (10)

`TradingKafkaAutoConfiguration`의 `DefaultErrorHandler`가 `KafkaRecordFailures.isInfrastructure`로 나눈다. 예외 자신과 `cause` 사슬 중 하나라도 아래 타입(하위 타입 포함)이면 인프라 장애다.

| 타입 | 언제 | 처리 |
|---|---|---|
| `InfrastructureUnavailableException` | 서비스가 직접 인프라 장애로 알린다 | 5초 간격 무한 재시도, DLT로 보내지 않는다 |
| `io.r2dbc.spi.R2dbcTransientException` | 연결 끊김(`R2dbcTransientResourceException`), 타임아웃(`R2dbcTimeoutException`, r2dbc-pool의 acquire timeout 포함), 롤백 | 같음 |
| `io.r2dbc.spi.R2dbcNonTransientResourceException` | DB에 붙지 못함 | 같음 |
| `java.net.ConnectException` | 연결 거부 | 같음 |
| `java.util.concurrent.TimeoutException` | 감싸지 않은 타임아웃 | 같음 |

그 밖의 예외는 레코드 오류다. 지수 백오프(500ms에서 2배씩, 최대 10초) 5회 뒤 같은 파티션의 `<topic>.DLT`(`TradingTopics.dltOf`)로 보낸다. `NonRetryableRecordException`(`ContractViolationException` 포함)은 재시도 없이 바로 DLT다. `R2dbcDataIntegrityViolationException` · `R2dbcBadGrammarException`은 레코드 오류로 둔다. `IOException` 전체는 인프라로 보지 않는다.
