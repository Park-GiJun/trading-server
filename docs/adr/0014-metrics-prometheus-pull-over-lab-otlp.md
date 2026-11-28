# ADR-0014. 앱 지표는 `/actuator/prometheus`로 내고 lab-server가 `lab-otlp` 망에서 긁어 간다

- 상태: Accepted · 2026-11-28
- 관련: [ADR-0002](0002-discovery-and-config-server.md), [ADR-0007](0007-outbox-relay.md), [ADR-0013](0013-deploy-jars-outside-image-changed-only.md), `CLAUDE.md` "인프라 (홈서버 공유)"

## 맥락
- 관측 인프라(Grafana · Prometheus · Loki · Tempo · Alloy)는 lab-server가 소유한다. 이 저장소는 띄우지 않는다.
- 로그(stdout JSON → Alloy → Loki), 컨테이너 지표(cadvisor), DB(postgres-exporter), Kafka 토픽 · lag(kafka-exporter), trace(OTLP → Alloy → Tempo)는 이미 이어져 있다.
- 앱 지표(HTTP 지연, JVM, R2DBC 풀, Kafka 리스너 · 템플릿, outbox)는 없었다. actuator는 `health,info`만 열었고 Micrometer 레지스트리는 OTLP 하나(내보내기 꺼짐)뿐이었다.
- ADR-0007은 outbox 지연이 주문 한 건에 세 번 쌓인다고 보고, 측정을 M3로 미뤘다. 재려면 지표가 먼저 있어야 한다.
- gateway와 서비스는 trace 때문에 이미 lab-server의 `lab-otlp` 망에 붙어 있다. config-server · discovery-server는 `trading-net`에만 있었다.

## 결정
- **Spring 앱 9개 모두 `micrometer-registry-prometheus`를 갖고 `/actuator/prometheus`를 연다.** 의존성은 convention plugin `trading.spring-service` 한 곳에 둔다. 관리 포트는 따로 두지 않는다 (앱 포트 그대로).
- **lab-server가 당겨 간다(pull).** 수집기(Alloy)가 `lab-otlp` 망에서 `<container_name>:<포트>/actuator/prometheus`를 긁는다. 그래서 config-server · discovery-server도 `lab-otlp`에 붙인다. 대상 목록 · 주기 · 라벨은 lab-server가 정한다.
- **OTLP 지표 push는 쓰지 않는다** (`management.otlp.metrics.export.enabled: false` 유지). trace만 OTLP로 보낸다.
- **공통 태그 `application=${spring.application.name}`** 을 모든 지표에 붙인다. 설정은 서비스 · gateway는 `config-repo/application.yml`, Config Server를 쓰지 않는 config-server · discovery-server는 각자의 `application.yml`에 같은 값으로 둔다.
- **히스토그램은 대시보드가 분위수를 계산하는 지표에만 켠다**: `http.server.requests`, `http.client.requests`, `spring.kafka.listener`, `spring.kafka.template`, `spring.cloud.gateway.requests`, `trading.outbox.lag`.
- gateway는 `spring.cloud.gateway.server.webflux.metrics.enabled: true`로 라우트별 지표를 낸다. gateway의 `/actuator/prometheus`는 인증 없이 연다 (`/actuator/health`와 같다).
- **`libs/shared`가 공통 계측 두 가지를 더한다.** 둘 다 Micrometer가 classpath에 있을 때만 붙는다.
  - `trading.outbox.lag`(Timer, 태그 `topic`): outbox 행의 `created_at`(커밋)부터 Kafka ack까지. 측정 시각은 relay의 `Clock`.
  - `trading.outbox.failed`(Counter, 태그 `topic` · `exception`): 보내기 실패. relay는 실패하면 그 행에서 멈추므로(ADR-0007) 이 값이 오르고 `lag`이 끊기면 outbox가 막힌 것이다.
  - `r2dbc.pool.{acquired,allocated,idle,pending,max.allocated,max.pending}`(Gauge, 태그 `name=trading`): Exposed가 쓰는 `ConnectionPool`. Boot의 R2DBC 자동 설정을 쓰지 않아 Boot가 대신 달아 주지 않는다. 이름은 Boot의 것과 같게 둔다.

## 대안
- **OTLP 지표 push(Alloy가 받아 Prometheus로)**: trace와 경로가 같아진다. 대신 앱마다 push 주기 · 실패 처리가 생기고, 지표가 안 들어올 때 앱이 죽었는지 수집이 끊겼는지 Prometheus의 `up`으로 가를 수 없다. lab-dashboard가 이미 pull이다.
- **관리 포트를 따로 둔다**: gateway에서 actuator를 공개 경로와 떼어 놓을 수 있다. 지금 gateway는 호스트 `127.0.0.1`에만 열리고 nginx가 프록시하지 않는다. 포트가 9개 더 생기는 값을 치를 이유가 아직 없다. gateway를 공개하게 되면 다시 본다.
- **Prometheus를 `trading-net`에 붙인다**: lab-server 컨테이너가 이 저장소의 내부 망에 들어온다. 소유 경계가 흐려진다.
- **Eureka 서비스 디스커버리로 대상을 찾는다**: config-server · discovery-server는 Eureka에 등록하지 않아 빠진다. 대상이 9개로 고정이라 정적 목록이 단순하다.
- **R2DBC 쿼리 span(r2dbc-proxy + observation)**: Exposed는 코루틴에서 쿼리를 돌려 관측 컨텍스트가 스레드에 없을 때가 많다. 그러면 쿼리마다 루트 trace가 생기고, outbox relay가 200ms마다 읽는 쿼리만으로 Tempo가 찬다. 지금은 풀 지표만 둔다.

## 결과
- 대시보드 · 경보는 lab-server 저장소에 있다. 이 저장소에서 지표 이름(위 목록과 Boot · Spring Kafka · Gateway 기본 이름)을 바꾸면 lab-server 대시보드가 깨진다. 이름을 바꿀 때는 lab-server를 같이 고친다.
- 관측이 죽어도 거래는 멈추지 않는다. pull이라 수집기가 없으면 아무도 긁지 않을 뿐이다.
- 히스토그램 버킷만큼 시계열이 는다. 서비스 9개 규모에서는 문제가 아니다. 늘면 히스토그램 대상을 줄인다.
- outbox → Kafka 전송 span은 HTTP 요청의 trace와 이어지지 않는다 (relay가 따로 돈다). 잇으려면 outbox 행에 `traceparent`를 적어야 하고 스키마가 바뀐다. 필요해지면 따로 결정한다.
