# ADR-0007. outbox는 서비스마다 한 줄로 도는 relay가 `id` 순으로 보내고, 실패하면 멈춘다

- 상태: Accepted · 2026-11-22
- 관련: [F001 §7 · §9](../design/F001-core-trading-loop.md), [ADR-0003](0003-order-saga-and-data-ownership.md), [ADR-0005](0005-matching-engine-state.md), [ADR-0006](0006-engine-output-order-absorbed-by-quantity.md), `CLAUDE.md` "Kafka 규칙"

## 맥락
- DB 변경과 함께 나가야 하는 이벤트는 전부 outbox를 거친다 (F001 §7). 다섯 DB의 `V1__init.sql`에 `outbox(id, topic, msg_key, payload, created_at, sent_at)`가 있고, 이 표를 Kafka로 옮기는 코드가 아직 없다.
- 이벤트 누락은 허용하지 않는다. 지연은 허용한다.
- 한 종목의 체결 · 취소, 한 사람의 주문은 같은 키 안에서 순서가 지켜져야 한다 (F001 §7 "파티션 키의 이유").
- 서비스는 지금 인스턴스 하나씩이다. 엔진은 하나로 고정이다 (ADR-0005).

## 결정
- **relay는 `libs/shared`의 공통 코드이고, DB가 있는 서비스마다 프로세스 안에서 한 줄로 돈다.** 동시에 두 배치를 보내지 않는다.
- **읽기**: `sent_at IS NULL`인 행을 `id` 오름차순으로 `batch-size`개 읽는다.
- **보내기**: 행 하나씩 `KafkaTemplate.send(topic, msg_key, payload)`의 ack를 기다린 뒤 다음 행으로 간다. `payload`는 outbox에 적힌 envelope JSON을 그대로 보낸다.
- **기록**: ack를 받은 행의 `sent_at`을 적는다. 행은 지우지 않는다.
- **실패**: 한 행이 실패하면 그 배치를 거기서 멈추고, 이미 ack 받은 행까지만 `sent_at`을 적는다. 다음 주기에 같은 행부터 다시 보낸다. **건너뛰지 않는다.** DLT로 보내지 않는다.
- **주기**: 보낼 행이 없으면 `poll-interval`만큼 쉬고, 배치를 가득 채워 보냈으면 쉬지 않고 이어서 읽는다. 값은 `config-repo/application.yml`의 `trading.outbox.poll-interval`(200ms) · `trading.outbox.batch-size`(100).
- **전달 보장은 at-least-once다.** ack 뒤 `sent_at`을 적기 전에 죽으면 같은 행이 다시 나간다. 소비자가 `processed_event(consumer, eventId)`로 흡수한다.
- **outbox에 쓰는 쪽**은 도메인 변경과 같은 `TransactionPort.write { }` 안에서 행을 넣는다. 어댑터는 트랜잭션을 열지 않는다.

## 대안
- **커밋 뒤 바로 `send()`(outbox 없이)**: 커밋과 전송 사이에 죽으면 이벤트가 사라진다. 누락을 허용하지 않으므로 쓸 수 없다.
- **CDC(Debezium)로 outbox 표를 읽는다**: 폴링 지연이 없고 커밋 순서를 그대로 따른다. Kafka Connect와 복제 슬롯을 홈서버에 더 띄워야 한다. 처리량이 폴링으로 모자라면 다시 본다.
- **Kafka 트랜잭션**: DB와 Kafka를 한 트랜잭션으로 묶지는 못한다. outbox가 여전히 필요하다.
- **실패한 행을 건너뛰고 나중에 보낸다**: 같은 키의 순서가 깨진다 (체결보다 뒤의 체결이 먼저 나간다).
- **여러 인스턴스가 `FOR UPDATE SKIP LOCKED`로 나눠 보낸다**: 처리량은 늘지만 같은 키의 행이 서로 다른 인스턴스에서 뒤바뀌어 나갈 수 있다.

## 결과
- 이벤트는 커밋부터 최대 `poll-interval`만큼 늦게 나간다. 주문 한 건이 체결까지 outbox를 세 번 거치므로(order → account → order → engine) 지연이 쌓인다. M3 부하 테스트에서 측정한다.
- Kafka가 내려가 있으면 outbox에 행이 쌓이고 서비스의 DB 쓰기는 계속된다. 올라오면 `id` 순으로 이어서 나간다.
- **`id` 순서는 INSERT 순서이지 커밋 순서가 아니다.** 동시에 열린 두 트랜잭션은 `id`가 큰 쪽이 먼저 커밋돼 먼저 나갈 수 있다. 같은 키의 순서가 필요한 곳은 한 줄로 쓰는 쪽이 지킨다: 엔진은 종목 하나를 한 스레드로 처리하고(ADR-0005), 소비자가 낸 이벤트는 파티션 하나를 순서대로 처리한 결과다. 서로 다른 주문 사이의 순서에는 기대지 않는다.
- 서비스를 여러 인스턴스로 늘리면 relay가 둘이 되어 순서가 깨진다. 그때는 relay를 하나만 돌리는 방법(advisory lock 등)을 새 ADR로 정한다.
- 보낸 행(`sent_at IS NOT NULL`)이 계속 쌓인다. 정리는 필요가 보이면 따로 정한다. 부분 인덱스 `idx_outbox_unsent`가 있어 읽기는 느려지지 않는다.
- outbox 표에 trace 정보 컬럼이 없어, 요청의 trace가 relay에서 끊긴다. 이어 붙이려면 컬럼을 더하는 마이그레이션이 필요하다.
