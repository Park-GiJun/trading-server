# M1-03. 종목 상장 · 계좌 개설 · 시드 지급

> 근거: [F001 §2 · §3 · §5.2 · §5.5 · §6 · §7 · §8.1 · §9](../../design/F001-core-trading-loop.md) · [ADR-0003](../../adr/0003-order-saga-and-data-ownership.md) · [ADR-0007](../../adr/0007-outbox-relay.md). 선행: 아래 "01 · 02에 기대는 단계" 표.
> 끝나면: 시드 종목이 `LISTED`가 되어 `stock.listing.listed.v1`이 나가고, 가입한 회원에게 계좌가 열려 시드가 한 번만 지급되고, `GET /api/stocks` · `GET /api/accounts/me`로 보인다.
> 순서: stock 도메인(1) → stock 표(2·3) → stock 영속(4) → 상장(5·6) → stock 조회(7) → account 표(8·9) → account 도메인(10) → account 영속(11) → 사본 · 개설(12·13) → account 조회(14) → 확인(15).
> 진행: account 11~15는 거래 흐름 순서상 04의 묶기(04-4~6) 뒤, 02(가입)와 함께 한다 ([M1 "진행 순서"](../M1-core-loop.md) 6번 칸).

## 현황 (2026-11-22)

- 01 단계(계약 · outbox · 멱등 소비)를 끝내기 전에 이 단계의 stock 도메인부터 시작했다. 1~4는 01에 기대지 않는다.
- `stock-service`는 1~7 단계(종목 조회 · 상장)가 들어가 있다. `account-service`에는 앱 클래스 · `KafkaTopicsConfig` · 패키지 뼈대만 있고 표는 `V1__init.sql`의 `processed_event` · `outbox`뿐이다.
- **홈서버 배포 (2026-11-22, master `ca41cd4`)**: 백엔드 9개 컨테이너를 새 이미지로 다시 올렸다(Jenkins 로그인 정보가 없어 홈서버에서 `docker compose build · up` 을 직접 돌렸다. 이미지는 한 서비스씩 빌드했고 서비스당 2~3분 걸렸다). 9개 모두 재시작 0회로 떠 있고 Eureka 에 gateway 와 서비스 6개가 등록됐다. `stock-service` 가 기동하며 시드 50종목(V2 10 + V4 40)을 전부 상장했다: `listing` 50행 `LISTED`, `outbox` 에 `stock.listing.listed.v1` 50행(키 50개, 전부 미전송 — relay 가 없다, 01-8). gateway `GET /api/stocks` 가 50종목을 `imagePath` 와 함께 돌려준다. 같은 날 `trading_app` 롤의 비밀번호를 바꿨고 Jenkins Secret file `trading-server-env` 의 `DB_PASSWORD` 도 같은 값으로 맞췄다(바꾸기 전 `credentials.xml` 은 Jenkins 홈의 `credentials.xml.bak-20261122`). Jenkins 잡으로 배포하는 경로는 이 비밀번호로 아직 돌려 보지 않았다.
- 애그리거트 이름은 용어집을 따른다: `stock-service`는 `listing`(`ListingModel`), `account-service`는 `account`(`AccountModel`) · `holding`(`HoldingModel`).

## 01 · 02에 기대는 단계

| 이 단계 | 기대는 것 | 그 전에 할 수 있는 일 |
|---|---|---|
| 6 (상장 이벤트 발행) | 01-2 `ListingListedV1`, 01-7 outbox 기록 | 5까지 쓰고 상태 전이만 테스트한다 |
| 12 · 13 (리스너) | 01-9 멱등 기록, 01-10 리스너 기반 | 핸들러를 리스너 없이 직접 불러 테스트한다 |
| 13 (계좌 개설) | 02 `user.user.registered.v1` 발행 | 테스트에서 레코드를 직접 넣는다 |
| 15 (홈서버 확인) | 01 · 02 전부 | - |

## 단계

**stock-service**

