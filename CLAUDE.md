# CLAUDE.md

이 파일은 Claude Code(claude.ai/code)가 이 저장소에서 작업할 때 따르는 가이드다.

## 프로젝트 개요

**trading-server: 모의 주식 거래 MSA.**
계좌(현금 · 보유 종목), 주문 · 체결, 종목 · 시세를 내 서비스가 소유한다. 실제 증권사에 주문을 보내지 않는다. 학습 · 포트폴리오 프로젝트다.
시뮬레이션이므로 **시장 참여자를 흉내 내는 봇**을 둔다. 봇은 일반 회원으로 가입해 사람과 같은 gateway API로 주문한다 (F001 §8.4).

**도메인 설계의 정본은 `docs/design/F001`이다.** 서비스 경계, 데이터 소유, 이벤트 계약, 정합성 불변식, 용어집이 거기에 있다.
서비스 셋(`user` · `account` · `order` · `engine` · `stock` · `bot`)의 경계는 F001 §4와 ADR-0003이 정한다. 경계를 바꾸려면 문서를 먼저 고치고 모듈을 따라 바꾼다.

**설계의 정본은 `docs/`다.** 이 파일은 설계 요약이 아니라 **코드를 만질 때 지킬 규칙**만 담는다.
규칙과 문서가 어긋나면 임의로 고르지 말고 사용자에게 묻는다.

| 문서 | 내용 |
|---|---|
| `docs/design/` | 기능 설계 `F{번호}-{slug}.md`. F001은 핵심 루프(거래 규칙, 용어집, 경계, 데이터, API, 이벤트 계약, 흐름, 불변식) |
| `docs/adr/` | 되돌리기 어려운 결정 (스택, 경계, 데이터 소유, 메시지 계약). 결정이 나오면 여기에 먼저 적는다 |
| `docs/plan/` | 마일스톤(목표 · DoD · 단계)과 단계 파일. **진행 상황은 여기에만 적는다** |

**컨벤션과 인프라 셋업은 sibling 저장소 `../reserve-server`(그 앞은 `../fds-service`)를 승계한다** (같은 홈서버, 같은 스택, 같은 헥사고날 구조의 MSA).
이 파일에 없는 코드 규칙은 `../fds-service/docs/conventions/`를 따르되, **도메인 지식(예약, 이상거래 탐지)은 가져오지 않는다.** 되돌리기 어려운 결정은 이 저장소 `docs/adr/`에 다시 적는다.

- Kotlin 2.3 / JDK 25 / Spring Boot 4.1 / Spring Cloud 2025.1 (Gateway · **Eureka · Config Server**, ADR-0002. reserve-server · fds-service와 다른 점이다)
- 웹 계층: **Spring WebFlux**. 코드는 Reactor 체인 대신 **코루틴(`suspend`)** 으로 쓴다
- 영속성: **Exposed DSL(R2DBC)** + PostgreSQL (홈서버 공유 인스턴스, DB-per-service)
- 메시징: **`spring-kafka`** (Reactor Kafka 미사용) · 관측: **Micrometer Tracing(OTel) + lab-server Grafana 스택**
- 캐시/상태: 처음엔 쓰지 않는다. 필요가 측정으로 확인되면 Redis(Redisson)를 넣고 ADR에 적는다

## 누가 무엇을 만드는가

**코드는 사용자가 쓴다. Claude는 설계 보조, 문서화, 리뷰, 커밋 히스토리를 맡는다.**

- Claude는 **요청받지 않은 프로덕션 코드를 쓰지 않는다.** 설계 질문에 답하고, 인터페이스 · 스키마 · 이벤트 계약 수준까지 제안하고, 요청받으면 리뷰한다. 설명에 필요한 짧은 스니펫은 괜찮다.
- 스캐폴드처럼 **명시적으로 맡긴 일**만 파일을 만든다.
- 커밋은 요청받을 때 한다. Claude는 커밋을 위해 코드를 고치지 않는다. 문제를 발견하면 커밋을 멈추고 리뷰 코멘트로 보고한다.
- 설계를 바꾸는 결정이 나오면 **코드보다 문서(ADR / design)를 먼저** 고친다.

## 가장 중요한 규칙 1: 상태 변경은 메시지로

