# M0-01. 저장소 골격

> 근거: [ADR-0001](../../adr/0001-inherit-reserve-server-skeleton.md) · [ADR-0002](../../adr/0002-discovery-and-config-server.md). 선행: 없음.
> 끝나면: M0 DoD 가운데 설계(F001)를 뺀 나머지가 닫힌다.
> 순서: 이식(1·2) → 플랫폼(3) → 빈 서비스(4) → DB(5) → gateway(6) → 토픽(7) → 배포(8) → 확인(9).

## 스캐폴드 현황 (2026-11-18, Claude)

`../reserve-server`의 골격을 복사해 이름을 바꾸고, 서비스 구성을 넓히고 Eureka · Config Server를 더했다 (사용자 위임). 도메인 코드 · 콘솔 · 예약 토픽 · 예약 값 타입은 가져오지 않았다.

- `./gradlew build` BUILD SUCCESSFUL (전 모듈 컴파일, `libs/contracts` · `libs/shared` 테스트 포함).
- 개발 PC에서 jar로 띄워 확인한 것:
  - `config-server`(19504) · `discovery-server`(19502) 기동, `/actuator/health` 200. Config Server가 `account-service`의 설정(`account-service.yml` + `application.yml`)을 내준다.
  - `api-gateway` · `bot-service`가 Config Server에서 설정을 받아 기동하고(`/actuator/health` 200) Eureka에 등록된다.
  - `account-service`는 가짜 DB 주소로 띄우면 Config Server에서 설정을 받은 뒤 `tradingR2dbcDatabase` 생성 때 DB 접속에서 실패한다 (DB가 없으면 부팅 실패가 정상).
- 홈서버 DB 5개와 롤 `trading_app`을 만들고 `V1__init.sql`을 적용했다(DB · 표 소유자 `trading_app`). 개발 PC에서 `user` · `account` · `order` · `engine` · `stock`을 이 DB로 띄워 `/actuator/health` 200과 Eureka 등록을 확인했다.
- 스캐폴드 때 확인하지 못했던 Kafka 연결 · gateway의 `lb://` 라우팅 · docker compose 기동은 9단계에서 홈서버로 확인했다 (아래 "9단계 확인 결과").
- **없는 것**: outbox 공통 코드(`V1__init.sql`에 표만 있다), 콘솔.
- gateway 라우트(`/api/users/**` · `/api/auth/**` · `/api/accounts/**` · `/api/orders/**` · `/api/stocks/**`)는 [F001 §6](../../design/F001-core-trading-loop.md)의 진입점 표와 같다.

## 단계

- [x] 1. `build-logic` · `gradle/libs.versions.toml` · 루트 `settings.gradle.kts` 이식. convention plugin 이름 `trading.kotlin` · `trading.spring-service` · `trading.testing` (Claude)
- [x] 2. `libs/{kernel,shared,contracts}` 이식. `TradingTopics`는 상수 없이, 값 타입은 `UserId` · `Money`만 (Claude)
- [x] 3. 플랫폼: `platform/config-server`(native, `config-repo/`) · `platform/discovery-server`(Eureka). 공통 설정은 `config-repo/application.yml`로 옮겼다 (Claude)
- [x] 4. 빈 서비스 6개(`user` 19510 · `account` 19512 · `order` 19514 · `engine` 19516 · `stock` 19518 · `bot` 19520): 앱 클래스 · 로컬 `application.yml` · `config-repo/<svc>-service.yml` · 패키지 뼈대, 실제 DB로 기동 확인. Konsist 규칙은 `libs/shared` testFixtures의 `ServiceArchitectureSpec` 하나에 두고 서비스마다 `<Svc>ArchitectureTest`가 상속한다 (Claude, 사용자 위임)
- [x] 5. 홈서버에 DB 5개(`trading_user` · `trading_account` · `trading_order` · `trading_engine` · `trading_stock`)와 롤 `trading_app` 생성, `V1__init.sql` 적용 (`infra/db/README.md`). `deploy/.env` 작성 (Claude 실행 · 기록)
- [x] 6. gateway: `lb://` 라우트는 있다. JWT 검증 필터 + `X-User-*` 주입 · 클라이언트 `X-User-*` 제거. 서명 방식은 [ADR-0004](../../adr/0004-jwt-es256-gateway-verification.md)(Accepted, ES256 · 공개키 env `JWT_PUBLIC_KEY`) (사용자)
- [x] 7. 토픽: [F001 §7](../../design/F001-core-trading-loop.md)의 이벤트 계약대로 `TradingTopics`와 `create-topics.sh`의 `TOPICS`에 같은 파티션 수로 더하고, 서비스가 `RequiredTopics`로 기동 때 검증한다 (사용자)
- [x] 8. 배포: `deploy/docker-compose.yml`은 있다(플랫폼 3 + 서비스 6, 호스트 노출은 gateway `127.0.0.1:19501`, `mem_limit`, 플랫폼 healthcheck). Jenkins 잡 `trading-server`와 Secret file `trading-server-env` 등록 (사용자)
- [x] 9. 확인: 전 서비스가 Eureka에 등록, gateway `/actuator/health` 200과 도커 네트워크 안에서 각 서비스 `/actuator/health` UP, gateway의 `/api/**` 요청이 서비스까지 닿는지, DB 5개 접속, trace 한 줄이 Tempo에 뜨고 Loki에서 `traceId`로 묶이는지 (사용자 실행, Claude 기록)

