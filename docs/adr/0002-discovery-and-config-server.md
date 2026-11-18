# ADR-0002. 서비스를 넉넉히 나누고 Eureka · Config Server를 둔다

- 상태: Accepted · 2026-11-18
- 관련: [ADR-0001](0001-inherit-reserve-server-skeleton.md), `CLAUDE.md` "모듈과 포트" · "인프라"

## 맥락
- 승계한 reserve-server · fds-service는 Eureka와 Config Server를 쓰지 않고(고정 URL, env + 공통 yml), 서비스 수를 아꼈다. 홈서버 메모리를 아끼려는 선택이었다.
- 이 저장소는 외부 트래픽이 거의 없고 홈서버 메모리에 여유가 있다. 서비스 경계와 플랫폼 구성요소를 직접 다뤄 보는 쪽이 목적에 맞다.
- 시뮬레이션이라 봇이 주문을 내고, 주문은 매칭 엔진이 체결한다. 회원 · 계좌 · 주문 · 체결 · 시세 · 봇이 각각 다른 데이터를 갖는다.

## 결정
- **서비스는 여섯으로 시작한다**: `user`(회원 · 로그인) · `account`(잔고 · 보유 종목) · `order`(주문 접수 · 상태) · `engine`(매칭 엔진) · `stock`(종목 · 시세) · `bot`(시장 참여자 봇). 경계의 세부는 F001에서 정한다.
- **서비스 디스커버리는 Eureka**다. `platform/discovery-server`를 두고, gateway 라우트와 서비스 간 조회 클라이언트는 `lb://<svc>-service` 이름으로 찾는다. 주소를 설정에 적지 않는다.
- **설정은 Config Server로 받는다.** `platform/config-server`가 native 모드로 자기 classpath의 `config-repo/`를 내준다. 공통 설정은 `config-repo/application.yml`, 서비스별 설정은 `config-repo/<이름>.yml`이다.
- **서비스의 로컬 `application.yml`에는 이름과 `spring.config.import: configserver:${CONFIG_SERVER_URL}`만 둔다.** `optional:`을 붙이지 않는다. Config Server에 붙지 못하면 부팅이 실패한다.
- **Config Server와 discovery 서버는 서로와 다른 서비스에 기대지 않는다.** 둘 다 로컬 yml만 읽고, Config Server는 Eureka에 등록하지 않는다(서비스는 env `CONFIG_SERVER_URL`로 찾는다).
- **시크릿은 `config-repo/`에 두지 않는다.** 값은 `${ENV}` 자리표시자로 적고 각 서비스가 자기 env로 푼다.
- 나머지 규칙(상태 변경은 Kafka, OpenFeign 금지, Exposed R2DBC, 헥사고날 구조)은 ADR-0001 그대로다.

## 대안
- **고정 URL + env · 공통 yml (승계한 방식)**: 구성요소가 둘 적고 부팅이 단순하다. 홈서버 한 대에서는 이쪽이 실용적이지만, 디스커버리와 중앙 설정을 다뤄 볼 기회가 없다.
- **Config Server의 저장소를 git으로**: 설정 변경 이력과 무중단 갱신이 생기지만 저장소가 하나 더 필요하고 홈서버에서 git 접근을 관리해야 한다. native로 시작하고 필요해지면 바꾼다.
- **`engine`을 `order` 안에 넣는다 / `user`를 `account`에 합친다**: JVM이 줄지만 주문 기록(DB)과 호가창(메모리), 인증과 돈이 한 프로세스에 섞인다.

## 결과
- JVM이 아홉 개다(플랫폼 3 + 서비스 6). 지금 `mem_limit` 합은 약 4GiB다.
- 모든 서비스의 부팅이 Config Server에 의존한다. 기동 순서가 생기고(`config-server` · `discovery-server` → 나머지), 로컬에서 서비스 하나를 띄우려 해도 두 서버가 먼저 떠 있어야 한다.
- 설정을 바꾸려면 `config-server`를 다시 빌드 · 배포하고 해당 서비스를 재시작한다.
- `config-server`와 `discovery-server`는 서블릿(Spring MVC) 앱이라 WebFlux · 코루틴 규칙의 예외다.
- Eureka는 인스턴스 등록 · 해제가 수십 초 늦게 퍼진다. 재배포 직후 잠깐 라우팅이 실패할 수 있다.
- reserve-server · fds-service와 컨벤션이 이 점에서 갈린다. 두 저장소의 "Eureka · Config Server를 쓰지 않는다"는 이 저장소에 적용하지 않는다.