> **다른 서비스의 상태를 바꾸는 일은 예외 없이 Kafka 메시지로 한다. 동기 HTTP는 조회에만 쓴다.**
>
> - 다른 서비스에 HTTP POST/PUT/PATCH/DELETE를 보내는 코드는 **리뷰에서 반려된다.**
> - 서비스 간 조회 클라이언트는 `@HttpExchange`(`suspend`) + Eureka 이름(`lb://<svc>-service`) + timeout 명시 로드밸런스 `WebClient`. 주소를 설정에 적지 않는다. **OpenFeign은 쓰지 않는다.**
> - 외부 API를 부르게 되면 호출 지점은 한 서비스의 어댑터 하나로 둔다. 인증키는 env로만 받고 로그에 남기지 않는다.
> - **사용자 인증은 gateway 한 곳**에서 한다. JWT를 검증하고 `X-User-Id` 등을 넣는다. 서비스는 헤더의 신원만 믿고, 클라이언트가 보낸 `X-User-*`는 gateway가 지운다.

## 가장 중요한 규칙 2: 정합성 불변식

이 규칙이 깨지면 오류 없이 **돈이 생기거나 사라진다.** 정본은 F001 §9이고, 아래는 그 요약이다. 어긋나면 F001이 맞다.

1. **총량 보존.** 모든 계좌의 `available_cash + reserved_cash` 합과 종목마다 `available_quantity + reserved_quantity` 합은 시드 지급(`GRANT`)으로만 바뀐다. 체결은 계좌 사이를 옮길 뿐이다.
2. **잔고는 음수가 되지 않는다.** 현금 · 수량 변경은 조건부 UPDATE와 CHECK 제약으로 막는다. 못 바꾸면 거절이다. 다른 서비스에 잔고를 묻지 않는다.
3. **한 값의 소유자는 한 서비스다.** 돈 · 보유 수량 · 대금 묶기는 `account`, 주문 상태는 `order`, 호가창 · 시퀀스 · 체결은 `engine`, 종목 마스터는 `stock`만 바꾼다. 다른 서비스는 이벤트로 받아 사본만 가진다 (ADR-0003).
4. **묶지 않은 주문은 엔진에 가지 않는다.** `order.order.submitted`는 `account.hold.placed`를 받은 주문에만 나간다.
5. **묶인 대금은 반드시 풀린다.** `order_hold`는 `remaining_quantity`가 0이 될 때만 `HELD`를 떠난다(`SETTLED` · `RELEASED`). 매수의 `held_amount`는 늘 `limit_price × remaining_quantity`다.
6. **수량 보존.** 주문마다 `filled + cancelled + remaining = quantity`. 종료는 상태가 아니라 수량으로 판단한다. 체결과 취소가 어떤 순서로 와도 끝 값이 같다 (ADR-0006).
7. **한 종목은 한 줄로 체결된다.** 매칭은 `symbol` 파티션 하나에서만 일어나고 `sequence`는 종목마다 빈틈없이 증가한다. 메모리 호가창은 `book_order`의 `OPEN` 행과 같다 (ADR-0005).
8. **상태는 전이로만 바뀐다.** `orders` · `order_hold` · `book_order` · `trade` · 원장 행은 지우지 않는다. 바뀐 이유는 `*_event`에 남긴다.
9. **멱등 ID는 결정적이다.** `eventId`는 F001 §7의 규칙, `tradeId`는 `<symbol>-<sequence>`. 재처리 중복은 PK · UNIQUE와 `processed_event`가 흡수하고, 멱등 기록은 도메인 변경과 **같은 트랜잭션**이다.
10. **계산 함수는 순수 함수다**: 매칭, 정산 금액, 원가 차감, 평균 단가, 캔들 집계, 봇 전략. I/O · 시계 · 난수를 직접 부르지 않는다. "현재 시각"은 `Clock` 주입, 난수는 `Random` 주입.
11. **장애 시 건너뛰지 않는다.** DB에 쓰지 못하면 그 레코드를 ack하지 않고 재시도한다. 엔진은 메모리 호가창을 DB에서 다시 만든 뒤 재시도한다. 지연은 허용하되 이벤트 누락은 허용하지 않는다.

## Kafka 규칙 (spring-kafka)

