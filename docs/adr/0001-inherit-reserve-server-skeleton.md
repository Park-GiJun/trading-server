# ADR-0001. 스택 · 컨벤션 · 골격은 reserve-server(fds-service 계열)를 승계한다

- 상태: Accepted · 2026-11-18
- 관련: `CLAUDE.md`, [M0](../plan/M0-bootstrap.md)

## 맥락
- 이전 trading-server는 스캐폴드와 회원가입 슬라이스 하나에서 멈췄고, Config Server를 두는 다른 구조였다. 저장소를 지우고 새로 시작한다.
- 같은 홈서버에서 같은 스택으로 만든 sibling 저장소(`fds-service` → `reserve-server`)에 빌드 · 공유 모듈 · 배포 구성이 이미 있다.
- 골격과 배선을 처음부터 다시 만드는 구간이 가장 길고 배우는 것이 적다.

## 결정
- **스택은 reserve-server와 같다**: Kotlin 2.3 · JDK 25 · Spring Boot 4.1(WebFlux + 코루틴) · Spring Cloud Gateway · Exposed DSL(R2DBC) · PostgreSQL · `spring-kafka` · Micrometer Tracing(OTel). OpenFeign · Reactor Kafka · JDBC는 쓰지 않는다. Eureka · Config Server는 승계하지 않고 이 저장소에서 따로 정했다 ([ADR-0002](0002-discovery-and-config-server.md)).
- **골격을 그대로 가져와 이름만 바꾼다**: `build-logic`(convention plugins), `gradle/libs.versions.toml`, `libs/{kernel,shared,contracts}`, 빈 서비스 뼈대, `Dockerfile` · `Jenkinsfile` · `deploy/docker-compose.yml`, `infra/` 스크립트.
- **이름**: 패키지 루트 `com.gijun.trading`, 포트 대역 195xx, DB `trading_*`, 앱 롤 `trading_app`, 설정 접두사 `trading.*`. 공통 yml(`reserve-common.yml`)의 내용은 Config Server의 `config-repo/application.yml`로 옮겼다.
- **도메인은 가져오지 않는다**: 예약 도메인의 토픽 상수 · 값 타입(`SlotId` 등) · 수집 코드 · 콘솔은 뺐다. `TradingTopics`는 상수 없이 시작한다.
- **서비스 구성은 승계하지 않는다**: [ADR-0002](0002-discovery-and-config-server.md)에서 따로 정했다.

## 대안
- **이전 trading-server를 이어 간다**: Config Server 구조를 유지해야 하고, 지금 쓰는 컨벤션(Exposed R2DBC, `TransactionPort`, 헥사고날 패키지)과 달라 결국 다시 쓴다.
- **빈 저장소에서 새로 세운다**: 골격 구간을 한 번 더 지나야 한다.

## 결과
- 골격 구간이 짧아지고 세 저장소의 규칙이 같아 리뷰 기준을 그대로 쓴다.
- reserve-server에서 미뤄 둔 것도 함께 넘어온다: gateway JWT 검증 필터, 서비스 Konsist 규칙, outbox 공통 코드(표 정의 · 포트 · relay)가 없다.
- 서비스 구성이 바뀌면 모듈 이름 · 포트 · DB · compose · gateway 라우트를 함께 고쳐야 한다.