- [x] 1. 도메인 `domain/listing/`: `ListingStatus`(`REGISTERED` · `LISTED` · `DELISTED`), `ListingModel`(`list(now)` 전이, 호가 단위 · 기준가 검증), `StockErrorCode` · `ListingNotFoundException`. `ListingModelTest` (Claude, 사용자 위임)
- [x] 2. `infra/db/stock/V2__listing.sql`: `listing` 표(PK `symbol`, `tick_size > 0`, `reference_price > 0`, 기준가가 호가 단위의 배수, 상태와 `listed_at`의 짝을 CHECK로)와 시드 종목 10개를 `REGISTERED`로 넣는다. `infra/db/README.md`에 적용 명령을 더한다 (Claude, 사용자 위임. 2026-11-22 홈서버 `trading_stock`에 `trading_app`으로 적용, `REGISTERED` 10행 확인)
- [x] 3. `ListingTable`(`object … : Table("listing")`) + `toModel` / `assign` + 왕복 테스트 `ListingTableTest`(embedded-postgres). 상태는 `VARCHAR` + `enumerationByName` (Claude, 사용자 위임)
- [x] 4. 영속 포트 · 어댑터: `ListingQueryPersistencePort`(`findBySymbol` · `findAllByStatus`) · `ListingCommandPersistencePort`(`applyListed`, 상태 조건부 갱신). 어댑터는 트랜잭션을 열지 않는다 (Claude, 사용자 위임)
- [x] 5. 상장 UseCase와 핸들러: `ListRegisteredListingsUseCase` · `ListingCommandHandler`. `REGISTERED` 종목마다 `write { }` 하나로 `LISTED` 갱신. 이미 `LISTED`인 행은 건드리지 않는다 (다시 돌려도 이벤트가 또 나가지 않는다) (Claude, 사용자 위임)
- [x] 6. 상장 이벤트: 5와 같은 트랜잭션에서 `ListingListedV1`을 outbox에 넣는다(`ListingCommandMessagePort.appendListed`). 키 `symbol`, `eventId = listing-listed:<symbol>`. 모델 → 페이로드 변환은 메시지 어댑터가 한다 (Claude, 사용자 위임)
- [x] 6-1. 상장 UseCase를 부르는 입구: `ListingStartupAdapter`가 `ApplicationReadyEvent`에서 한 번 부른다 (F001 §8.1). outbox relay(01-8)가 없어 이벤트는 outbox에 쌓이기만 한다 (Claude, 사용자 위임)
- [x] 7. 조회: `GET /api/stocks`(`LISTED`만) · `GET /api/stocks/{symbol}`(`LISTED`가 아니거나 없거나 형식이 틀리면 404 `LISTING_NOT_FOUND`). 응답은 종목 값(`symbol` · `name` · `tickSize` · `referencePrice` · `listedAt`)이고, 현재가 · 당일 시고저 · 거래량은 M2에서 필드를 더한다 (Claude, 사용자 위임)
- [x] 7-2. 호가 단위를 가격대 표로 바꿨다 (ADR-0010): `TickSize.of(price)` · `Price.isOnTick()`, `ListingModel` · `ListingTable` · 조회 응답 · `ListingListedV1`에서 `tickSize`를 뺐다. `infra/db/stock/V5__tick_size_by_price_band.sql`(컬럼 제거, 가격대 CHECK)은 embedded-postgres 테스트로 확인했다
- [ ] 7-3. 홈서버: 새 stock-service를 배포한 뒤 V5를 `trading_stock`에 `trading_app`으로 적용한다 (옛 코드는 `tick_size`를 읽는다)

**account-service**

