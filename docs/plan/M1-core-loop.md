# M1. 핵심 루프: 가입 · 계좌 · 상장 · 주문 · 체결 · 정산 · 취소

> 상태: In Progress · 작성: 2026-11-22 · 관련: [F001](../design/F001-core-trading-loop.md) · [ADR-0003](../adr/0003-order-saga-and-data-ownership.md) · [ADR-0004](../adr/0004-jwt-es256-gateway-verification.md) · [ADR-0005](../adr/0005-matching-engine-state.md) · [ADR-0006](../adr/0006-engine-output-order-absorbed-by-quantity.md) · [ADR-0007](../adr/0007-outbox-relay.md). 선행: [M0](M0-bootstrap.md)

## 목표

**두 사용자가 가입해 시드를 받고, 같은 종목에 지정가 매수 · 매도를 내면 엔진이 체결하고, 잔고 · 보유 · 주문 상태가 맞는다. 취소하면 묶인 대금이 풀린다.**
시세(현재가 · 캔들 · 호가 스냅샷)와 봇은 M2다.

## 완료 기준 (DoD)

F001 §10의 M1 행을 풀어 쓴 것이다.

- [ ] gateway 경유 `POST /api/auth/signup` → `POST /api/auth/login`으로 ES256 토큰을 받고, 그 토큰으로 보호 경로가 열린다.
- [ ] 가입한 회원에게 계좌가 열리고 시드(현금 + 상장 종목마다 시작 주식)가 한 번만 지급된다. 같은 `user.user.registered.v1`을 다시 처리해도 잔고가 그대로다.
- [ ] `stock-service`가 시드 종목을 `LISTED`로 바꾸고 `stock.listing.listed.v1`을 낸다. `account` · `order`의 `listing_copy`에 같은 종목이 있다.
- [ ] 두 사용자가 curl로 같은 종목을 사고팔아 체결되고, 두 계좌의 현금 · 보유 수량 · `costBasis`와 두 주문의 `filled_quantity` · 상태가 F001 §8.2의 정산 표와 맞는다.
- [ ] 잔고를 넘는 주문은 `REJECTED`가 되고 엔진에 가지 않는다.
- [ ] 미체결 · 일부 체결 주문을 취소하면 남은 수량만큼 풀리고, 주문은 `CANCELLED`, `order_hold`는 `RELEASED`가 된다. 체결과 취소를 뒤바꿔 넣은 테스트에서도 끝 값이 같다 (ADR-0006).
- [ ] 같은 레코드를 두 번 넣는 재처리 테스트에서 중복 반영이 0이다 (다섯 서비스의 소비자 전부).
- [ ] 총량 보존 감사 쿼리(F001 §9-1)가 통과한다: 현금 합 · 종목별 수량 합이 `GRANT` 합과 같다.
- [ ] 홈서버에 배포해 위 흐름을 한 번 끝까지 돌리고, 각 토픽의 DLT가 비어 있다.

## 단계 파일

단계 파일은 그 단계를 시작할 때 쓴다. 지금은 01 · 03 · 04가 있다.

| # | 파일 | 내용 | 선행 |
|---|---|---|---|
| 01 | [M1/01-contracts-outbox.md](M1/01-contracts-outbox.md) | 이벤트 페이로드 10개와 공유 값 타입, 스냅샷 테스트, outbox 기록 · relay, 소비자 멱등 기록 공통 코드 | M0 |
| 02 | `M1/02-user-auth.md` | `app_user` · `user_event` 표, 가입 · 로그인 · `GET /api/users/me`, ES256 토큰 발급, `user.user.registered.v1` 발행 | 01 |
| 03 | [M1/03-listing-account.md](M1/03-listing-account.md) | `listing` 표와 시드 종목, 상장과 `stock.listing.listed.v1`, `account` · `holding` · `account_event` · `listing_copy` 표, 계좌 개설과 시드 지급, `GET /api/stocks` · `GET /api/accounts/me` | 01 · 02 (stock 도메인 · 표는 선행 없이 먼저 한다) |
| 04 | [M1/04-order-hold.md](M1/04-order-hold.md) | `orders` · `order_event` · `listing_copy` 표, order의 종목 사본 리스너, 주문 접수(멱등 키) · 조회, 대금 묶기, `hold.placed / rejected` → `OPEN / REJECTED`, `order.order.submitted.v1` 발행 | 01 · 03의 stock 1~7 (묶기가 성공하려면 03의 계좌 개설) |
| 05 | `M1/05-matching-settlement.md` | `book_order` · `trade` · `symbol_sequence` 표, 매칭 순수 함수, 엔진 리스너(레코드 하나 = 트랜잭션 하나)와 호가창 복원, 정산, 주문 상태 전이 | 04 · 02 · 03 |
| 06 | `M1/06-cancel.md` | 취소 API, `cancel_request` 표, 엔진의 취소 세 갈래(F001 §8.3), 해제, 수량으로 종료 판단 | 05 |
| 07 | `M1/07-verify.md` | 총량 보존 감사 쿼리, 재처리 · 순서 뒤바꿈 테스트, 홈서버 배포와 curl 시나리오, DLT 확인 | 06 |

