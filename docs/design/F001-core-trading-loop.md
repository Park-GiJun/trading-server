# F001. 모의 주식 거래 핵심 루프

> 상태: Accepted · 작성: 2026-11-19
> 범위: 거래 대상, 주문 종류, 서비스 경계, 데이터 소유, 주문 → 대금 묶기 → 체결 → 정산 흐름, 이벤트 계약, 정합성 불변식, 봇, 마일스톤.
> 관련: [ADR-0002](../adr/0002-discovery-and-config-server.md) · [ADR-0003](../adr/0003-order-saga-and-data-ownership.md) · [ADR-0004](../adr/0004-jwt-es256-gateway-verification.md) · [ADR-0005](../adr/0005-matching-engine-state.md) · [ADR-0006](../adr/0006-engine-output-order-absorbed-by-quantity.md) · [ADR-0007](../adr/0007-outbox-relay.md)

## 1. 한 줄 요약

**가상 종목을 내 서비스가 상장하고, 사용자와 봇이 지정가 주문을 내면 매칭 엔진이 가격 · 시간 우선으로 체결한다. 가격은 체결로만 만들어진다.**
실제 증권사 · 실제 시세에 닿지 않는다. 외부 API가 없다.
핵심 문제는 세 가지다.

1. **돈과 수량이 새거나 생기지 않는다.** 시드 지급 말고는 현금 · 주식의 총량이 바뀌지 않는다.
2. **대금을 묶은 주문만 호가창에 오른다.** 잔고를 넘는 주문은 체결되지 않는다.
3. **한 종목의 체결은 한 줄로 일어난다.** 종목마다 호가창 하나, 처리 순서 하나.

## 2. 거래 대상과 시장 규칙

| 항목 | 정한 것 |
|---|---|
| 종목 | 가상 종목. `stock-service`가 마이그레이션 시드로 등록하고 상장 이벤트를 낸다. 실제 회사 · 실제 코드를 쓰지 않는다 |
| 가격 | 체결로만 만들어진다. 상장 때의 **기준가**는 첫 체결 전 봇이 참고하는 값일 뿐 시장가가 아니다 |
| 주문 종류 | M1은 **지정가(`LIMIT`) 매수 · 매도와 취소**. 시장가(`MARKET`)는 M3 |
| 주문 유효기간 | 취소할 때까지 유효(GTC). 장 시작 · 마감이 없다 (24시간 연속 매매) |
| 호가 단위 | 가격이 속한 가격대가 정한다(KRX 호가가격단위, 모든 종목 공통). 가격은 그 가격대 호가 단위의 배수여야 한다. 표는 아래 "호가 단위 표", 결정은 [ADR-0010](../adr/0010-tick-size-by-price-band.md) |
| 가격 제한(상 · 하한가) | M1에는 없다. M3에서 기준가 ± 비율로 넣는다 (§12) |
| 체결가 | 호가창에 먼저 있던 주문(maker)의 가격 |
| 우선순위 | 가격 우선, 같은 가격이면 엔진에 먼저 도착한 순서(엔진 시퀀스) |
| 수수료 · 세금 | 없다 |
| 자기 체결 | M1은 허용한다. 같은 계좌끼리 체결돼도 정산 규칙은 같다 (§12) |

**호가 단위 표**

| 가격 | 호가 단위 |
|---|---|
| 2,000원 미만 | 1원 |
| 2,000원 이상 5,000원 미만 | 5원 |
| 5,000원 이상 20,000원 미만 | 10원 |
| 20,000원 이상 50,000원 미만 | 50원 |
| 50,000원 이상 200,000원 미만 | 100원 |
| 200,000원 이상 500,000원 미만 | 500원 |
| 500,000원 이상 | 1,000원 |

- 한 호가 올리기는 `price + 호가 단위(price)`, 내리기는 `price - 호가 단위(price - 1)`이다. 가격대 경계에서 내리면 아래 가격대의 호가 단위로 내려간다 (2,000 → 1,999).
- 표의 정본은 `libs/contracts`의 `TickSize.of(price)`다. 클라이언트는 같은 표를 `client/contract`의 `TickSizes`에 둔다.
- 호가 검증은 주문을 받을 때 한 번 한다. 이미 걸린 주문은 가격대가 바뀌어도 유효하다.

**값 표현**

- 가격 · 호가 단위 · 금액 · 수량은 `Long` 하나를 감싼 값 타입(`Price` · `TickSize` · `Amount` · `Quantity`, §3)으로 다룬다. 단위는 원(KRW)과 주다. 부동소수점은 쓰지 않는다. JSON · DB에서는 정수다.
- 주문 금액(`price × quantity`)은 `Price × Quantity → Amount`로 계산하고 안에서 `Math.multiplyExact`를 쓴다. 넘치거나 상한(`10^13`원)을 넘으면 400. 상한은 주문 검증의 규칙이다.
- **평균 단가는 저장하지 않는다.** 보유 종목은 `quantity`와 **매입 원가 합계 `costBasis`(원)** 를 갖고, 평균 단가는 조회 때 `costBasis / quantity`(내림)로 계산한다. 정수 나눗셈의 나머지는 `costBasis`에 남는다.
- 매도로 수량이 줄면 원가는 비례로 뺀다: `removed = costBasis × sold / quantity`(내림). 다 팔면 `costBasis`는 정확히 0이 된다. 실현 손익은 `proceeds - removed`.
- 시각은 UTC `Instant`. 일 단위 집계(캔들 · 기준가)의 날짜 경계는 `Asia/Seoul`이고, `Clock`과 `ZoneId`를 주입받는다.

## 3. 용어

새 이름을 지을 때는 이 표를 먼저 본다. 없으면 이 표에 먼저 더한다.

