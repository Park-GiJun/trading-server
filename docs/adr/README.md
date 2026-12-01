# ADR 목록

| # | 제목 | 상태 |
|---|---|---|
| [0001](0001-inherit-reserve-server-skeleton.md) | 스택 · 컨벤션 · 골격은 reserve-server(fds-service 계열)를 승계한다 | Accepted |
| [0002](0002-discovery-and-config-server.md) | 서비스를 넉넉히 나누고 Eureka · Config Server를 둔다 | Accepted |
| [0003](0003-order-saga-and-data-ownership.md) | 돈은 account, 주문 상태는 order, 체결은 engine이 갖고 주문은 사가로 흐른다 | Accepted |
| [0004](0004-jwt-es256-gateway-verification.md) | 접근 토큰은 user-service가 ES256으로 서명하고 gateway가 공개키로 검증한다 | Accepted |
| [0005](0005-matching-engine-state.md) | 호가창은 메모리에서 매칭하고, 정본은 같은 트랜잭션으로 쓴 DB 행이다 | Accepted |
| [0006](0006-engine-output-order-absorbed-by-quantity.md) | 엔진 출력의 순서 비보장은 소비자가 수량으로 흡수한다 | Accepted |
| [0007](0007-outbox-relay.md) | outbox는 서비스마다 한 줄로 도는 relay가 `id` 순으로 보내고, 실패하면 멈춘다 | Accepted |
| [0008](0008-console-frontend-kmp-compose-html.md) | 콘솔은 Kotlin Multiplatform JS + Compose HTML 로 만들고, 백엔드 없이 더미 거래소로 먼저 화면을 완성한다 | Accepted |
| [0009](0009-client-platform-layers.md) | 클라이언트는 `client/` 하나의 빌드에서 계약 · 공통 · 어댑터 · 플랫폼 앱 계층으로 나눈다 | Accepted |
| [0010](0010-tick-size-by-price-band.md) | 호가 단위는 종목이 아니라 가격대가 정한다 | Accepted |
| [0011](0011-gateway-is-not-a-bff.md) | gateway는 BFF로 쓰지 않고, 화면용 조합은 지금 두지 않는다 | Accepted |
| [0012](0012-api-version-by-header.md) | API 버전은 요청 헤더 `X-API-Version`으로 받고 경로에 넣지 않는다 | Accepted |
| [0013](0013-deploy-jars-outside-image-changed-only.md) | jar 는 Gradle 한 번으로 이미지 밖에서 만들고, 배포는 바뀐 것만 고른다 | Accepted |
| [0014](0014-metrics-prometheus-pull-over-lab-otlp.md) | 앱 지표는 `/actuator/prometheus`로 내고 lab-server가 `lab-otlp` 망에서 긁어 간다 | Accepted |
| [0015](0015-flyway-container-outside-apps.md) | 마이그레이션은 앱 바깥의 Flyway 컨테이너가 앱 롤로 적용한다 | Accepted |

템플릿: 맥락 → 결정 → 대안 → 결과(트레이드오프)
