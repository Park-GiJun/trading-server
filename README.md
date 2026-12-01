# trading-server

모의 주식 거래 MSA. 계좌 · 주문 · 체결 · 시세를 내 서비스가 소유하고, 시장 참여자를 흉내 내는 봇이 주문을 낸다. 학습 · 포트폴리오 프로젝트다. 실제 증권사에 주문을 보내지 않는다.

> **상태: 골격과 설계가 있다.** 핵심 루프 설계는 [F001](docs/design/F001-core-trading-loop.md)이고, 도메인 코드는 M1에서 쓴다. 진행 상황은 [docs/plan/M1-core-loop.md](docs/plan/M1-core-loop.md).

## 구성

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

플랫폼 모듈은 `platform/`, 나머지는 `services/` 아래에 있다.

## 스택

Kotlin 2.3 · JDK 25 · Spring Boot 4.1(WebFlux + 코루틴) · Spring Cloud(Gateway · Eureka · Config Server) · Exposed DSL(R2DBC) · PostgreSQL · Kafka(`spring-kafka`) · Micrometer Tracing(OTel)

골격(`build-logic` · `libs` · 배포 구성)은 `reserve-server`에서 승계했다 ([ADR-0001](docs/adr/0001-inherit-reserve-server-skeleton.md)). 디스커버리와 Config Server는 이 저장소에서 더했다 ([ADR-0002](docs/adr/0002-discovery-and-config-server.md)).

## 빌드 · 실행

```
./gradlew build
```

### 로컬 개발 환경

docker만 있으면 된다. Postgres(DB 5개 + 롤 `trading_app`) · Kafka(단일 브로커)를 띄우고 마이그레이션(Flyway, [ADR-0015](docs/adr/0015-flyway-container-outside-apps.md))과 토픽 생성까지 한 번에 한다.

```
./dev up       # 처음엔 .env.dev 를 .env.dev.example 에서 만든다. 여러 번 해도 안전하다
./dev down     # 내린다 (데이터는 남는다)
./dev reset    # 데이터까지 지우고 다시 up
./dev migrate  # 새 V*.sql 을 더했을 때 · ./dev topics: TradingTopics 를 고쳤을 때 · ./dev status · ./dev psql <svc>
```

Postgres는 `127.0.0.1:15432`, Kafka는 `127.0.0.1:19092`다. 앱은 IDE나 `bootRun`으로 띄우고 env는 `.env.dev`에서 넣는다 (IntelliJ EnvFile, 또는 `set -a; . ./.env.dev; set +a; ./gradlew :services:user-service:bootRun`). Windows는 Git Bash에서 실행한다.

띄우는 순서는 `config-server`(19504) · `discovery-server`(19502) → gateway · 서비스다.

| env | 누가 쓰나 | 내용 |
|---|---|---|
| `CONFIG_SERVER_URL` | gateway · 모든 서비스 | 예: `http://localhost:19504` |
| `EUREKA_URL` | gateway · 모든 서비스 | 예: `http://localhost:19502/eureka/` |
| `EUREKA_INSTANCE_HOSTNAME` | gateway · 모든 서비스 | Eureka 에 등록할 호스트 이름. 로컬은 `localhost`, compose 는 container_name |
| `OTLP_TRACING_ENDPOINT` | gateway · 모든 서비스 | trace 수집 주소 |
| `KAFKA_BOOTSTRAP_SERVERS` | `bot`을 뺀 서비스 | Kafka 주소 |
| `DB_USERNAME` · `DB_PASSWORD` | DB가 있는 서비스 | 앱 롤 `trading_app` |
| `USER_DB` · `ACCOUNT_DB` · `ORDER_DB` · `ENGINE_DB` · `STOCK_DB` | 해당 서비스 | `host:port/database` |

값이 없거나 Config Server · DB에 붙지 못하면 부팅이 실패한다.

## 배포

홈서버 배포는 `bash deploy/deploy.sh --env-file <env 파일>` 하나다. 지난 배포 뒤로 바뀐 모듈만 고르고, jar 는 Gradle 한 번으로 만든 뒤 이미지를 하나씩 빌드한다. 쓰는 법은 [deploy/README.md](deploy/README.md), 근거는 [ADR-0013](docs/adr/0013-deploy-jars-outside-image-changed-only.md).

## 문서

| 문서 | 내용 |
|---|---|
| `CLAUDE.md` | 코드를 만질 때 지키는 규칙 |
| `docs/design/` | 기능 설계. F001은 핵심 루프(경계 · 데이터 · 이벤트 계약 · 불변식) |
| `docs/adr/` | 되돌리기 어려운 결정 |
| `docs/plan/` | 마일스톤 계획과 진행 상황 |
| `infra/db/README.md` | DB · 롤 생성과 마이그레이션 적용 (Flyway, 홈서버 baseline) |