| 용어 | 코드 이름 | 뜻 |
|---|---|---|
| 종목 | `Listing` · `symbol` | 상장된 가상 종목. `symbol`은 대문자 영숫자 2~8자 (`TRDA`) |
| 대표 이미지 | `imagePath` | 종목을 나타내는 그림의 경로(`/listings/<symbol>.webp`). 그림 파일은 콘솔이 내보낸다. 없을 수 있다 |
| 가격 | `Price` | 1주의 값(원). 늘 0보다 크다. 지정가 · 체결가 · 기준가가 이 타입이다 |
| 기준가 | `referencePrice` | 상장 때 정한 가격. 첫 체결 전 봇의 참고값. M3부터 전일 종가로 갱신 |
| 호가 단위 | `TickSize` | 가격이 지켜야 하는 최소 간격(원). 가격대가 정하며 종목은 갖지 않는다 (§2) |
| 회원 | `User` · `userId` | 로그인 주체. 사람과 봇을 구분하지 않는다 |
| 계좌 | `Account` | 회원당 하나. 현금과 보유 종목을 갖는다. 식별은 `userId` |
| 주문 가능 현금 | `availableCash` | 새 주문에 묶을 수 있는 현금 |
| 묶인 현금 | `reservedCash` | 미체결 매수 주문에 묶인 현금 |
| 보유 종목 | `Holding` | (계좌, 종목)의 `availableQuantity` · `reservedQuantity` · `costBasis` |
| 매입 원가 | `costBasis` | 보유 수량 전체를 사는 데 든 돈의 합(원) |
| 평균 단가 | `averagePrice` | `costBasis / 총 수량`(내림). 저장하지 않는 파생값 |
| 시드 지급 | `Grant` | 계좌 개설 때 주는 현금과 시작 주식. 총량이 바뀌는 유일한 경로 |
| 원장 | `AccountEvent` · `AccountEventType` (`GRANT` · `HOLD` · `RELEASE` · `BUY` · `SELL`) | 계좌에 일어난 일을 한 줄씩 적은 기록. `cashDelta` · `quantityDelta`는 총량(가능 + 묶임)의 변화다 (§5.2) |
| 종목 사본 | `ListingCopy` | 다른 서비스가 상장 이벤트로 받아 둔 종목의 사본. `account`는 기준가, `order`는 상장 여부를 갖는다 |
| 주문 | `Order` · `OrderId` | 사용자의 매수 · 매도 요청 하나. `order-service`가 상태를 갖는다. `OrderId`는 서버가 만드는 소문자 UUID |
| 멱등 키 | `IdempotencyKey` | 주문 요청의 `Idempotency-Key` 헤더 값. 비어 있지 않은 64자 이하 문자열. (`userId`, 키)가 주문 하나를 가리킨다 |
| 주문 전이 기록 | `OrderEvent` · `OrderEventType` (`PLACED` · `HOLD_PLACED` · `HOLD_REJECTED` · `TRADE_EXECUTED` · `CANCEL_REQUESTED` · `ORDER_CANCELLED`) | 주문 상태를 바꾼 원인을 한 줄씩 적은 기록 (§5.3) |
| 매수 · 매도 | `Side` (`BUY` · `SELL`) | |
| 주문 유형 | `OrderType` (`LIMIT` · `MARKET`) | M1은 `LIMIT`만 |
| 수량 | `Quantity` | 주식 수(주). 0 이상이다. 주문 수량은 0보다 커야 한다 |
| 금액 | `Amount` | 돈의 양(원). 0 이상이다. 현금 잔고 · 묶인 대금 · 매입 원가가 이 타입이다 |
| 주문 수량 | `quantity` | 처음 낸 수량 |
| 체결 수량 · 미체결 수량 | `filledQuantity` · `remainingQuantity` | `quantity = filled + remaining + cancelled` |
| 대금 묶기 | `OrderHold` | 주문 하나에 묶인 현금(매수) 또는 주식(매도). `account-service`가 갖는다 |
| 묶기 거절 사유 | `HoldRejectReason` (`INSUFFICIENT_CASH` · `INSUFFICIENT_QUANTITY` · `ACCOUNT_NOT_OPENED`) | 대금 묶기가 거절된 까닭. 주문의 `reject_reason`에 이름 그대로 남는다 |
| 호가창 | `OrderBook` | 종목 하나의 미체결 지정가 주문 모음. `engine-service` 메모리 + DB |
| 호가 한 줄 | `BookLevel` | 한 가격에 걸린 미체결 수량의 합(`price`, `quantity`). 매수 쪽은 `bids`, 매도 쪽은 `asks` |
| 호가 주문 | `BookOrder` | 호가창에 올라간 주문의 엔진 쪽 사본 |
| 엔진 시퀀스 | `EngineSequence` · `sequence` | 종목마다 엔진이 매기는 단조 증가 번호. 시간 우선순위와 체결 ID의 근거 |
| 체결 | `Trade` · `TradeId` | 매수 주문 하나와 매도 주문 하나가 한 가격 · 한 수량으로 맞은 것. `TradeId = <symbol>-<sequence>` |
| maker · taker | `makerSide` | 체결에서 호가창에 먼저 있던 주문이 maker, 들어와 맞은 주문이 taker다. `makerSide`는 maker의 `Side` |
| 체결가 | `tradePrice` | maker 주문의 가격 |
| 현재가 | `lastPrice` | 그 종목의 마지막 체결가 |
| 시세 | `Quote` | 종목 하나의 현재가와 당일 시가 · 고가 · 저가 · 거래량. 첫 체결 때 생긴다 |
| 캔들 | `Candle` | 1분 단위 시가 · 고가 · 저가 · 종가 · 거래량 |
| 호가 스냅샷 | `BookSnapshot` | `stock-service`가 `engine.book.changed`로 받아 둔 상위 10호가 |
| 봇 | `Bot` | `bot-service`가 돌리는 시장 참여자. 일반 회원으로 가입해 gateway API로 주문한다 |
| 전략 | `BotStrategy` | 봇이 다음 주문을 정하는 순수 함수 |

여러 서비스가 같은 뜻으로 쓰는 값은 `libs/contracts`의 `vo`에 타입으로 둔다. 원시 타입(`String` · `Long`)을 그대로 싣지 않는다.

| 값 타입 | 감싼 값 | 생성 때 검증 |
|---|---|---|
| `UserId` | 문자열 | 비어 있지 않다 |
| `Symbol` | 문자열 | 대문자 영숫자 2~8자 |
| `OrderId` | 문자열 | 소문자 UUID |
| `TradeId` | 문자열 | `<symbol>-<sequence>` |
| `Price` | `Long` 원 | `> 0` |
| `TickSize` | `Long` 원 | `> 0`. `TickSize.of(price)`로 얻는다 |
| `Quantity` | `Long` 주 | `>= 0` |
| `Amount` | `Long` 원 | `>= 0` |
| `EngineSequence` | `Long` | `>= 1` |
| `BookLevel` | `Price` + `Quantity` | 수량 `> 0` |
| `Side` · `OrderType` · `HoldRejectReason` | enum | 이름 그대로 |

이벤트 페이로드와 각 서비스의 도메인이 이 타입을 쓴다. JSON과 DB 컬럼에서는 감싼 값 그대로(문자열 · 정수)다. 값 타입끼리의 계산(`Price × Quantity → Amount`, 수량 · 금액의 덧셈 · 뺄셈 · 비교)은 값 타입이 갖고, 결과가 범위를 벗어나면 만들어지지 않는다. 한 서비스 안에서만 쓰는 값도 그 서비스의 `domain/<agg>/vo`에 값 타입으로 둔다.

## 4. 서비스 경계

```mermaid
flowchart LR
  USER(("사용자")) --> GW["api-gateway<br/>JWT 검증 (ES256)"]
  BOT["bot-service<br/>시장 참여자"] --> GW

  subgraph CORE["trading MSA"]
    US["user-service<br/>회원 · 로그인 · 토큰 발급"]
    AC["account-service<br/>현금 · 보유 · 대금 묶기 · 정산"]
    OR["order-service<br/>주문 접수 · 상태"]
    EN["engine-service<br/>호가창 · 매칭"]
    ST["stock-service<br/>종목 · 현재가 · 캔들 · 호가"]
  end

  GW -- "가입 · 로그인" --> US
  GW -- "계좌 조회" --> AC
  GW -- "주문 · 취소 · 조회" --> OR
  GW -- "종목 · 시세 조회" --> ST

  US -- "user.user.registered" --> AC
  ST -- "stock.listing.listed" --> AC
  ST -- "stock.listing.listed" --> OR
  OR -- "order.order.placed" --> AC
  AC -- "account.hold.placed / rejected" --> OR
  OR -- "order.order.submitted · order.cancel.requested" --> EN
  EN -- "engine.trade.executed" --> AC
  EN -- "engine.trade.executed" --> OR
  EN -- "engine.trade.executed" --> ST
  EN -- "engine.order.cancelled" --> AC
  EN -- "engine.order.cancelled" --> OR
  EN -- "engine.book.changed" --> ST
```