## 진행 순서: 거래 흐름을 따라 한 바퀴씩

단계 번호는 다루는 범위이고, **진행은 거래 흐름이 일어나는 순서를 따른다.** 흐름의 한 칸을 끝까지(발행 → 소비 → 다음 이벤트) 돌아가게 만든 뒤 다음 칸으로 간다. 서비스 하나를 다 만들고 다음 서비스로 가지 않는다.
엔진은 묶인 주문만 받으므로(F001 §9-4) 주문 다음 칸은 대금 묶기이고, 엔진은 그 뒤다.

| 순서 | 흐름의 칸 | 서비스 | 단계 항목 | 이 칸이 끝나면 보이는 것 |
|---|---|---|---|---|
| 1 | 종목 상장 → `stock.listing.listed` | stock | 03-1~7 (끝남) | `GET /api/stocks` 50종목 |
| 2 | 주문 접수 → `order.order.placed` | order | 04-1 · 04-2 (끝남) | `POST /api/orders` 202 `PENDING` |
| 3 | `stock.listing.listed` → order 종목 사본 | order | 04-3 | 상장 종목의 주문이 404가 아니라 접수된다 |
| 4 | `order.order.placed` → 대금 묶기 → `hold.placed` / `hold.rejected` | account | 04-4 · 04-5 | 계좌 없는 회원의 주문은 `ACCOUNT_NOT_OPENED`로 거절된다 |
| 5 | `hold.placed` → `OPEN` + `order.order.submitted` / `hold.rejected` → `REJECTED` | order | 04-6 | 주문 상태가 `OPEN` · `REJECTED`로 바뀐다. 거절 갈래가 한 바퀴 돈다 |
| 6 | 가입 → `user.user.registered` → 계좌 개설 · 시드 | user · account | 02 · 03-11~14 | 가입한 회원의 묶기가 성공해 주문이 `OPEN`이 된다 |
| 7 | `order.order.submitted` → 매칭 → `engine.trade.executed` | engine | 05 | 매수 · 매도가 체결된다 |
| 8 | `trade.executed` → 정산 · 체결 수량 반영 | account · order | 05 | 두 계좌의 현금 · 보유와 두 주문의 상태가 F001 §8.2 정산 표와 맞는다 |
| 9 | 취소 | order · engine · account | 06 | 남은 수량만큼 풀린다 |
| 10 | 확인 · 배포 | 전부 | 07 | DoD |

- 6을 끝내기 전에도 4 · 5의 성공 갈래는 테스트에서 계좌 행을 직접 넣어 확인한다.
- 7 · 8은 6이 끝나야 실제 흐름으로 이어진다 (묶기가 성공한 주문만 엔진에 간다).

## 먼저 정할 설계 (코드보다 문서)

공유 값 타입의 자리(F001 §3), `orderId` 형식(F001 §5.3), outbox relay([ADR-0007](../adr/0007-outbox-relay.md)), 시드 크기(F001 §8.1), 시드 종목(F001 §5.5), 토큰 수명 · 클레임([ADR-0004](../adr/0004-jwt-es256-gateway-verification.md))이 정해져 있다.

| # | 항목 | 어디에 | 막는 단계 |
|---|---|---|---|
| - | 없음. `processed_event.consumer` 값(F001 §7)과 `account_event.seq`를 매기는 법(F001 §5.2)은 정했다 | - | - |

## M1에서 하지 않는 것

- 현재가 · 캔들 · 호가 스냅샷(`quote` · `candle_1m` · `book_snapshot`)과 `GET /api/stocks/{symbol}/candles` · `/orderbook` — M2. 엔진은 M1에서도 `engine.book.changed.v1`을 낸다 (소비는 M2)
- 봇 — M2
- 시장가 주문, 가격 제한, 일일 기준가 갱신, 부하 테스트 — M3
- 사용자당 미체결 주문 수 상한 (F001 §12-4), 자기 체결 방지 (F001 §12-2) — M2
- 콘솔(프런트엔드) — M4
