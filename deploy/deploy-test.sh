#!/usr/bin/env bash
# deploy/deploy.sh 의 변경 → 대상 매핑을 --dry-run --files-from 으로 확인한다. docker · 서버가 없어도 돈다.
#   bash deploy/deploy-test.sh
set -uo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
DEPLOY="$ROOT/deploy/deploy.sh"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

ALL_BACKEND="config-server discovery-server api-gateway user-service account-service order-service engine-service stock-service bot-service"
CLIENTS="api-gateway user-service account-service order-service engine-service stock-service bot-service"
CONFIG_REPO="platform/config-server/src/main/resources/config-repo"

pass=0

has() { grep -q -- "$1" <<<"$out"; }
fail=0

plan() {
    printf '%s\n' "$@" >"$TMP/files"
    bash "$DEPLOY" --dry-run --files-from "$TMP/files" changed 2>"$TMP/err"
}

expect() {
    local name="$1" out="$2" key="$3" want="$4" got
    got="$(printf '%s\n' "$out" | sed -n "s/^plan\.$key=//p")"
    if [[ "$got" == "$want" ]]; then
        pass=$((pass + 1))
    else
        fail=$((fail + 1))
        echo "FAIL [$name] $key: 기대 '$want', 실제 '$got'"
    fi
}

check() {
    local name="$1" build="$2" console="$3" restart="$4" topics="$5" compose="$6"
    shift 6
    local out
    out="$(plan "$@")"
    expect "$name" "$out" build "$build"
    expect "$name" "$out" console "$console"
    expect "$name" "$out" restart "$restart"
    expect "$name" "$out" topics "$topics"
    expect "$name" "$out" compose "$compose"
}

check "문서만" "" no "" no no docs/design/F001-core-trading-loop.md README.md client/README.md
check "서비스 하나" "user-service" no "" no no services/user-service/src/main/kotlin/A.kt
check "서비스 둘 · 순서는 고정" "account-service order-service" no "" no no services/order-service/build.gradle.kts services/account-service/src/A.kt
check "플랫폼" "api-gateway" no "" no no platform/api-gateway/src/main/kotlin/A.kt
check "libs" "$ALL_BACKEND" no "" no no libs/shared/src/main/kotlin/A.kt
check "build-logic" "$ALL_BACKEND" no "" no no build-logic/src/main/kotlin/trading.kotlin.gradle.kts
check "버전 카탈로그" "$ALL_BACKEND" no "" no no gradle/libs.versions.toml
check "루트 gradle" "$ALL_BACKEND" no "" no no settings.gradle.kts
check "gradle.properties" "$ALL_BACKEND" no "" no no gradle.properties
check "Dockerfile" "$ALL_BACKEND" no "" no no Dockerfile
check "서비스 설정" "config-server" no "order-service" no no "$CONFIG_REPO/order-service.yml"
check "공통 설정" "config-server" no "$CLIENTS" no no "$CONFIG_REPO/application.yml"
check "공통 설정 + 서비스 코드" "config-server user-service" no "api-gateway account-service order-service engine-service stock-service bot-service" no no "$CONFIG_REPO/application.yml" services/user-service/src/A.kt
check "콘솔" "" yes "" no no client/web/src/jsMain/kotlin/A.kt
check "콘솔 gradle" "" yes "" no no client/build.gradle.kts
check "토픽" "" no "" yes no infra/kafka/create-topics.sh
check "마이그레이션" "" no "" no no infra/db/account/V9__x.sql
check "compose" "" no "" no yes deploy/docker-compose.yml
check "배포 스크립트 · Jenkinsfile" "" no "" no no deploy/deploy.sh Jenkinsfile deploy/nginx/sub.gijun.net.conf
check "개발 환경" "" no "" no no dev .env.dev.example infra/dev/compose.yml infra/dev/postgres-init.sh
check "모르는 파일" "" no "" no no some/odd/file.txt

out="$(plan some/odd/file.txt)"
if grep -q "some/odd/file.txt" "$TMP/err"; then pass=$((pass + 1)); else fail=$((fail + 1)); echo "FAIL [모르는 파일] 경고가 없다"; fi
out="$(plan infra/db/account/V9__x.sql)"
if has "마이그레이션"; then pass=$((pass + 1)); else fail=$((fail + 1)); echo "FAIL [마이그레이션] 알림이 없다"; fi

out="$(bash "$DEPLOY" --dry-run "user-service,console" 2>/dev/null)"
expect "쉼표 목록" "$out" build "user-service"
expect "쉼표 목록" "$out" console "yes"
if has "DEPLOYED_COMMIT"; then fail=$((fail + 1)); echo "FAIL [쉼표 목록] DEPLOYED_COMMIT 을 갱신하면 안 된다"; else pass=$((pass + 1)); fi

out="$(bash "$DEPLOY" --dry-run all 2>/dev/null)"
expect "all" "$out" build "$ALL_BACKEND"
expect "all" "$out" console "yes"
expect "all" "$out" topics "yes"
if has "DEPLOYED_COMMIT"; then pass=$((pass + 1)); else fail=$((fail + 1)); echo "FAIL [all] DEPLOYED_COMMIT 갱신이 없다"; fi

if bash "$DEPLOY" --dry-run "nope-service" >/dev/null 2>&1; then fail=$((fail + 1)); echo "FAIL [모르는 대상] 실패해야 한다"; else pass=$((pass + 1)); fi

out="$(plan services/user-service/src/A.kt)"
if has "bootJar" && ! has "up -d --no-build --wait"; then
    pass=$((pass + 1))
else
    fail=$((fail + 1)); echo "FAIL [서비스 하나] jar 빌드가 없거나 플랫폼을 불필요하게 올린다"
fi
out="$(plan "$CONFIG_REPO/order-service.yml")"
if has "up -d --no-build --wait config-server discovery-server" && has "restart order-service"; then
    pass=$((pass + 1))
else
    fail=$((fail + 1)); echo "FAIL [서비스 설정] config-server 를 먼저 올리고 order-service 를 재기동해야 한다"
fi

echo "통과 $pass · 실패 $fail"
[[ "$fail" -eq 0 ]]