| 모듈 | DB | 소유하는 것 | 다른 서비스에서 받아 사본으로 갖는 것 |
|---|---|---|---|
| `api-gateway` | - | 라우팅, JWT 검증, `X-User-*` 주입 | - |
| `user-service` | `trading_user` | 회원, 비밀번호 해시, 토큰 발급 | - |
| `account-service` | `trading_account` | **현금 · 보유 수량 · 매입 원가 · 대금 묶기** | 상장 종목(시작 주식 지급용) |
| `order-service` | `trading_order` | **주문과 주문 상태** | 상장 종목(상장 여부 검증용) |
| `engine-service` | `trading_engine` | **호가창, 엔진 시퀀스, 체결 기록** | - |
| `stock-service` | `trading_stock` | **종목 마스터**, 현재가 · 캔들 · 호가 스냅샷 | - |
| `bot-service` | - | 봇 설정과 메모리 상태뿐. 돈 · 주문을 갖지 않는다 | - |

**경계 원칙**

1. **다른 서비스의 상태를 바꾸는 일은 Kafka로만 한다.** 서비스 사이 HTTP는 조회뿐이다. M1에는 서비스 간 HTTP 조회도 없다. 필요한 값은 이벤트로 받아 사본으로 둔다.
2. **돈과 주식 수량은 `account-service` 한 곳만 바꾼다.** 엔진은 체결을 기록할 뿐 잔고를 모른다.
3. **주문 상태는 `order-service` 한 곳만 바꾼다.** 엔진의 `BookOrder`는 호가창을 위한 사본이고, 사용자에게 보이는 상태는 `order-service`의 것이다.
4. **호가창과 체결은 `engine-service` 한 곳만 만든다.** 종목 하나의 주문은 한 파티션에 모여 한 줄로 처리된다.
5. **봇은 특권이 없다.** 사람과 같은 gateway API로 가입 · 로그인 · 주문한다. 내부 지름길이 없다.
6. **사용자 인증은 gateway 한 곳**이다 ([ADR-0004](../adr/0004-jwt-es256-gateway-verification.md)).

## 5. 데이터

제약 이름 · 컬럼 타입은 마이그레이션(`infra/db/<svc>/V*.sql`)에서 정한다. 여기서는 표와 불변식만 적는다. 모든 DB에 `processed_event` · `outbox`(V1)가 있다.

### 5.1 `trading_user`

| 표 | 주요 컬럼 | 불변식 |
|---|---|---|
| `app_user` | `user_id`, `email`, `password_hash`, `display_name`, `status`, `created_at` | `email` UNIQUE(소문자 정규화). 상태 `ACTIVE` → `SUSPENDED` |
| `user_event` | `user_id`, `seq`, `event_type`, `occurred_at` | append-only. PK (`user_id`, `seq`), `seq`는 회원마다 1부터. `event_type`은 `REGISTERED` · `SUSPENDED` |

- `user_id`는 서버가 만드는 소문자 UUID 문자열이다. `email`은 앞뒤 공백을 떼고 소문자로 바꿔 저장한다. 비밀번호 해시는 Argon2id(Spring Security `Argon2PasswordEncoder`).

### 5.2 `trading_account`

| 표 | 주요 컬럼 | 불변식 |
|---|---|---|
| `account` | `user_id`, `available_cash`, `reserved_cash`, `opened_at`, `version` | PK `user_id`. `available_cash >= 0`, `reserved_cash >= 0` (CHECK) |
| `holding` | `user_id`, `symbol`, `available_quantity`, `reserved_quantity`, `cost_basis` | PK (`user_id`, `symbol`). 수량 · 원가 `>= 0`. 수량 합이 0이면 `cost_basis = 0` |
| `order_hold` | `order_id`, `user_id`, `symbol`, `side`, `limit_price`, `held_quantity`, `remaining_quantity`, `cancelled_quantity`, `held_amount`, `status` | PK `order_id`. 상태 `HELD` → `RELEASED` · `SETTLED`. `remaining_quantity`가 0이 될 때만 `HELD`를 떠난다. 매수는 `held_amount = limit_price × remaining_quantity`를 늘 지킨다 |
| `listing_copy` | `symbol`, `reference_price`, `listed_at` | 시작 주식 지급용 사본 |
| `account_event` | `user_id`, `seq`, `event_type`, `cash_delta`, `symbol`, `quantity_delta`, `ref_id`, `occurred_at` | append-only 원장. PK (`user_id`, `seq`), `seq`는 계좌마다 1부터. (`event_type`, `ref_id`, `user_id`) UNIQUE. 종류와 델타는 아래 "원장" 표 |

**원장 (`account_event`)**

`cash_delta` · `quantity_delta`는 **총량(가능 + 묶임)의 변화**다. 가능과 묶임 사이를 옮기기만 하는 일은 0이다.

| `event_type` | 언제 | `cash_delta` | `symbol` · `quantity_delta` | `ref_id` |
|---|---|---|---|---|
| `GRANT` | 시드 지급 (현금 한 줄 + 종목마다 한 줄) | 현금 줄은 `+시드`, 주식 줄은 0 | 현금 줄은 `symbol` 없음 · 0, 주식 줄은 종목 · `+수량` | 현금 줄은 `userId`, 주식 줄은 `symbol` |
| `HOLD` | 대금 묶기 | 0 | 주문의 종목 · 0 | `orderId` |
| `RELEASE` | 취소로 묶인 대금 해제 | 0 | 주문의 종목 · 0 | `orderId` |
| `BUY` | 체결의 매수 쪽 정산 | `-(trade_price × q)` | 종목 · `+q` | `tradeId` |
| `SELL` | 체결의 매도 쪽 정산 | `+(trade_price × q)` | 종목 · `-q` | `tradeId` |

- 한 계좌의 `cash_delta` 합은 `available_cash + reserved_cash`, 종목별 `quantity_delta` 합은 `available_quantity + reserved_quantity`와 같다.
- `GRANT`가 아닌 줄의 델타를 모든 계좌에 걸쳐 더하면 현금도 종목별 수량도 0이다. 총량 보존(§9-1)을 원장만으로 확인할 수 있다.
- 자기 체결은 같은 `tradeId`로 `BUY` 한 줄과 `SELL` 한 줄이 같은 계좌에 남는다.

