#!/usr/bin/env bash
# trading Kafka 토픽을 명시적으로 만든다. **어떤 앱보다 먼저 실행한다.**
#
# 브로커가 토픽 자동 생성(기본 파티션 1)을 켜 두었기 때문에, 앱이 먼저 토픽을 건드리면 파티션 1개짜리가 생긴다.
# 파티션 수는 나중에 늘리지 않는다. 늘리면 hash(key) % N 이 바뀌어 키 단위 순서가 깨진다.
# 바꿔야 하면 v{N+1} 토픽으로 옮긴다. 파티션 수는 libs/contracts 의 TradingTopics.PARTITIONS 와 같아야 한다.
#
# 여러 번 실행해도 안전하다. 이미 있는 토픽은 건너뛰고, 마지막에 모든 토픽의 파티션 수를 검증한다.
#
# 사용:
#   홈서버에서 실행 (infra-kafka 컨테이너 안의 CLI 사용, 기본값)
#     ./infra/kafka/create-topics.sh
#   다른 컨테이너 / 원격 브로커
#     KAFKA_CONTAINER=trading-local-kafka ./infra/kafka/create-topics.sh
#     KAFKA_TOPICS_CMD="/opt/kafka/bin/kafka-topics.sh" BOOTSTRAP=kafka:9092 ./infra/kafka/create-topics.sh
set -euo pipefail

BOOTSTRAP="${BOOTSTRAP:-localhost:9092}"
RETENTION_MS=604800000 # 7일
REPLICATION_FACTOR=1   # 브로커 1대

if [[ -n "${KAFKA_TOPICS_CMD:-}" ]]; then
    read -r -a KT <<<"$KAFKA_TOPICS_CMD"
else
    KT=(docker exec "${KAFKA_CONTAINER:-infra-kafka}" /opt/kafka/bin/kafka-topics.sh)
fi

kt() { "${KT[@]}" --bootstrap-server "$BOOTSTRAP" "$@"; }

# 형식: "<토픽> <파티션수> dlt". 예: "order.order.placed.v1 6 dlt"
# 토픽 파티션수 DLT여부. 소비되는 토픽에는 DLT 를 만든다 (DefaultErrorHandler → DeadLetterPublishingRecoverer).
# DLT 는 원본과 같은 파티션 수로 만든다 (recoverer 가 같은 파티션 번호로 보낸다).
TOPICS=(
    "user.user.registered.v1 3 dlt"
    "stock.listing.listed.v1 3 dlt"
    "order.order.placed.v1 6 dlt"
    "account.hold.placed.v1 6 dlt"
    "account.hold.rejected.v1 6 dlt"
    "order.order.submitted.v1 6 dlt"
    "order.cancel.requested.v1 6 dlt"
    "engine.trade.executed.v1 6 dlt"
    "engine.order.cancelled.v1 6 dlt"
    "engine.book.changed.v1 6 dlt"
)

if [[ ${#TOPICS[@]} -eq 0 ]]; then
    echo "정의된 토픽이 없다. 계약(TradingTopics)을 정한 뒤 TOPICS 에 더한다."
    exit 0
fi

expected=()
for spec in "${TOPICS[@]}"; do
    read -r name partitions dlt <<<"$spec"
    expected+=("$name $partitions")
    if [[ "$dlt" == "dlt" ]]; then
        expected+=("$name.DLT $partitions")
    fi
done

for spec in "${expected[@]}"; do
    read -r name partitions <<<"$spec"
    kt --create --if-not-exists \
        --topic "$name" \
        --partitions "$partitions" \
        --replication-factor "$REPLICATION_FACTOR" \
        --config "retention.ms=$RETENTION_MS" >/dev/null
done

echo "토픽 파티션 수 검증"
failed=0
for spec in "${expected[@]}"; do
    read -r name partitions <<<"$spec"
    actual=$(kt --describe --topic "$name" | grep -o 'PartitionCount: *[0-9]*' | grep -o '[0-9]*$' || true)
    if [[ "$actual" == "$partitions" ]]; then
        printf '  ok   %-42s %s\n' "$name" "$actual"
    else
        printf '  FAIL %-42s 기대 %s, 실제 %s\n' "$name" "$partitions" "${actual:-없음}"
        failed=1
    fi
done

if [[ "$failed" -ne 0 ]]; then
    echo "파티션 수가 다른 토픽이 있다. 자동 생성으로 먼저 생긴 토픽이면 지우고 이 스크립트를 다시 실행한다." >&2
    exit 1
fi