## 확인 기준

- Eureka(`discovery-server:19502`)에 gateway와 서비스 6개가 등록돼 있다
- gateway `127.0.0.1:19501/actuator/health` 200. 각 서비스 `/actuator/health`는 도커 네트워크 안에서 직접 본다 (gateway 라우트는 `/api/**`만 넘겨 서비스 actuator는 gateway로 닿지 않는다)
- gateway 경유 `/api/**` 요청이 해당 서비스까지 닿는다
- 서비스가 자기 DB로만 접속하고(`trading_app`), 다른 서비스 DB를 모른다
- Tempo에서 gateway → 서비스 span이 한 trace, Loki 로그에 같은 `traceId`

## 9단계 확인 결과 (2026-11-20, 홈서버, Jenkins `trading-server` #3)

- Eureka에 gateway와 서비스 6개가 `trading-*` 컨테이너 이름으로 UP이다. 컨테이너 9개 재시작 0.
- gateway health `127.0.0.1:19501/actuator/health` 200. 서비스 health는 도커 네트워크 안에서 직접 확인했다(6개 UP).
- gateway → 서비스 라우팅은 `/api/stocks/**`(stock) · `/api/auth/**`(user) 요청이 서비스까지 닿는 것으로 확인했다.
- DB 5개에 `trading_app`으로 접속한다. 서비스 4개가 기동 때 "필수 토픽 검증 완료"를 남긴다. 보호 경로는 토큰 없이 401이다.
- Tempo: 한 trace에 `api-gateway`와 `stock-service` span이 함께 있다(`user-service`도 같다). Loki: 같은 `traceId`로 `trading-stock-service` 로그가 검색된다.
- 이때 매핑 없는 경로(`GET /api/stocks/005930`)에 서비스가 404 대신 500 `INTERNAL_ERROR`로 답하는 것을 찾았다. `GlobalExceptionHandler`가 프레임워크 예외를 그 status로 답하게 고쳤다 ([F001 §6](../../design/F001-core-trading-loop.md)). 재배포 뒤 홈서버에서 404를 다시 확인한다.

## reserve-server에서 바꾼 것

| 항목 | reserve | trading |
|---|---|---|
| 패키지 루트 | `com.gijun.reserve` | `com.gijun.trading` |
| 포트 대역 | 194xx | 195xx (gateway 19500 · discovery 19502 · config 19504 · user 19510 · account 19512 · order 19514 · engine 19516 · stock 19518 · bot 19520) |
| DB | `reserve_*` | `trading_user` · `trading_account` · `trading_order` · `trading_engine` · `trading_stock` |
| 앱 롤 | `reserve_app` | `trading_app` |
| 설정 | `reserve-common.yml`(classpath import) + 서비스 yml · `reserve.*` | Config Server의 `config-repo/` · `trading.*` |
| 서비스 주소 | 고정 URL(`reserve.services.<svc>.url`) | Eureka(`lb://<svc>-service`) |
| DB env | `CATALOG_DB` · `BOOKING_DB` · `PAYMENT_DB` · `NOTIFICATION_DB` | `USER_DB` · `ACCOUNT_DB` · `ORDER_DB` · `ENGINE_DB` · `STOCK_DB` |
| 서비스 | catalog · reservation · payment · notification | user · account · order · engine · stock · bot |
| 뺀 것 | - | catalog 수집 코드, 콘솔(`frontend/`), nginx 설정, 예약 토픽 6개, `SlotId` · `FacilityId` · `ReservationId` |

## Konsist 규칙 (`ServiceArchitectureSpec`)

서비스마다 `main` 소스를 스캔해 18개를 검사한다. 위반을 넣은 probe 파일로 import · 시각 · 부동소수점 · 예외 상속 · `Model` 접미사 · 주석 규칙이 실패하는 것을 확인했다 (2026-11-19).

| 묶음 | 규칙 |
|---|---|
| domain | import는 `kotlin.` · `java.` · `libs/kernel` · `contracts.vo` · 자기 `domain` · `shared.domain.exception`만. `now()` · `Clock.system*` 금지. `Double` · `Float` 금지. `domain/**/model`의 클래스는 `Model` 접미사 |
| application | `infrastructure` · `shared.infrastructure` · `shared.web` · Exposed · Kafka · Jackson · R2DBC · Reactor import 금지. Spring은 handler의 `@Service`만 |
| 포트 · 핸들러 | 인바운드 포트는 `UseCase` 접미사 + 메서드 하나. 포트 메서드는 전부 `suspend`. 아웃바운드 포트는 패키지에 맞는 `Persistence` · `Message` · `Cache` · `Client` 접미사. 한 핸들러가 command · query UseCase를 함께 구현하지 않는다 |
| 어댑터 | `WebAdapter`의 공개 메서드는 `suspend`. `Controller` 이름 금지. `@KafkaListener`는 `suspend` 금지. 조회 클라이언트에 `@Post/Put/Patch/DeleteExchange` 금지 |
| 서비스 전체 | `@Transactional` · Spring JDBC · Flyway · Liquibase · Reactor Kafka · OpenFeign · Exposed DAO import 금지. 예외는 `RuntimeException` 계열을 직접 상속하지 않는다. 소스에 주석 금지 |