- 잔고 변경은 조건부 UPDATE(`available_cash >= :amount`) 하나로 하고, `account_event`와 **같은 트랜잭션**에 쓴다. 못 바꾸면 거절이지 음수가 아니다.
- **`account_event.seq`는 계좌 행을 잠근 뒤 매긴다.** 계좌 개설이 아닌 트랜잭션이 원장 줄을 쓸 때는 먼저 그 계좌의 `account` 행을 UPDATE한다. 현금이 바뀌면 조건부 UPDATE에, 바뀌지 않으면(매도 묶기 · 매도자 정산 · 매도 해제) 그 행만 골라 `version = version + 1`을 건다. 이 UPDATE가 행 잠금을 잡아 같은 계좌의 쓰기가 줄을 선다. 잠금을 잡은 뒤 그 계좌의 `max(seq) + 1`부터 줄마다 1씩 쓴다. 조건이 맞지 않아 0행이 바뀌면 거절이고 원장 줄도 쓰지 않는다. 계좌 개설은 `account` 행을 넣는 트랜잭션에서 `GRANT` 줄에 1부터 매긴다.
- `version`은 계좌 행이 바뀐 횟수다. `seq`와 같은 값이라고 기대하지 않는다 (개설 때 0이고, 한 트랜잭션이 원장 여러 줄을 써도 1만 오른다).
- `order_hold`는 체결(`engine.trade.executed`)과 취소(`engine.order.cancelled`)가 각각 `remaining_quantity`를 줄인다. 0이 되면 끝나고, 끝 상태는 `cancelled_quantity > 0`이면 `RELEASED`, 아니면 `SETTLED`다. 0이 되기 전에는 취소를 받았어도 `HELD`에 머문다.
- 두 이벤트는 토픽이 달라 어느 쪽이 먼저 올지 모른다 (§7). 체결의 정산 금액과 취소의 해제 금액은 각자의 수량만으로 정해지고 서로를 보지 않으므로, 어느 순서로 처리해도 잔고 · 보유 · `order_hold`의 끝 상태가 같다 ([ADR-0006](../adr/0006-engine-output-order-absorbed-by-quantity.md)).

### 5.3 `trading_order`

| 표 | 주요 컬럼 | 불변식 |
|---|---|---|
| `orders` | `order_id`, `user_id`, `idempotency_key`, `symbol`, `side`, `type`, `price`, `quantity`, `filled_quantity`, `cancelled_quantity`, `status`, `reject_reason`, `created_at`, `updated_at` | (`user_id`, `idempotency_key`) UNIQUE. `filled + cancelled <= quantity` |
| `order_event` | `order_id`, `seq`, `event_type`, `ref_id`, `occurred_at` | append-only 상태 전이 로그. PK (`order_id`, `seq`), `seq`는 주문마다 1부터. (`order_id`, `event_type`, `ref_id`) UNIQUE. 종류는 아래 "주문 전이 기록" 표 |
| `listing_copy` | `symbol`, `status` | 주문 검증용 사본. `status`는 `LISTED` · `DELISTED` |

- `order_id`는 서버가 만드는 소문자 UUID 문자열이다 (`user_id`와 같다). 계약에서는 `OrderId`다. `eventId`가 `processed_event.event_id`(64자)에 들어간다.

**주문 전이 기록 (`order_event`)**

`event_type`은 전이를 일으킨 원인의 이름이다. 상태가 바뀌지 않아도(예: `CANCEL_REQUESTED`에 머무는 체결) 한 줄을 남긴다.

| `event_type` | 원인 | `ref_id` |
|---|---|---|
| `PLACED` | 주문 접수 | `orderId` |
| `HOLD_PLACED` | `account.hold.placed` | `orderId` |
| `HOLD_REJECTED` | `account.hold.rejected` | `orderId` |
| `TRADE_EXECUTED` | `engine.trade.executed` 한 건 | `tradeId` |
| `CANCEL_REQUESTED` | 사용자의 취소 요청 | `orderId` |
| `ORDER_CANCELLED` | `engine.order.cancelled` | `orderId` |

**주문 상태**

```mermaid
stateDiagram-v2
  [*] --> PENDING: 접수
  PENDING --> REJECTED: account.hold.rejected
  PENDING --> OPEN: account.hold.placed (order.order.submitted 발행)
  OPEN --> PARTIALLY_FILLED: 일부 체결
  OPEN --> FILLED: 전부 체결
  PARTIALLY_FILLED --> FILLED: 나머지 체결
  OPEN --> CANCEL_REQUESTED: 취소 요청
  PARTIALLY_FILLED --> CANCEL_REQUESTED: 취소 요청
  CANCEL_REQUESTED --> CANCEL_REQUESTED: 체결 · 취소를 받았지만 filled + cancelled < quantity
  CANCEL_REQUESTED --> CANCELLED: filled + cancelled = quantity, cancelled > 0
  CANCEL_REQUESTED --> FILLED: 취소가 닿기 전에 전부 체결 (filled = quantity)
  REJECTED --> [*]
  FILLED --> [*]
  CANCELLED --> [*]
```

- `PENDING` 상태의 주문은 취소할 수 없다 (409 `ORDER_NOT_CANCELLABLE`). 대금 묶기 결과가 오기 전에는 엔진에 올라가지 않았기 때문이다.
- `CANCEL_REQUESTED`에서도 체결 이벤트는 받는다. 엔진에 취소가 닿기 전에 체결될 수 있다.
- **종료는 상태가 아니라 수량으로 판단한다.** `filled_quantity + cancelled_quantity = quantity`가 될 때만 종료 상태(`FILLED` · `CANCELLED`)로 간다. `cancelled_quantity > 0`이면 `CANCELLED`, 아니면 `FILLED`다.
- `engine.order.cancelled`를 받으면 `cancelled_quantity`를 적는다. 로컬 `filled_quantity`가 이벤트의 `filledQuantity`와 같으면 곧바로 `CANCELLED`, 작으면 `CANCEL_REQUESTED`에 머물며 늦게 오는 체결을 기다린다. 그 체결로 합이 `quantity`가 되면 `CANCELLED`. 로컬 값이 이벤트 값보다 클 수는 없다 (엔진은 취소한 주문을 더 체결하지 않는다).
- 체결과 취소는 토픽이 달라 순서가 뒤바뀔 수 있다 (§7). 위 규칙 때문에 `CANCELLED` 뒤에 체결이 오는 경로는 없다. 종료 상태가 되면 그 주문에 남은 엔진 이벤트가 없다 ([ADR-0006](../adr/0006-engine-output-order-absorbed-by-quantity.md)).

### 5.4 `trading_engine`

| 표 | 주요 컬럼 | 불변식 |
|---|---|---|
| `book_order` | `order_id`, `symbol`, `user_id`, `side`, `price`, `quantity`, `remaining_quantity`, `cancelled_quantity`, `sequence`, `status` | PK `order_id`. 상태 `OPEN` → `FILLED` · `CANCELLED`. `remaining > 0` ⇔ `OPEN`. 취소는 남은 수량 전부를 `cancelled_quantity`로 옮긴다. (`symbol`, `sequence`) UNIQUE |
| `trade` | `trade_id`, `symbol`, `sequence`, `price`, `quantity`, `buy_order_id`, `sell_order_id`, `buyer_user_id`, `seller_user_id`, `maker_side`, `executed_at` | PK `trade_id`. append-only. (`symbol`, `sequence`) UNIQUE |
| `symbol_sequence` | `symbol`, `last_sequence` | 종목마다 단조 증가 |
| `cancel_request` | `order_id`, `symbol`, `requested_at` | 주문보다 먼저 도착한 취소 요청 (§8.3) |

