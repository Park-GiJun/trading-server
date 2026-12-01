#!/usr/bin/env bash
# trading-server 홈서버 배포. Jenkinsfile 과 수동 배포가 같이 쓴다. 근거는 docs/adr/0013, 쓰는 법은 deploy/README.md.
#
#   bash deploy/deploy.sh [옵션] [대상]
#     대상      changed(기본) | all | 쉼표 목록 (예: user-service,console)
#     --env-file PATH    compose env 파일 (기본: env ENV_FILE)
#     --base COMMIT      changed 의 비교 기준 (기본: DEPLOYED_COMMIT 파일)
#     --files-from PATH  git diff 대신 이 파일의 경로 목록으로 대상을 고른다 (매핑 확인용, --dry-run 과 함께)
#     --dry-run          계획과 실행할 명령만 출력한다
#
# 순서: 토픽 → jar(Gradle 한 번) → 이미지(하나씩) → up(플랫폼 먼저) → 설정만 바뀐 서비스 restart → DEPLOYED_COMMIT 갱신.
# Jenkins 가 컨테이너 안에서 docker 를 부르므로 소스를 bind mount 하지 않는다. git archive 를 docker cp 로 넣고 jar 를 docker cp 로 꺼낸다.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
COMPOSE_FILE="$ROOT/deploy/docker-compose.yml"
JAR_DIR="$ROOT/deploy/jars"
STATE_FILE="${DEPLOYED_COMMIT_FILE:-$ROOT/DEPLOYED_COMMIT}"
GRADLE_IMAGE="${GRADLE_IMAGE:-eclipse-temurin:25-jdk}"
GRADLE_CACHE_VOLUME="${GRADLE_CACHE_VOLUME:-trading-gradle-cache}"
GRADLE_WORKERS="${GRADLE_WORKERS:-2}"
GRADLE_MEMORY="${GRADLE_MEMORY:-6g}"
CONFIG_REPO="platform/config-server/src/main/resources/config-repo/"

BACKEND=(config-server discovery-server api-gateway user-service account-service order-service engine-service stock-service bot-service)
PLATFORM=(config-server discovery-server)
CONFIG_CLIENTS=(api-gateway user-service account-service order-service engine-service stock-service bot-service)

die() { echo "deploy: $*" >&2; exit 1; }

usage() { sed -n '4,9p' "${BASH_SOURCE[0]}" | sed 's/^# \{0,1\}//'; }

ENV_FILE="${ENV_FILE:-}"
BASE=""
FILES_FROM=""
DRY_RUN=0
TARGET_SPEC="changed"

while [[ $# -gt 0 ]]; do
    case "$1" in
        --env-file) ENV_FILE="${2:?--env-file 값이 없다}"; shift 2 ;;
        --base) BASE="${2:?--base 값이 없다}"; shift 2 ;;
        --files-from) FILES_FROM="${2:?--files-from 값이 없다}"; shift 2 ;;
        --dry-run) DRY_RUN=1; shift ;;
        -h|--help) usage; exit 0 ;;
        -*) die "모르는 옵션: $1" ;;
        *) TARGET_SPEC="$1"; shift ;;
    esac
done
TARGET_SPEC="${TARGET_SPEC// /}"
[[ -n "$TARGET_SPEC" ]] || TARGET_SPEC="changed"

declare -A BUILD=()
declare -A RESTART=()
CONSOLE=0
TOPICS=0
COMPOSE_CHANGED=0
UP_ALL=0
UNMAPPED=()
NOTICES=()

is_backend() {
    local s
    for s in "${BACKEND[@]}"; do if [[ "$s" == "$1" ]]; then return 0; fi; done
    return 1
}

build_all_backend() {
    local s
    for s in "${BACKEND[@]}"; do BUILD[$s]=1; done
}