- 토픽 이름은 `<context>.<subject>.<event>.v<N>`이고 상수는 `libs/contracts`의 `TradingTopics`에 둔다. 계약 없이 리스너부터 만들지 않는다.
- 메시지 key와 value는 `String`, value는 JSON envelope(`eventId`, `eventType`, `schemaVersion`, `occurredAt`, `producer`, `payload`)다. 호환 규칙: 필드 추가만 허용한다. 삭제 · 의미 변경은 `v{N+1}` 토픽.
- **직렬화 · acks · idempotence 설정은 Config Server의 공통 yml(`config-repo/application.yml`) 한 곳에만 둔다.** 서비스별 yml(`config-repo/<svc>-service.yml`)에는 group-id만 둔다.
- 파티션 키는 순서가 필요한 단위로 잡는다. 토픽마다 F001의 이벤트 계약 표에 적는다.
- **`AckMode.MANUAL`**: 처리가 완전히 끝난 뒤에만 `acknowledge()`. auto-commit 금지.
- 리스너 `concurrency` ≤ 파티션 수. 리스너 안에서 레코드 처리를 **별도 코루틴으로 fire-and-forget 하지 않는다.**
- **`@KafkaListener`를 `suspend fun`으로 쓰지 않는다.** 리스너는 일반 함수이고 메서드 안에만 `runBlocking(MDCContext()) { … }` 경계를 둔다.
- 레코드 오류는 `DefaultErrorHandler`(지수 백오프) → `{topic}.DLT`. **인프라 장애는 DLT로 보내지 않는다.**
- Producer는 `KafkaTemplate.send()`의 ack를 기다린 뒤 다음 단계로 간다.
- DB 변경과 함께 나가야 하는 메시지는 **outbox**에 같은 트랜잭션으로 적고 relay가 보낸다.

## 리액티브 스택에서 지키는 것

DB 접근은 **Exposed DSL 하나**로 한다. 리포지토리 인터페이스, 엔티티 클래스, `@Transactional`은 쓰지 않는다.

- **표 정의는 `object <Agg>Table : Table("표이름")`** 로 쓰고 `infrastructure/adapter/outbound/persistence/<aggregate>/`에 둔다. `IdTable` · `Entity`(DAO)는 쓰지 않는다. `toModel(row)`과 `assign(statement, model)`을 같은 곳에 둔다.
- **트랜잭션은 application 핸들러가 `TransactionPort`로 연다.** 명령은 `write { }`, 조회는 `read { }`. 어댑터는 트랜잭션을 열지 않는다. `@Transactional`은 효과가 없다.
- Exposed 트랜잭션 재시도는 **1회로 고정**한다.
- 기동 시 DB 메타데이터를 미리 읽는다. DB가 없으면 부팅이 실패하는 것이 정상이다.
- Exposed가 요구하는 코루틴 버전이 Boot BOM보다 높다. 루트 빌드에서 `kotlin-coroutines.version`을 덮어쓴다. 어긋나면 첫 쿼리에서 `NoSuchMethodError`.
- **서비스는 스키마를 올리지 않는다.** 마이그레이션은 `infra/db/<service>/V*.sql`이고 앱 바깥의 Flyway 컨테이너가 `infra/db/migrate.sh`로 `trading_app` 롤로 적용한다 (ADR-0015). 로컬은 `./dev up`, 홈서버는 사람이 실행한다. JDBC 드라이버 · 마이그레이션 라이브러리를 서비스에 넣지 않는다 (`r2dbc-postgresql`만).
- 표 정의 · 쿼리는 **진짜 PostgreSQL로 테스트한다** (embedded-postgres). 표를 만들면 왕복 테스트 `<Agg>TableTest`를 쓴다.
- 제약 위반은 메시지를 파싱하지 않고 `ConstraintViolations.nameOf(e)`로 제약 이름을 꺼내 판별한다.
- enum은 `VARCHAR` + `enumerationByName`. PostgreSQL enum 타입은 쓰지 않는다.
- Jackson은 **3**(`tools.jackson.*`)이다.

## 도메인 값 규칙