- **엔진에 도착한 주문은 모두 `book_order`에 한 행을 남긴다.** 들어오자마자 전부 체결된 주문은 `FILLED`, 먼저 온 취소 때문에 호가창에 오르지 못한 주문은 `CANCELLED`(`cancelled_quantity = quantity`)다. 취소 요청이 왔을 때 행이 있으면 이미 도착한 주문이고, 없으면 아직 오지 않은 주문이다 (§8.3).
- 체결 수량은 `quantity - remaining_quantity - cancelled_quantity`다. 엔진에서도 `filled + cancelled + remaining = quantity`가 성립한다 (§9-5).
- 메모리 호가창은 `book_order`의 `OPEN` 행과 같다. 기동 때와 트랜잭션 실패 때 이 표에서 다시 만든다 ([ADR-0005](../adr/0005-matching-engine-state.md)).

### 5.5 `trading_stock`

| 표 | 주요 컬럼 | 불변식 |
|---|---|---|
| `listing` | `symbol`, `name`, `reference_price`, `status`, `listed_at`, `image_path` | PK `symbol`. `reference_price`는 그 가격대 호가 단위의 배수(CHECK). `image_path`는 NULL 이거나 `/listings/<symbol>.webp` 모양(CHECK). 상태 `REGISTERED` → `LISTED` → `DELISTED`. 시드는 마이그레이션이 `REGISTERED`로 넣는다 |
| `quote` | `symbol`, `last_price`, `last_trade_id`, `day_open`, `day_high`, `day_low`, `day_volume`, `trading_date` | 체결 이벤트로만 갱신. `last_trade_id`보다 오래된 체결은 무시 |
| `candle_1m` | `symbol`, `bucket_start`, `open`, `high`, `low`, `close`, `volume` | PK (`symbol`, `bucket_start`) |
| `book_snapshot` | `symbol`, `sequence`, `bids`, `asks` | 매수 · 매도 상위 10호가(JSON). 더 큰 `sequence`만 덮어쓴다 |

- 시드 종목은 가상 종목 50개이고 기준가는 1,070원부터 312,000원까지 여러 가격대에 걸친다. 목록은 `infra/db/stock/V2__listing.sql`(10개)과 `V4__more_listings.sql`(40개)이 정본이다.
- 대표 이미지는 경로만 `listing.image_path`에 둔다(`V3__listing_image.sql`). 그림 파일은 `stock-service`가 갖지 않고 콘솔의 정적 파일이다(ADR-0008). `GET /api/stocks` · `GET /api/stocks/{symbol}` 응답에 `imagePath`(없으면 `null`)로 싣는다. `stock.listing.listed.v1`에는 싣지 않는다 (받는 쪽인 account · order 가 쓰지 않는다).

## 6. 진입점 API (gateway 뒤)

모든 요청은 `Authorization: Bearer <JWT>`가 필요하다. 가입 · 로그인과 종목 조회만 예외다. 서비스는 `X-User-Id`만 믿는다.

API 버전은 요청 헤더 `X-API-Version`으로 고른다 (ADR-0012). 아래 표는 버전 `1`이다.

- 헤더가 없으면 버전 `1`이다. 값은 정수 하나다.
- 경로에는 버전을 넣지 않는다. 같은 경로의 다른 버전은 헤더로만 구별한다.
- 서비스가 지원하지 않는 버전은 400 `BAD_REQUEST`다 (아래 프레임워크 오류 규칙).
- gateway는 이 헤더를 해석하지 않고 그대로 서비스에 넘긴다.

| 서비스 | 요청 | 내용 | 실패 |
|---|---|---|---|
| user | `POST /api/auth/signup` | 본문 `email`, `password`, `displayName`. 201 `userId` | 형식 400 `INVALID_SIGNUP`, 중복 409 `EMAIL_TAKEN` |
| user | `POST /api/auth/login` | 본문 `email`, `password`. 200 `accessToken`, `expiresAt` | 401 `INVALID_CREDENTIALS` (어느 쪽이 틀렸는지 말하지 않는다) |
| user | `GET /api/users/me` | 내 회원 정보 | |
| account | `GET /api/accounts/me` | 현금(가능 · 묶임), 보유 종목(수량, 원가, 평균 단가) | 계좌 개설 전 404 `ACCOUNT_NOT_OPENED` |
| account | `GET /api/accounts/me/ledger?cursor=` | 내 원장(`account_event`) | |
| order | `POST /api/orders` + `Idempotency-Key` | 본문 `symbol`, `side`, `type=LIMIT`, `price`, `quantity`. **202** `orderId`, `status=PENDING` | 형식 · 호가 단위 400 `INVALID_ORDER`, 없는 종목 404 `LISTING_NOT_FOUND`, 같은 키 다른 본문 422 `IDEMPOTENCY_KEY_REUSED` |
| order | `DELETE /api/orders/{orderId}` | 취소 요청. 202 `status=CANCEL_REQUESTED` | 남의 주문 · 없는 주문 404 `ORDER_NOT_FOUND`, `PENDING` · 끝난 주문 409 `ORDER_NOT_CANCELLABLE` |
| order | `GET /api/orders?status=&symbol=&cursor=` | 내 주문 목록 | |
| order | `GET /api/orders/{orderId}` | 주문 한 건(체결 수량 포함) | 남의 주문 · 없는 주문 404 `ORDER_NOT_FOUND` |
| stock | `GET /api/stocks` | 상장 종목 목록 + 현재가 | |
| stock | `GET /api/stocks/{symbol}` | 종목 한 건 + 현재가 · 당일 시고저 · 거래량 | 404 `LISTING_NOT_FOUND` |
| stock | `GET /api/stocks/{symbol}/candles?from=&to=` | 1분 캔들 | 범위 400 |
| stock | `GET /api/stocks/{symbol}/orderbook` | 상위 10호가 스냅샷 | |

- 주문은 **202로 접수만** 한다. 체결 여부는 조회로 본다. 대금 묶기는 다른 서비스의 일이라 동기로 기다리지 않는다.
- 남의 주문은 403이 아니라 404로 답한다. 주문 ID의 존재를 알리지 않는다.
- 가입 · 로그인 경로는 gateway에서 인증을 건너뛰는 유일한 쓰기 경로다.
- 프레임워크가 status를 정해 던진 오류(없는 경로, 메서드 불일치, 본문 파싱 실패 등)는 그 status 그대로 답한다. 본문은 다른 실패와 같은 `error.code` · `error.message`이고, 에러코드는 서비스 에러코드가 아니라 HTTP status 이름이다. 프레임워크가 붙인 사유(예외 메시지, 파싱 위치)는 응답에 싣지 않는다.

| status | 에러코드 | 메시지 |
|---|---|---|
| 400 | `BAD_REQUEST` | 요청 형식이 잘못됐다 |
| 404 | `NOT_FOUND` | 요청한 경로가 없다 |
| 405 | `METHOD_NOT_ALLOWED` | 허용하지 않는 메서드다 (`Allow` 헤더를 함께 싣는다) |
| 406 | `NOT_ACCEPTABLE` | 응답 형식을 맞출 수 없다 |
| 415 | `UNSUPPORTED_MEDIA_TYPE` | 지원하지 않는 본문 형식이다 |
| 그 밖의 4xx | HTTP status 이름. 이름이 없는 값은 `HTTP_<숫자>` | 요청을 처리할 수 없다 |
| 5xx | `INTERNAL_ERROR` | 내부 오류가 발생했다 |

