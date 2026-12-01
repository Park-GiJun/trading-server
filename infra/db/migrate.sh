#!/usr/bin/env bash
# infra/db/<svc>/V*.sql 을 database 마다 Flyway 컨테이너로 적용한다 (ADR-0015). 서비스는 스키마를 올리지 않는다.
#
# 앱 롤(DB_USERNAME, trading_app)로 적용한다. admin 으로 적용하면 표 소유자가 admin 이 되어 앱이 permission denied 로 실패한다.
# 주소는 앱과 같은 env(USER_DB · ACCOUNT_DB · ORDER_DB · ENGINE_DB · STOCK_DB, host:port/database)에서 읽는다.
# Flyway 컨테이너가 DB 에 닿도록 --network 로 DB 가 있는 docker 망을 준다.
#
# 사용:
#   bash infra/db/migrate.sh [--env-file F] [--network N] [--host H:P] <명령> [인자]
#     migrate [svc…]          아직 적용하지 않은 V*.sql 을 번호 순으로 적용한다 (svc 를 빼면 다섯 database 모두)
#     info [svc…]             적용 이력과 대기 중인 마이그레이션
#     validate [svc…]         적용한 파일이 바뀌지 않았는지 확인한다
#     baseline <svc> <버전>   손으로 이미 적용한 database 에 한 번만. <버전>까지 적용된 것으로 기록한다 (infra/db/README.md)
#   --host H:P   *_DB 의 host:port 를 이 값으로 바꾼다 (database 이름은 그대로). 로컬 dev compose 가 쓴다.
#
#   홈서버:  bash infra/db/migrate.sh --env-file deploy/.env --network infra-net migrate
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
FLYWAY_IMAGE="${FLYWAY_IMAGE:-flyway/flyway:11.20.3-alpine}"
SERVICES=(user account order engine stock)

die() { echo "migrate: $*" >&2; exit 1; }

ENV_FILE=""
NETWORK=""
HOST_OVERRIDE=""
while [[ $# -gt 0 ]]; do
    case "$1" in
        --env-file) ENV_FILE="${2:?--env-file 에 파일이 필요하다}"; shift 2 ;;
        --network) NETWORK="${2:?--network 에 망 이름이 필요하다}"; shift 2 ;;
        --host) HOST_OVERRIDE="${2:?--host 에 host:port 가 필요하다}"; shift 2 ;;
        -h|--help) sed -n '2,17p' "${BASH_SOURCE[0]}"; exit 0 ;;
        *) break ;;
    esac
done
COMMAND="${1:-}"
[[ -n "$COMMAND" ]] || die "명령이 필요하다 (migrate · info · validate · baseline). --help 참고"
shift

if [[ -n "$ENV_FILE" ]]; then
    [[ -r "$ENV_FILE" ]] || die "읽을 수 없다: $ENV_FILE"
    set -a
    # shellcheck disable=SC1090
    . "$ENV_FILE"
    set +a
fi
: "${DB_USERNAME:?DB_USERNAME 이 필요하다 (앱 롤 trading_app)}"
: "${DB_PASSWORD:?DB_PASSWORD 가 필요하다}"

is_service() { local s; for s in "${SERVICES[@]}"; do [[ "$s" == "$1" ]] && return 0; done; return 1; }

address_of() {
    local svc="$1" var value
    var="$(tr '[:lower:]' '[:upper:]' <<<"$svc")_DB"
    value="${!var:-}"
    [[ -n "$value" ]] || die "$var 가 필요하다 (host:port/database)"
    if [[ -n "$HOST_OVERRIDE" ]]; then value="$HOST_OVERRIDE/${value#*/}"; fi
    echo "$value"
}

host_path() { if command -v cygpath >/dev/null 2>&1; then cygpath -m "$1"; else echo "$1"; fi; }

flyway() {
    local svc="$1"
    shift
    local dir="$ROOT/infra/db/$svc"
    [[ -d "$dir" ]] || die "$dir 가 없다"
    local args=(docker run --rm -e FLYWAY_PASSWORD -v "$(host_path "$dir"):/flyway/sql:ro")
    if [[ -n "$NETWORK" ]]; then args+=(--network "$NETWORK"); fi
    args+=("$FLYWAY_IMAGE"
        "-url=jdbc:postgresql://$(address_of "$svc")"
        "-user=$DB_USERNAME"
        "-locations=filesystem:/flyway/sql"
        "-connectRetries=10"
        "-validateMigrationNaming=true"
        "-outOfOrder=false"
        "$@")
    FLYWAY_PASSWORD="$DB_PASSWORD" MSYS_NO_PATHCONV=1 "${args[@]}"
}

targets() {
    if [[ $# -eq 0 ]]; then printf '%s\n' "${SERVICES[@]}"; return; fi
    local s
    for s in "$@"; do is_service "$s" || die "모르는 서비스: $s (${SERVICES[*]})"; echo "$s"; done
}

case "$COMMAND" in
    migrate|info|validate)
        for svc in $(targets "$@"); do
            echo "== trading_$svc ($COMMAND)"
            flyway "$svc" "$COMMAND"
        done
        ;;
    baseline)
        [[ $# -eq 2 ]] || die "baseline <svc> <버전>"
        is_service "$1" || die "모르는 서비스: $1"
        [[ "$2" =~ ^[0-9]+$ ]] || die "버전은 숫자다: $2"
        echo "== trading_$1 (baseline V$2)"
        flyway "$1" baseline "-baselineVersion=$2" "-baselineDescription=applied by hand before Flyway"
        ;;
    *) die "모르는 명령: $COMMAND" ;;
esac
