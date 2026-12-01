#!/usr/bin/env bash
# trading Kafka 토픽을 명시적으로 만든다. **어떤 앱보다 먼저 실행한다.**
#
# 브로커가 토픽 자동 생성(기본 파티션 1)을 켜 두었기 때문에, 앱이 먼저 토픽을 건드리면 파티션 1개짜리가 생긴다.
# 파티션 수는 나중에 늘리지 않는다. 늘리면 hash(key) % N 이 바뀌어 키 단위 순서가 깨진다.
# 바꿔야 하면 v{N+1} 토픽으로 옮긴다.
#
# 토픽 목록의 정본은 libs/contracts 의 TradingTopics(PARTITIONS)다. 이 스크립트는 거기서 만든 topics.txt 를 읽는다.
# 토픽을 더하려면 TradingTopics 를 고치고 `./gradlew :libs:contracts:generateTopics` 로 topics.txt 를 다시 만든다.
# 둘이 어긋나면 libs/contracts 의 TopicsFileTest 가 빌드를 실패시킨다. DLT 도 topics.txt 에 원본과 같은 파티션 수로 들어 있다.
#
# 여러 번 실행해도 안전하다. 이미 있는 토픽은 건너뛰고, 마지막에 모든 토픽의 파티션 수를 검증한다.
#
# 사용:
#   홈서버에서 실행 (infra-kafka 컨테이너 안의 CLI 사용, 기본값)
#     ./infra/kafka/create-topics.sh
#   다른 컨테이너 / 원격 브로커
#     KAFKA_CONTAINER=trading-dev-kafka BOOTSTRAP=localhost:19092 ./infra/kafka/create-topics.sh
#     KAFKA_TOPICS_CMD="/opt/kafka/bin/kafka-topics.sh" BOOTSTRAP=kafka:9092 ./infra/kafka/create-topics.sh
set -euo pipefail

BOOTSTRAP="${BOOTSTRAP:-localhost:9092}"
TOPICS_FILE="${TOPICS_FILE:-$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/topics.txt}"
RETENTION_MS=604800000 # 7일
REPLICATION_FACTOR=1   # 브로커 1대

if [[ -n "${KAFKA_TOPICS_CMD:-}" ]]; then
    read -r -a KT <<<"$KAFKA_TOPICS_CMD"
else
    KT=(docker exec "${KAFKA_CONTAINER:-infra-kafka}" /opt/kafka/bin/kafka-topics.sh)
fi

kt() { MSYS_NO_PATHCONV=1 "${KT[@]}" --bootstrap-server "$BOOTSTRAP" "$@"; }

[[ -r "$TOPICS_FILE" ]] || { echo "토픽 목록이 없다: $TOPICS_FILE (./gradlew :libs:contracts:generateTopics)" >&2; exit 1; }

expected=()
while read -r name partitions _; do
    [[ -z "$name" || "$name" == \#* ]] && continue
    [[ "$partitions" =~ ^[0-9]+$ ]] || { echo "형식이 틀렸다: '$name $partitions' ($TOPICS_FILE)" >&2; exit 1; }
    expected+=("$name $partitions")
done < <(tr -d '\r' <"$TOPICS_FILE")

if [[ ${#expected[@]} -eq 0 ]]; then
    echo "정의된 토픽이 없다. 계약(TradingTopics)을 정한 뒤 topics.txt 를 다시 만든다."
    exit 0
fi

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