## 7. 이벤트 계약

토픽 이름은 `<context>.<subject>.<event>.v<N>`, 값은 JSON envelope(`eventId`, `eventType`, `schemaVersion`, `occurredAt`, `producer`, `payload`)다. DB 변경과 함께 나가는 이벤트는 **전부 outbox를 거친다.** relay는 `id` 순으로 보내고 실패하면 건너뛰지 않고 멈춘다 ([ADR-0007](../adr/0007-outbox-relay.md)). 상수는 `TradingTopics`, 페이로드는 `libs/contracts`의 `<Event>V1`.

`eventId`는 `libs/contracts`의 `EventIds`가 아래 표의 규칙으로 만든다. 접두사는 `EventIds` 한 곳에만 있고, 페이로드와 서비스는 접두사를 따로 적지 않고 `EventIds`를 부른다. 모든 `eventId`는 `processed_event.event_id`(64자)에 들어가야 한다.

소비자의 멱등 기록 `processed_event(consumer, event_id)`의 `consumer`는 `<서비스 이름>.<리스너 이름>`이다 (예: `order-service.listing-listed`, `account-service.order-placed`). 리스너 이름은 소비하는 토픽의 `<subject>-<event>`다. 같은 서비스 안의 리스너끼리 겹치지 않고, 한 번 정한 값은 바꾸지 않는다 (바꾸면 이미 처리한 이벤트를 다시 처리한다). 값은 그 리스너의 핸들러에 상수 하나로 둔다.

| 토픽 | 파티션 | 발행 | 소비 | 키 | `eventId` | payload 요지 |
|---|---|---|---|---|---|---|
| `user.user.registered.v1` | 3 | user | account | `userId` | `user-registered:<userId>` | `userId`, `registeredAt` |
| `stock.listing.listed.v1` | 3 | stock | account, order | `symbol` | `listing-listed:<symbol>` | `symbol`, `name`, `referencePrice`, `listedAt` |
| `order.order.placed.v1` | 6 | order | account | `userId` | `order-placed:<orderId>` | `orderId`, `userId`, `symbol`, `side`, `type`, `price`, `quantity` |
| `account.hold.placed.v1` | 6 | account | order | `userId` | `hold-placed:<orderId>` | `orderId`, `userId`, `side`, `heldAmount`(매수만, 원), `heldQuantity`(매도만, 주). 해당하지 않는 쪽은 `null` |
| `account.hold.rejected.v1` | 6 | account | order | `userId` | `hold-rejected:<orderId>` | `orderId`, `userId`, `reason`(`INSUFFICIENT_CASH` · `INSUFFICIENT_QUANTITY` · `ACCOUNT_NOT_OPENED`) |
| `order.order.submitted.v1` | 6 | order | engine | `symbol` | `order-submitted:<orderId>` | `orderId`, `userId`, `symbol`, `side`, `type`, `price`, `quantity` |
| `order.cancel.requested.v1` | 6 | order | engine | `symbol` | `cancel-requested:<orderId>` | `orderId`, `symbol`, `requestedAt` |
| `engine.trade.executed.v1` | 6 | engine | account, order, stock | `symbol` | `trade-executed:<tradeId>` | `tradeId`, `symbol`, `sequence`, `price`, `quantity`, `buyOrderId`, `sellOrderId`, `buyerUserId`, `sellerUserId`, `makerSide`, `executedAt` |
| `engine.order.cancelled.v1` | 6 | engine | account, order | `symbol` | `order-cancelled:<orderId>` | `orderId`, `userId`, `symbol`, `side`, `cancelledQuantity`, `filledQuantity`(취소 시점까지 엔진에서 그 주문이 체결된 누적 수량), `sequence` |
| `engine.book.changed.v1` | 6 | engine | stock | `symbol` | `book-changed:<symbol>-<sequence>` | `symbol`, `sequence`(이 변경을 만든 엔진 시퀀스), `bids`(매수 상위 10호가, 높은 가격부터), `asks`(매도 상위 10호가, 낮은 가격부터). 한 줄은 `BookLevel`(`price`, `quantity`)이고 쪽마다 가격이 겹치지 않는다. 비면 빈 배열 |

**파티션 키의 이유**

- 계좌를 바꾸는 요청(`order.placed`)은 `userId`로 묶는다. 한 사람의 주문은 순서대로 묶인다.
- 엔진으로 가는 것과 엔진에서 나오는 것은 `symbol`로 묶는다. 한 종목의 주문 · 취소 · 체결이 한 파티션에서 순서대로 처리된다.
- `account-service`는 `userId` 파티션(대금 묶기)과 `symbol` 파티션(정산)을 함께 받는다. 같은 계좌 행을 두 리스너가 바꿀 수 있어서, 잔고 변경은 조건부 UPDATE와 CHECK 제약으로 지킨다 (§9-2). 순서가 꼬일 수 없는 이유: 엔진은 `hold.placed` 뒤에 나온 `order.submitted`만 받으므로, 어떤 주문의 체결 · 취소도 그 주문의 대금 묶기보다 늦다.
- `order.order.submitted`와 `order.cancel.requested`는 토픽이 달라 같은 키여도 순서가 보장되지 않는다. 엔진이 이를 흡수한다 (§8.3).
- 엔진에서 나오는 `engine.trade.executed`와 `engine.order.cancelled`도 토픽이 달라, 엔진이 체결(seq 10) → 취소(seq 11) 순으로 냈어도 소비자는 취소를 먼저 받을 수 있다. 소비자가 수량으로 흡수한다. `order-service`는 `filled + cancelled = quantity`일 때만 종료하고 (§5.3), `account-service`는 `remaining_quantity`가 0일 때만 `order_hold`를 끝낸다 (§5.2). `stock-service`는 `last_trade_id` · `sequence`로 흡수한다 (§5.5). 토픽을 하나로 합치지 않는 이유는 [ADR-0006](../adr/0006-engine-output-order-absorbed-by-quantity.md).
- **파티션 수는 늘리지 않는다.** 위 숫자는 `TradingTopics.PARTITIONS`가 정본이고, 거기서 만든 `infra/kafka/topics.txt`를 `create-topics.sh`가 읽어 만든다.

필드는 추가만 한다. 삭제 · 의미 변경은 `v{N+1}` 토픽. enum 값(`HoldRejectReason` 등)을 더하는 것은 옛 소비자가 읽지 못하므로 하위 호환이 아니다. 값을 더할 때는 소비자를 먼저 배포한다.

**DLT.** 소비하는 토픽마다 `{topic}.DLT`를 원본과 같은 파티션 수로 `create-topics.sh`가 원본과 함께 만든다. spring-kafka의 `DeadLetterPublishingRecoverer`가 원본과 같은 파티션 번호로 보내기 때문이다. 서비스는 기동 때 `RequiredTopics`로 소비하는 토픽과 그 DLT의 파티션 수를 함께 검증한다. DLT에는 재시도해도 결과가 같은 레코드 오류(역직렬화 실패, 계약 위반)만 `DefaultErrorHandler`의 지수 백오프 뒤에 간다. DB · 브로커 같은 인프라 장애는 DLT로 보내지 않고, ack하지 않은 채 재시도한다 (§9-10).