- **값은 VO로 다룬다.** 식별자 · 가격 · 수량 · 금액 · 시퀀스를 `String` · `Long` 그대로 넘기지 않는다. 여러 서비스가 쓰는 값은 `libs/contracts/vo`(F001 §3의 표), 한 서비스 안의 값은 `domain/<agg>/vo`에 `@JvmInline value class`로 두고 생성 때 검증한다. 새 값이 생기면 VO부터 만든다.
- 가격 `Price` · 호가 단위 `TickSize` · 금액 `Amount`는 `Long` 원(KRW), 수량 `Quantity`는 `Long` 주다. `Double`/`Float` 금지. 주문 금액은 `Price × Quantity`(안에서 `Math.multiplyExact`)로 계산한다. **평균 단가는 저장하지 않고** `costBasis / quantity`(내림)로 계산한다 (F001 §2).
- VO는 JSON · DB에서 감싼 값 그대로다. 표의 `toModel` / `assign`과 웹 DTO의 `from()` / `toCommand()`가 감싸고 푼다.
- **시각은 UTC `Instant`, 날짜는 `LocalDate`.**
- 도메인이 "현재 시각"이 필요하면 `Clock`을 주입받는다. `Instant.now()`를 도메인에서 직접 부르지 않는다.
- 외부에서 받은 데이터는 **내 스키마로 정규화해 저장**한다. 외부 포맷을 그대로 직렬화해 뿌리지 않는다.
- **이름을 새로 지을 때는 먼저 F001의 용어집을 본다.** 용어집에 없으면 먼저 추가한다.

## 공유 모듈 세 개: `kernel` · `shared` · `contracts`를 섞지 않는다

| 모듈 | 담는 것 | 담지 않는 것 |
|---|---|---|
| `libs/kernel` | **순수 Kotlin**: sealed `DomainException` 카테고리와 `ErrorCode`. domain 패키지가 의존해도 되는 유일한 공유 모듈(contracts 제외) | 어떤 라이브러리 의존도 (Spring · Exposed · Kafka · Jackson 금지) |
| `libs/shared` | 기술 공통: `TransactionPort`, Exposed 헬퍼, `ConstraintViolations`, `GlobalExceptionHandler`, 공통 Kafka 기반, testFixtures `TestDatabase` | 도메인 지식 일체. domain 패키지는 shared에 의존하지 않는다 |
| `libs/contracts` | 서비스 간 **약속**: `TradingTopics`, envelope, 페이로드, 여러 서비스가 같은 뜻으로 쓰는 값(`UserId`, `OrderId`, `Price`, `Quantity`, `Amount` …), JSON 매퍼 설정 | Spring · R2DBC · Kafka 의존성, 한 서비스 안에서만 쓰는 값 |

무언가를 넣고 싶어지면 **"두 서비스 사이의 약속인가, 한 서비스의 사정인가"** 를 먼저 따진다.

### M1 동안 libs와 인프라는 동결한다

M1(`docs/plan/M1-core-loop.md`)은 거래 흐름 순서대로 서비스 코드를 쓰는 데만 쓴다. 공유 모듈 · 인프라를 고치느라 멈추지 않는다.

- **`libs/contracts`는 동결이다.** M1 이벤트 10개(`TradingTopics`의 토픽 전부)는 이미 있다. 기존 페이로드에 **필드를 보완하는 것만** 허용한다(필드 추가 규칙 그대로). 새 이벤트 · 새 토픽은 M2에서 더한다.
- **`libs/shared`에는 "세 번째로 필요할 때" 올린다.** 처음엔 그 서비스 안(`shared/` 패키지나 어댑터)에 둔다. 다른 서비스 두 곳에서 같은 것이 또 필요해졌을 때만 `libs/shared`로 옮긴다. 두 번째까지는 복사를 허용한다.
- **M1이 끝날 때까지 인프라 작업은 하지 않는다.** 지표 · 관측 · 배포 개선, 새 dev 도구가 여기에 든다. 막히면 우회하고 M1 뒤 목록에 적는다. 깨진 것을 고치는 일만 예외다.

### 예외: HTTP status는 카테고리가 정한다

- 서비스 예외는 `libs/kernel`의 sealed `DomainException` 카테고리(`Validation` 400, `Unauthorized` 401, `Forbidden` 403, `NotFound` 404, `Conflict` 409, `Unprocessable` 422, `Unavailable` 503 …) 중 하나를 상속한다. `RuntimeException`을 직접 상속하지 않는다.
- 에러코드 enum은 서비스마다 하나씩(`UserErrorCode`, `AccountErrorCode`, `OrderErrorCode`, `EngineErrorCode`, `StockErrorCode` …) 두고, enum에 HTTP status를 넣지 않는다.