classify() {
    local f="$1" name
    case "$f" in
        docs/*|*.md) ;;
        "$CONFIG_REPO"*.yml)
            BUILD[config-server]=1
            name="${f#"$CONFIG_REPO"}"
            name="${name%.yml}"
            if [[ "$name" == "application" ]]; then
                for name in "${CONFIG_CLIENTS[@]}"; do RESTART[$name]=1; done
            elif is_backend "$name"; then
                RESTART[$name]=1
            else
                UNMAPPED+=("$f")
            fi
            ;;
        services/*/*|platform/*/*)
            name="${f#*/}"
            name="${name%%/*}"
            if is_backend "$name"; then BUILD[$name]=1; else UNMAPPED+=("$f"); fi
            ;;
        client/*) CONSOLE=1 ;;
        libs/*|build-logic/*|gradle/*|gradle.properties|gradlew|gradlew.bat|Dockerfile|.dockerignore) build_all_backend ;;
        *.gradle.kts)
            if [[ "$f" != */* ]]; then build_all_backend; else UNMAPPED+=("$f"); fi
            ;;
        infra/kafka/*) TOPICS=1 ;;
        infra/db/*) NOTICES+=("마이그레이션이 바뀌었다 ($f). 배포는 적용하지 않는다: bash infra/db/migrate.sh --env-file <env 파일> --network infra-net migrate (infra/db/README.md).") ;;
        deploy/docker-compose.yml) COMPOSE_CHANGED=1 ;;
        deploy/*|dev|.env.dev.example|infra/dev/*|Jenkinsfile|.gitignore|.gitattributes|.editorconfig|.claude/*|.github/*) ;;
        *) UNMAPPED+=("$f") ;;
    esac
}

select_all() {
    build_all_backend
    CONSOLE=1
    TOPICS=1
    UP_ALL=1
}

HAS_GIT=0
if git -C "$ROOT" rev-parse --is-inside-work-tree >/dev/null 2>&1; then HAS_GIT=1; fi
HEAD_SHA=""
if [[ "$HAS_GIT" -eq 1 ]]; then HEAD_SHA="$(git -C "$ROOT" rev-parse HEAD)"; fi

RECORD_STATE=0
case "$TARGET_SPEC" in
    changed)
        RECORD_STATE=1
        if [[ -n "$FILES_FROM" ]]; then
            [[ -r "$FILES_FROM" ]] || die "읽을 수 없다: $FILES_FROM"
            RECORD_STATE=0
            CHANGED_FILES="$(tr -d '\r' <"$FILES_FROM")"
        else
            [[ "$HAS_GIT" -eq 1 ]] || die "changed 는 git checkout 에서만 쓸 수 있다. 대상을 직접 고르거나 git clone 으로 받는다 (deploy/README.md)."
            if [[ -z "$BASE" && -s "$STATE_FILE" ]]; then BASE="$(tr -d '[:space:]' <"$STATE_FILE")"; fi
            if [[ -z "$BASE" ]]; then
                echo "기준 커밋이 없다 ($STATE_FILE). 전부 배포한다."
                CHANGED_FILES=""
                select_all
            elif ! git -C "$ROOT" cat-file -e "$BASE^{commit}" 2>/dev/null; then
                die "기준 커밋 $BASE 를 이 checkout 에서 찾지 못했다. git fetch 하거나 all 로 배포한다."
            else
                CHANGED_FILES="$(git -C "$ROOT" diff --name-only "$BASE" HEAD)"
                echo "바뀐 파일 ($BASE..${HEAD_SHA:0:7}):"
                if [[ -n "$CHANGED_FILES" ]]; then printf '  %s\n' $CHANGED_FILES; else echo "  (없음)"; fi
            fi
        fi
        while IFS= read -r f; do
            if [[ -n "$f" ]]; then classify "$f"; fi
        done <<<"$CHANGED_FILES"
        ;;
    all)
        RECORD_STATE=1
        select_all
        ;;
    *)
        IFS=',' read -r -a picked <<<"$TARGET_SPEC"
        for s in "${picked[@]}"; do
            if is_backend "$s"; then
                BUILD[$s]=1
            elif [[ "$s" == "console" ]]; then
                CONSOLE=1
            elif [[ "$s" == "topics" ]]; then
                TOPICS=1
            else
                die "모르는 대상: $s (changed · all · ${BACKEND[*]} · console · topics)"
            fi
        done
        ;;
esac

BUILD_LIST=()
RESTART_LIST=()
for s in "${BACKEND[@]}"; do
    if [[ -n "${BUILD[$s]:-}" ]]; then BUILD_LIST+=("$s"); fi
    if [[ -n "${RESTART[$s]:-}" && -z "${BUILD[$s]:-}" ]]; then RESTART_LIST+=("$s"); fi
done

yn() { if [[ "$1" -eq 1 ]]; then echo yes; else echo no; fi; }
echo "plan.build=${BUILD_LIST[*]}"
echo "plan.console=$(yn "$CONSOLE")"
echo "plan.restart=${RESTART_LIST[*]}"
echo "plan.topics=$(yn "$TOPICS")"
echo "plan.compose=$(yn "$COMPOSE_CHANGED")"
for f in "${UNMAPPED[@]}"; do echo "경고: 배포 대상을 정하지 못한 파일이다. 필요하면 대상을 직접 골라 다시 배포한다: $f" >&2; done
for n in "${NOTICES[@]}"; do echo "알림: $n"; done

run() {
    if [[ "$DRY_RUN" -eq 1 ]]; then echo "+ $*"; else "$@"; fi
}

compose() { run docker compose -f "$COMPOSE_FILE" --env-file "$ENV_FILE" "$@"; }

NOTHING=1
if [[ ${#BUILD_LIST[@]} -gt 0 || ${#RESTART_LIST[@]} -gt 0 || "$CONSOLE" -eq 1 || "$TOPICS" -eq 1 || "$COMPOSE_CHANGED" -eq 1 ]]; then NOTHING=0; fi

if [[ "$NOTHING" -eq 0 ]]; then
    [[ "$HAS_GIT" -eq 1 ]] || die "git checkout 이 아니다. 배포는 git archive 로 HEAD 를 빌드한다 (deploy/README.md)."
    if [[ "$DRY_RUN" -eq 0 ]]; then
        [[ -n "$ENV_FILE" && -r "$ENV_FILE" ]] || die "--env-file 이 없거나 읽을 수 없다."
    else
        ENV_FILE="${ENV_FILE:-<env-file>}"
    fi
    if [[ -n "$(git -C "$ROOT" status --porcelain --untracked-files=no)" ]]; then
        echo "경고: 커밋하지 않은 변경은 배포에 들어가지 않는다. HEAD ${HEAD_SHA:0:7} 를 빌드한다." >&2
    fi
fi

module_dir() {
    case "$1" in
        config-server|discovery-server|api-gateway) echo "platform/$1" ;;
        *) echo "services/$1" ;;
    esac
}

build_jars() {
    local tasks=() s cid
    for s in "${BUILD_LIST[@]}"; do tasks+=(":$(module_dir "$s" | tr '/' ':'):bootJar"); done
    echo "== jar 빌드 (Gradle 한 번): ${BUILD_LIST[*]}"
    local cmd=(docker create --memory "$GRADLE_MEMORY" -w /src -v "$GRADLE_CACHE_VOLUME:/root/.gradle" "$GRADLE_IMAGE"
        sh gradlew --no-daemon --console=plain "-Dorg.gradle.workers.max=$GRADLE_WORKERS" "${tasks[@]}")
    if [[ "$DRY_RUN" -eq 1 ]]; then
        echo "+ docker volume create $GRADLE_CACHE_VOLUME"
        echo "+ ${cmd[*]}"
        echo "+ git archive --prefix=src/ HEAD | docker cp - <container>:/"
        echo "+ docker start -a <container>"
        for s in "${BUILD_LIST[@]}"; do echo "+ docker cp <container>:/src/$(module_dir "$s")/build/libs/$s.jar deploy/jars/$s.jar"; done
        echo "+ docker rm <container>"
        return
    fi
    docker volume create "$GRADLE_CACHE_VOLUME" >/dev/null
    cid="$("${cmd[@]}")"
    trap "docker rm -f $cid >/dev/null 2>&1 || true" EXIT
    git -C "$ROOT" archive --prefix=src/ HEAD | docker cp - "$cid:/"
    docker start -a "$cid"
    mkdir -p "$JAR_DIR"
    rm -f "$JAR_DIR"/*.jar
    for s in "${BUILD_LIST[@]}"; do
        docker cp "$cid:/src/$(module_dir "$s")/build/libs/$s.jar" "$JAR_DIR/$s.jar"
    done
    docker rm "$cid" >/dev/null
    trap - EXIT
}

in_build() { [[ -n "${BUILD[$1]:-}" ]]; }

if [[ "$NOTHING" -eq 1 ]]; then
    echo "배포할 것이 없다."
else
    if [[ "$TOPICS" -eq 1 ]]; then
        echo "== Kafka 토픽"
        run bash "$ROOT/infra/kafka/create-topics.sh"
    fi

    if [[ ${#BUILD_LIST[@]} -gt 0 ]]; then
        build_jars
        echo "== 이미지 빌드 (하나씩)"
        for s in "${BUILD_LIST[@]}"; do compose build "$s"; done
    fi

    if [[ "$CONSOLE" -eq 1 ]]; then
        echo "== 콘솔 이미지 빌드"
        compose build --build-arg "APP_VERSION=${HEAD_SHA:0:7}" console
    fi

    echo "== 기동"
    platform_up=()
    for s in "${PLATFORM[@]}"; do
        if in_build "$s" || [[ "$UP_ALL" -eq 1 || "$COMPOSE_CHANGED" -eq 1 || ${#RESTART_LIST[@]} -gt 0 ]]; then platform_up+=("$s"); fi
    done
    if [[ ${#platform_up[@]} -gt 0 ]]; then compose up -d --no-build --wait "${platform_up[@]}"; fi

    if [[ "$UP_ALL" -eq 1 || "$COMPOSE_CHANGED" -eq 1 ]]; then
        compose up -d --no-build
    else
        rest=()
        for s in "${BUILD_LIST[@]}"; do
            if [[ " ${PLATFORM[*]} " != *" $s "* ]]; then rest+=("$s"); fi
        done
        if [[ "$CONSOLE" -eq 1 ]]; then rest+=(console); fi
        if [[ ${#rest[@]} -gt 0 ]]; then compose up -d --no-build "${rest[@]}"; fi
    fi

    if [[ ${#RESTART_LIST[@]} -gt 0 ]]; then
        echo "== 설정만 바뀐 서비스 재기동"
        compose restart "${RESTART_LIST[@]}"
    fi
fi

if [[ "$RECORD_STATE" -eq 1 && -n "$HEAD_SHA" ]]; then
    if [[ "$DRY_RUN" -eq 1 ]]; then
        echo "+ echo $HEAD_SHA > $STATE_FILE"
    else
        echo "$HEAD_SHA" >"$STATE_FILE"
        echo "DEPLOYED_COMMIT = $HEAD_SHA"
    fi
fi