## 8. 흐름

### 8.1 가입 → 계좌 개설 → 시드 지급

```mermaid
sequenceDiagram
  participant U as 사용자/봇
  participant US as user
  participant AC as account
  U->>US: POST /api/auth/signup
  US->>US: app_user + outbox (한 트랜잭션)
  US-->>U: 201 userId
  US-)AC: user.user.registered.v1
  AC->>AC: account(현금 시드) + 상장 종목마다 holding(시작 주식) + account_event(GRANT) + processed_event (한 트랜잭션)
```

- 시드는 **현금 10,000,000원 + 상장 종목마다 100주**다. 시작 주식의 `costBasis`는 `referencePrice × 100`. 값은 `config-repo/account-service.yml`에 둔다.
- 계좌를 연 뒤 상장된 종목은 이미 있는 계좌에 주지 않는다.
- 상장: `stock-service`가 `REGISTERED` 종목을 찾아 `LISTED`로 바꾸고 `stock.listing.listed.v1`을 outbox에 같은 트랜잭션으로 넣는다. 마이그레이션은 행만 넣고 이벤트를 만들지 않는다. 상장은 `stock-service`가 기동을 마쳤을 때 한 번 실행한다. `REGISTERED`가 없으면 아무것도 하지 않는다. 종목을 더하려면 마이그레이션을 더하고 재기동한다.

### 8.2 주문 → 대금 묶기 → 호가창 → 체결 → 정산

```mermaid
sequenceDiagram
  participant U as 사용자
  participant OR as order
  participant AC as account
  participant EN as engine
  participant ST as stock
  U->>OR: POST /api/orders (Idempotency-Key)
  OR->>OR: orders(PENDING) + outbox (한 트랜잭션)
  OR-->>U: 202 PENDING
  OR-)AC: order.order.placed.v1
  alt 잔고 충분
    AC->>AC: available→reserved 조건부 이동 + order_hold(HELD) + account_event + outbox
    AC-)OR: account.hold.placed.v1
    OR->>OR: PENDING → OPEN + outbox
    OR-)EN: order.order.submitted.v1
    EN->>EN: 매칭(순수 함수) + book_order · trade · symbol_sequence + outbox (한 트랜잭션)
    EN-)AC: engine.trade.executed.v1
    EN-)OR: engine.trade.executed.v1
    EN-)ST: engine.trade.executed.v1 · engine.book.changed.v1
    AC->>AC: 매수자 · 매도자 정산 (한 트랜잭션)
    OR->>OR: filled_quantity 증가, 상태 전이
    ST->>ST: quote · candle_1m 갱신
  else 잔고 부족
    AC-)OR: account.hold.rejected.v1
    OR->>OR: PENDING → REJECTED
  end
```

**대금 묶기 (account, 한 트랜잭션)**

- 매수: `held_amount = price × quantity`. `available_cash -= held_amount`, `reserved_cash += held_amount` (조건 `available_cash >= held_amount`).
- 매도: `available_quantity -= quantity`, `reserved_quantity += quantity` (조건 `available_quantity >= quantity`).
- 조건이 맞지 않으면 아무것도 바꾸지 않고 `hold.rejected`를 outbox에 넣는다. 거절도 멱등 기록을 남긴다.

**매칭 (engine, 순수 함수)**

`match(book: OrderBook, incoming: BookOrder, nextSequence: EngineSequence, executedAt: Instant): MatchResult(book', trades, incoming', makers', lastSequence)`

- **들어온 주문은 도착하자마자 시퀀스 하나를 받는다** (`incoming.sequence`). 이것이 시간 우선순위다. 체결은 그 다음 번호(`nextSequence`)부터 쓴다.
- 반대편 최우선 호가부터 가격이 맞는 동안(`매수가 >= 매도가`) 체결한다. 체결가는 maker의 가격.
- 체결마다 시퀀스를 하나씩 쓴다. `tradeId = <symbol>-<sequence>`.
- 남은 수량은 도착 때 받은 `sequence` 그대로 호가창에 오른다. 전부 체결되면 호가창에 오르지 않는다.
- 결과에는 바뀐 maker 주문(`makers'`)과 마지막으로 쓴 시퀀스(`lastSequence`)가 함께 나온다. 체결이 없으면 `incoming.sequence`다. 취소도 시퀀스 하나를 쓴다 (`engine.order.cancelled`의 `sequence`).
- 시계는 쓰지 않는다. `executedAt`은 핸들러가 `Clock`에서 읽어 넘긴다.

**정산 (account, 체결 하나 = 한 트랜잭션)**

| 쪽 | 현금 | 주식 | 대금 묶기 |
|---|---|---|---|
| 매수자 | `reserved_cash -= limit_price × q`, `available_cash += (limit_price - trade_price) × q` | `available_quantity += q`, `cost_basis += trade_price × q` | `remaining_quantity -= q`, 0이 되면 끝 (§5.2) |
| 매도자 | `available_cash += trade_price × q` | `reserved_quantity -= q`, `cost_basis -= removed` (§2) | `remaining_quantity -= q`, 0이 되면 끝 (§5.2) |

- 매수자는 자기 지정가로 묶었고 그보다 싸게 체결될 수 있다. 차액은 체결 때 바로 돌려준다.
- 한 체결의 매수자 · 매도자 정산은 한 트랜잭션이다. 둘 중 하나만 반영되는 일이 없다.
- 멱등 기록은 `processed_event(consumer, eventId)`이고 같은 트랜잭션이다.
- 같은 주문의 취소가 먼저 처리돼 있어도 정산은 같다. 매수자가 묶은 `limit_price × q`는 취소 해제분과 겹치지 않는다.

### 8.3 취소

```mermaid
sequenceDiagram
  participant U as 사용자
  participant OR as order
  participant EN as engine
  participant AC as account
  U->>OR: DELETE /api/orders/{id}
  OR->>OR: OPEN/PARTIALLY_FILLED → CANCEL_REQUESTED + outbox
  OR-->>U: 202
  OR-)EN: order.cancel.requested.v1
  alt 호가창에 있다
    EN->>EN: book_order CANCELLED + outbox
    EN-)AC: engine.order.cancelled.v1 (cancelledQuantity, filledQuantity)
    EN-)OR: engine.order.cancelled.v1
    AC->>AC: cancelledQuantity만큼 해제 (reserved → available), remaining 0이면 order_hold RELEASED
    OR->>OR: cancelled_quantity 기록, filled + cancelled = quantity 면 CANCELLED
  else 이미 전부 체결됐다
    EN->>EN: 아무것도 하지 않는다 (멱등 기록만)
  else 주문이 아직 도착하지 않았다
    EN->>EN: cancel_request 기록
    Note over EN: order.submitted 가 오면 호가창에 올리지 않고<br/>매칭도 하지 않은 채 곧바로 cancelled 를 낸다
  end
```

- 취소는 남은 수량에만 걸린다. 이미 체결된 부분은 되돌리지 않는다.
- 해제 금액: 매수는 `limit_price × cancelledQuantity`, 매도는 `cancelledQuantity` 주. 체결보다 먼저 처리돼도 금액은 같다.
- 취소 이벤트가 그 주문의 마지막 체결보다 먼저 도착하면, `order-service`는 `CANCEL_REQUESTED`에 머물고 `order_hold`는 `HELD`에 머문다. 늦은 체결을 처리해 수량 합이 맞으면 그때 각각 `CANCELLED` · `RELEASED`가 된다 (§5.2 · §5.3).