## 모노레포 구조

```
trading-server/
├─ build-logic/               convention plugins (trading.kotlin · trading.spring-service · trading.testing)
├─ gradle/libs.versions.toml  버전은 여기 한 곳에서만 관리
├─ platform/                  api-gateway(진입점, JWT 검증) · discovery-server(Eureka) · config-server(설정, `config-repo/`)
├─ services/<svc>             Gradle 모듈 하나 (domain은 패키지)
├─ libs/                      kernel · shared · contracts
├─ client/                    클라이언트 (KMP, 독립 Gradle 빌드, ADR-0008 · ADR-0009): contract · core · demo(더미 거래소) · web(콘솔, Compose HTML)
├─ infra/                     init-databases.sql · db/<svc>/V*.sql · db/migrate.sh(Flyway, ADR-0015) · kafka/create-topics.sh · kafka/topics.txt(생성) · dev/compose.yml(로컬)
├─ dev                        로컬 개발 인프라 진입점 (`./dev up` · `down` · `reset`). env 예시는 `.env.dev.example`
├─ deploy/                    deploy.sh(배포 진입점, ADR-0013) · docker-compose.yml · nginx/sub.gijun.net.conf · .env.example (실제 .env는 미추적)
└─ docs/                      설계 정본
```

### 모듈과 포트 (대역 195xx)

| 모듈 | 포트 | DB | 역할 |
|---|---|---|---|
| `api-gateway` | 19500 | - | 진입점. JWT 검증, `X-User-*` 헤더 주입, `lb://` 라우팅 |
| `discovery-server` | 19502 | - | Eureka 서버. 서비스가 이름으로 서로를 찾는다 |
| `config-server` | 19504 | - | Config Server(native). 설정 저장소는 이 모듈의 `config-repo/` |
| `user-service` | 19510 | `trading_user` | 회원, 로그인, 토큰 발급 |
| `account-service` | 19512 | `trading_account` | 계좌, 현금 잔고, 보유 종목, 주문 대금 묶기 |
| `order-service` | 19514 | `trading_order` | 주문 접수 · 검증, 주문 상태 |
| `engine-service` | 19516 | `trading_engine` | 매칭 엔진. 종목별 호가창, 체결 |
| `stock-service` | 19518 | `trading_stock` | 종목 마스터, 체결에서 만든 현재가 · 호가 · 캔들 |
| `bot-service` | 19520 | - | 시장 참여자 봇. gateway API로 주문한다 |
| `console` | 19530 | - | 콘솔(`client/web`). nginx 정적 서버, 컨테이너 안은 80 (ADR-0008) |

- **서비스는 넉넉히 나눈다.** 외부 트래픽이 거의 없고 홈서버 메모리에 여유가 있어, 경계를 연습하는 쪽을 택했다 (ADR-0002). 그래도 서비스를 더할 때는 소유할 데이터가 따로 있는지부터 본다.
- 패키지 루트는 `com.gijun.trading.<svc>`다 (`apigateway`, `discoveryserver`, `configserver`, `user`, `account`, `order`, `engine`, `stock`, `bot`).
- 격리: DB `trading_*`, Redis `trading:`(쓰게 되면), 토픽 접두사는 서비스 context 이름.
- 호스트에 노출하는 포트는 gateway(`127.0.0.1:19501`, 컨테이너 안은 19500)와 콘솔(`127.0.0.1:19530`, 컨테이너 안은 80)뿐이다. 콘솔은 `https://sub.gijun.net`(홈서버의 "현재 서브프로젝트" 슬롯)으로 공개한다. 호스트 nginx가 TLS를 끝내고 19530으로 넘긴다. 정본은 `deploy/nginx/sub.gijun.net.conf`이고 사람이 적용한다. 홈서버의 19500은 업무틀(personal-work-flow)이 쓴다.

## 서비스 내부 구조 (헥사고날 + CQRS)

의존 방향은 항상 **바깥 → 안쪽**이다. domain과 application은 infrastructure를 모른다. 앱은 Gradle 모듈 하나이고 domain은 그 안의 패키지라, 방향은 **Konsist 테스트로 강제한다.**