- [x] 7-1. 대표 이미지: `ListingTable`에 `image_path`(nullable) · `ListingModel.imagePath` · `GET /api/stocks` 응답의 `imagePath`. `infra/db/stock/V3__listing_image.sql`은 들어가 있고 2026-11-22 홈서버 `trading_stock`에 `trading_app`으로 적용했다(10행에 경로) (F001 §5.5). 왕복 테스트에 `image_path`를 더한다
- [x] 8. `infra/db/account/V2__account.sql`: `account`(PK `user_id`, 현금 `>= 0` CHECK, `version`) · `holding`(PK (`user_id`, `symbol`), 수량 · 원가 `>= 0`, 수량 합이 0이면 원가 0) · `account_event`((`event_type`, `ref_id`, `user_id`) UNIQUE, 종류별 델타 CHECK) · `listing_copy`. 04 단계의 `order_hold`도 같은 파일에 넣었다 (Claude, 사용자 위임. 홈서버 적용은 아직)
- [x] 9. `AccountTable` · `HoldingTable` · `AccountEventTable` · `ListingCopyTable`(+ `OrderHoldTable`) + 왕복 테스트 (Claude, 사용자 위임)
- [x] 10. 도메인 `domain/account/` · `domain/holding/`: `AccountModel` · `HoldingModel`(평균 단가 `costBasis / quantity` 내림, 저장하지 않는다), 시드 지급 순수 함수(현금 시드 + 상장 종목마다 시작 주식, `costBasis = referencePrice × 수량`은 `Math.multiplyExact`), `AccountErrorCode` · `AccountNotOpenedException`. 단위 테스트 (Claude, 사용자 위임. 원장 `AccountEventModel`과 04 · 05 단계의 `OrderHoldModel` · 정산 계산도 함께 썼다)
- [ ] 11. 영속 포트 · 어댑터: 계좌 · 보유 · 원장 · 종목 사본
- [ ] 12. 리스너 `stock.listing.listed.v1` → `listing_copy` upsert. `processed_event`와 같은 트랜잭션
- [ ] 13. 리스너 `user.user.registered.v1` → `account` + 종목마다 `holding` + `account_event`(`GRANT`) + `processed_event`를 한 트랜잭션으로. 시드 값은 `config-repo/account-service.yml`
- [ ] 14. 조회: `GET /api/accounts/me`(현금 가능 · 묶임, 보유 종목의 수량 · 원가 · 평균 단가, 개설 전 404 `ACCOUNT_NOT_OPENED`) · `GET /api/accounts/me/ledger?cursor=`
- [ ] 15. 확인: 아래 "확인 기준"

## 먼저 정할 것

| # | 항목 | 제안 | 어디에 | 막는 단계 |
|---|---|---|---|---|
| 3 | `account_event.seq`를 매기는 방법 | 정했다 (F001 §5.2): 계좌 개설은 `GRANT` 줄에 1부터, 그 뒤는 `account` 행을 UPDATE해 잠근 다음 `max(seq) + 1`부터 | F001 §5.2 | 11 |
| 4 | 시드 수량을 설정에 두는 이름 | `trading.account.grant.cash`(10,000,000) · `trading.account.grant.quantity-per-listing`(100) | F001 §8.1 | 13 |

## 확인 기준

- `REGISTERED` 10행이 상장 뒤 전부 `LISTED`이고 `listed_at`이 있다. outbox에 `stock.listing.listed.v1`이 종목마다 한 행이다.
- 상장을 다시 돌려도 outbox 행이 늘지 않는다.
- `LISTED`가 아닌 행을 `LISTED`로 바꾸는 갱신은 0행을 바꾼다 (조건부 UPDATE).
- 계좌 개설 뒤: `available_cash = 10,000,000`, `reserved_cash = 0`, 상장 종목마다 `holding`의 `available_quantity = 100` · `cost_basis = reference_price × 100`, `account_event`에 `GRANT`가 현금 1행 + 종목마다 1행.
- 같은 `user.user.registered.v1`을 두 번 넣어도 잔고 · 보유 · 원장이 그대로다.
- 계좌를 연 뒤 상장된 종목은 그 계좌에 지급되지 않는다 (F001 §8.1).
- 종목이 하나도 `listing_copy`에 없을 때 가입한 회원은 현금만 받는다.
- 총량 보존: 전 계좌의 현금 합과 종목별 수량 합이 `GRANT` 합과 같다 (F001 §9-1).
- gateway 경유 `GET /api/stocks`는 토큰 없이 200, `GET /api/accounts/me`는 토큰 없이 401 · 개설 전 404 `ACCOUNT_NOT_OPENED`.
- `StockArchitectureTest` · `AccountArchitectureTest` 통과.