### 8.4 봇

```mermaid
sequenceDiagram
  participant B as bot-service
  participant GW as api-gateway
  B->>GW: 기동 때 봇마다 signup (이미 있으면 409를 성공으로 본다) → login
  loop 봇마다 주기적으로 (속도 조절)
    B->>GW: GET /api/stocks/{symbol} · /orderbook · /api/accounts/me · /api/orders?status=OPEN
    B->>B: BotStrategy.decide(관측, Random) → 주문 · 취소 목록 (순수 함수)
    B->>GW: POST /api/orders · DELETE /api/orders/{id}
  end
```

- 봇은 일반 회원이다. 계정은 `bot-<n>@bots.trading.invalid`, 비밀번호는 env `BOT_PASSWORD` 하나. 봇 수 · 속도 · 전략 인자는 `config-repo/bot-service.yml`.
- 시드는 사람과 같다. 봇이 가진 시작 주식이 첫 매도 물량이 된다.
- M2 전략은 **노이즈 트레이더** 하나다: 현재가(체결 전에는 기준가) 근처에 ±N틱 안의 지정가를 매수 · 매도 반반으로 내고, 오래된 미체결 주문은 취소한다. 난수는 주입한 `Random`, 시각은 `Clock`.
- 속도 조절: 봇 하나당 초당 주문 수 상한과 전체 상한을 둔다. 429나 5xx를 받으면 물러선다(지수 백오프).
- 토큰이 만료되면 다시 로그인한다. 토큰은 메모리에만 둔다.

## 9. 정합성 불변식

이 규칙이 깨지면 오류 없이 **돈이 생기거나 사라진다.** 리뷰에서 가장 먼저 본다. CLAUDE.md "가장 중요한 규칙 2"에 같은 규칙을 줄여 적어 둔다. 어긋나면 이 절이 정본이다.

1. **총량 보존.** 모든 계좌의 `available_cash + reserved_cash` 합과, 종목마다 `available_quantity + reserved_quantity` 합은 시드 지급(`GRANT`)으로만 바뀐다. 체결은 계좌 사이를 옮길 뿐이다. 이를 확인하는 감사 쿼리를 M1 테스트에 둔다.
2. **잔고는 음수가 되지 않는다.** 현금 · 수량 변경은 조건부 UPDATE와 CHECK 제약으로 막는다. 다른 서비스에 잔고를 물어보지 않는다.
3. **묶지 않은 주문은 엔진에 가지 않는다.** `order.order.submitted`는 `account.hold.placed`를 받은 주문에만 나간다.
4. **묶인 대금은 반드시 풀린다.** `order_hold`의 `HELD`는 `remaining_quantity`가 0이 될 때 전부 체결(`SETTLED`) 또는 일부라도 취소(`RELEASED`)로 끝난다. 매수의 `held_amount`는 늘 `limit_price × remaining_quantity`다.
5. **수량 보존.** 주문마다 `filled + cancelled + remaining = quantity`가 `order` · `engine` · `account` 각각에서 늘 성립하고, 그 주문의 엔진 이벤트를 모두 처리한 뒤에는 세 곳의 `filled` · `cancelled` 값이 같다. 처리 도중에는 소비자 쪽이 엔진보다 늦을 수 있지만, 이벤트가 어떤 순서로 와도 끝 값은 같다 ([ADR-0006](../adr/0006-engine-output-order-absorbed-by-quantity.md)).
6. **한 종목은 한 줄로 체결된다.** 매칭은 `symbol` 파티션 하나에서만 일어나고, `sequence`는 종목마다 빈틈없이 증가한다. 메모리 호가창은 `book_order`의 `OPEN` 행과 같다.
7. **상태는 전이로만 바뀐다.** `orders` · `order_hold` · `book_order` · `trade` · 원장 행은 지우지 않는다. 바뀐 이유는 `*_event`에 남는다.
8. **멱등 ID는 결정적이다.** `eventId`는 §7의 규칙으로 만든다. `tradeId`는 `<symbol>-<sequence>`. 재처리 중복은 PK · UNIQUE와 `processed_event`가 흡수하고, 멱등 기록은 도메인 변경과 같은 트랜잭션이다.
9. **계산 함수는 순수 함수다**: 매칭, 정산 금액, 원가 차감, 평균 단가, 캔들 집계, 봇 전략. I/O · 시계 · 난수를 직접 부르지 않는다.
10. **장애 시 건너뛰지 않는다.** 엔진이 DB에 쓰지 못하면 그 레코드를 ack하지 않고, 메모리 호가창을 DB에서 다시 만든 뒤 재시도한다. 체결 이벤트 누락은 허용하지 않는다.

## 10. 마일스톤

| # | 내용 | 완료 기준 |
|---|---|---|
| M0 | 골격 · 배선 · 이 문서 | M0 DoD (`docs/plan/M0-bootstrap.md`) |
| M1 | 가입 · 로그인 · JWT, 계좌 개설과 시드, 종목 상장, 지정가 주문 → 대금 묶기 → 매칭 → 정산, 취소 | 두 사용자가 curl로 같은 종목을 사고팔아 체결되고, 잔고 · 보유 · 주문 상태가 맞는다. 재처리 중복 0. 총량 보존 감사 쿼리 통과. 잔고를 넘는 주문은 `REJECTED` |
| M2 | 시세(현재가 · 캔들 · 호가 스냅샷)와 노이즈 트레이더 봇 | 봇 N개가 한 시간 동안 돌아도 총량 보존 · 수량 보존이 지켜지고, 캔들이 쌓이고, DLT가 비어 있다 |
| M3 | 시장가 주문, 가격 제한(기준가 ± 비율), 일일 기준가 갱신, 부하 테스트 | 시장가가 남은 수량 없이 끝나거나 남은 수량이 취소된다. 초당 주문 목표치에서 엔진 지연 측정 |
| M4 | 콘솔(프런트엔드), 수익률 · 랭킹 | 로그인 사용자가 콘솔로 주문 하나를 끝까지 |

## 11. 하지 않는 것

- 실제 시세 · 실제 증권사 연동. 외부 API가 없다.
- 공매도, 신용(빌린 돈), 옵션 · 선물.
- 여러 통화. 통화는 KRW 하나다 (`Money.currency`는 계약상 남겨 둔다).
- 서비스 간 동기 HTTP 조회. 필요해지면 그때 `@HttpExchange` 클라이언트를 들인다.

## 12. 미결

| # | 항목 | 제안 | 막는 곳 |
|---|---|---|---|
| 2 | 자기 체결 | M1은 허용. 봇 체결이 대부분 자기 체결이 되면 M2에서 들어오는 주문 쪽을 취소하는 방식(STP)을 넣는다 | M2 |
| 3 | 가격 제한 비율 · 기준가 갱신 시각 | 기준가 ±30%, 기준가는 `Asia/Seoul` 자정의 전일 종가 | M3 |
| 4 | 주문 수 상한 | 사용자당 미체결 주문 100개. `order-service`가 센다 | M2 |