```
services/<svc>/   com.gijun.trading.<svc>/
├─ domain/                 <aggregate>/{model, vo, enums, service, exception}   ← 순수 Kotlin (stdlib · kernel · contracts만)
├─ shared/                 domain/exception/<Svc>ErrorCode.kt · infrastructure/config · web/common
├─ application/            레이어 우선 · 평면
│   ├─ dto/command · dto/query · dto/result
│   ├─ handler/<Agg>CommandHandler.kt · <Agg>QueryHandler.kt
│   ├─ port/inbound/<Agg>CommandUseCases.kt · <Agg>QueryUseCases.kt
│   └─ port/outbound/{persistence, message, cache, client}/
└─ infrastructure/adapter/
    ├─ inbound/web/<aggregate>/<Name>WebAdapter.kt + dto/
    ├─ inbound/message/         Kafka 리스너
    └─ outbound/{persistence/<aggregate>/(<Agg>Table · <Agg>PersistencePortAdapters), message, cache, client}
```

- 패키지 경로는 전부 소문자 한 단어(복합어는 붙여 쓴다). 애그리거트 디렉터리는 단수. 방향 패키지는 **`inbound` / `outbound`**.
- **REST 진입점은 `<이름>WebAdapter`** 다. HTTP를 벗겨 커맨드로 바꾸는 일만 하고 판단은 하지 않는다. Kafka 리스너도 같다.
- **인바운드 포트는 1 UseCase = 1 메서드.** 한 핸들러가 command UseCase와 query UseCase를 함께 구현하지 않는다.
- 아웃바운드 포트의 인프라 접미사는 고정: DB `Persistence`, Kafka `Message`, Redis `Cache`, HTTP `Client`.
- 응답 DTO는 도메인 모델을 그대로 직렬화하지 않는다. 매핑은 DTO companion의 `from()`, 요청 쪽은 `toCommand()` / `toQuery()`.
- **포트, 핸들러, WebAdapter는 전부 `suspend fun`** 이다. Kafka 리스너만 예외로 일반 함수 + `runBlocking` 경계.
- application에서 Spring 어노테이션은 **핸들러의 `@Service` 하나만** 허용한다.
- 도메인 모델은 **`<Name>Model`** 접미사. 계약 페이로드는 `<Event>V<N>`.
- 포매팅은 ktlint(`ktlint_official`). `./gradlew spotlessApply`.
- **소스(`*.kt`, `*.kts`)에 주석을 쓰지 않는다.** KDoc · `TODO` 포함. 근거는 `docs/`에 적는다.

## 인증 (gateway)

- **JWT 검증은 gateway 한 곳**에서 한다. 신원은 `X-User-Id` 등 헤더로 서비스에 넘긴다. 클라이언트가 보낸 `X-User-*`는 gateway가 항상 지우거나 덮어쓴다.
- 서비스는 토큰을 검증하지 않고 헤더의 신원만 믿는다.
- 유저 데이터(회원가입 · 로그인 · 토큰 발급)는 `user-service`가 갖는다. 토큰은 `user-service`가 ES256으로 서명하고 gateway가 공개키(env `JWT_PUBLIC_KEY`)로 검증한다 (ADR-0004).

## 인프라 (홈서버 공유)

- 공유 인프라: `infra-postgres`(pg16, 5432), `infra-redis`(redis 8, requirepass), `infra-kafka`(4.4.0 단일 브로커). 네트워크는 `infra-net`(external) + `trading-net`.
- Postgres에는 `postgres` 롤이 없다. DB · 롤 생성은 admin superuser로 하고, **앱은 전용 롤 `trading_app`으로만 접속한다.**
- **Kafka 토픽은 `infra/kafka/create-topics.sh`로 명시적으로 만든다.** 자동 생성에 기대지 않는다. 토픽 · 파티션 수의 정본은 `TradingTopics.PARTITIONS` 하나다. 스크립트는 거기서 만든 `infra/kafka/topics.txt`(DLT 포함)를 읽는다. `TradingTopics`를 고치면 `./gradlew :libs:contracts:generateTopics`로 다시 만들고, 어긋나면 `TopicsFileTest`가 빌드를 실패시킨다. 앱은 기동 때 파티션 수를 검증한다. **파티션 수는 나중에 늘리지 않는다** (키→파티션 매핑이 바뀌어 순서가 깨진다). RF는 1.
- **관측 인프라(Grafana · Loki · Tempo · Alloy)는 lab-server가 소유한다.** 이 저장소는 띄우지 않는다. 로그는 stdout JSON, trace는 Micrometer Tracing(OTel bridge) → OTLP(env `OTLP_TRACING_ENDPOINT`), 지표는 `/actuator/prometheus`를 lab-server가 `lab-otlp` 망에서 긁어 간다 (ADR-0014). 지표 이름을 바꾸면 lab-server 대시보드가 깨진다. 관측이 죽어도 거래는 멈추지 않는다.
- 호스트 IP · 계정명 · 시크릿 · API 키 · webhook URL을 저장소에 커밋하지 않는다 (`.env` / `deploy/.env`, 미추적). fallback 기본값을 두지 않는다. 값이 없으면 부팅 실패가 정상이다.
- **DB URL 환경변수는 서비스별로 따로 둔다** (`USER_DB`, `ACCOUNT_DB`, `ORDER_DB`, `ENGINE_DB`, `STOCK_DB`). 하나로 합치면 조인하고 싶어지고 경계가 무너진다.
- 서비스마다 `mem_limit`을 지정한다.
- **기동 순서**: `config-server` · `discovery-server` → gateway · 서비스. 서비스의 로컬 `application.yml`에는 이름과 `spring.config.import: configserver:${CONFIG_SERVER_URL}`만 두고, 포트 · DB · group-id는 `config-repo/`에 둔다. Config Server에 붙지 못하면 부팅 실패가 정상이다.
- `config-server`와 `discovery-server`는 서블릿(Spring MVC) 앱이다. WebFlux · 코루틴 규칙은 gateway와 `services/`에 적용한다.
- 시크릿은 `config-repo/`에 두지 않는다. 값은 `${ENV}` 자리표시자로 적고 각 서비스가 자기 env로 푼다.

## 리뷰 체크리스트 (Claude가 리뷰할 때)

코드 스타일 · 네이밍은 `../fds-service/docs/conventions/`를 근거로 지적한다. 아래는 그보다 우선하는 설계 위반 항목이다.

1. 다른 서비스에 쓰기 HTTP 호출이 있는가 → 반려
2. 정합성 불변식을 위반하는가 (한 값을 두 서비스가 고치는가, 상태를 전이 없이 바꾸는가)
3. Kafka 소비자가 멱등인가, 멱등 기록이 도메인 변경과 같은 트랜잭션인가
4. `@Transactional`, JDBC, 마이그레이션 라이브러리, Reactor Kafka, OpenFeign이 들어왔는가
5. domain 패키지가 Spring/Exposed/Kafka/Jackson · `libs/shared` · 같은 앱의 `application`/`infrastructure`/`shared`(`shared/domain/exception` 제외)를 import하는가, 금액 · 수량에 부동소수점을 쓰는가, `Instant.now()`를 직접 부르는가
6. `contracts`에 한 서비스 사정이 들어갔는가, `shared`에 도메인 지식이 들어갔는가
7. 이벤트 계약에서 필드 삭제 · 의미 변경이 있는가 (→ 새 버전 토픽)
8. 서비스가 JWT를 직접 검증하는가, 외부 응답을 정규화 없이 저장 · 직렬화하는가
9. 시크릿, API 키, webhook URL이 들어갔는가

## 문서 규칙

- 되돌리기 어려운 결정(스택, 경계, 데이터 소유권, 메시지 계약)은 `docs/adr/`에 ADR로 남긴다. 상태는 `Proposed → Accepted → Superseded/Deprecated`.
- 기능 설계는 `docs/design/F{번호}-{slug}.md`, 마일스톤 계획은 `docs/plan/M<n>-<slug>.md`와 단계 파일 `docs/plan/M<n>/<NN>-<slug>.md`에 둔다.
- **설계 문서(design · ADR 본문)는 완성형으로 둔다.** "(날짜) 추가함" 같은 진행 메모를 넣지 않는다. 진행 상황은 단계 파일에만 적고, 단계를 끝내면 그 파일의 체크만 고친다. 결정 이력은 ADR · git에 있다.
