# 배포

홈서버에 compose 프로젝트 `trading` 으로 올린다. Jenkins 잡 `trading-server` 와 수동 배포가 모두 `deploy/deploy.sh` 를 쓴다. 왜 이렇게 하는지는 [ADR-0013](../docs/adr/0013-deploy-jars-outside-image-changed-only.md).

## 쓰는 법

```
bash deploy/deploy.sh --env-file <env 파일> [대상]
```

| 대상 | 뜻 |
|---|---|
| `changed` (기본) | `DEPLOYED_COMMIT` 부터 HEAD 까지 바뀐 파일로 고른다. 성공하면 `DEPLOYED_COMMIT` 을 HEAD 로 바꾼다. 기준이 없으면 전부 배포한다 |
| `all` | 백엔드 9개 · 콘솔 · 토픽 전부. 성공하면 `DEPLOYED_COMMIT` 을 HEAD 로 바꾼다 |
| 쉼표 목록 | 예: `user-service,console`. 이름은 compose 서비스 이름과 `topics`. `DEPLOYED_COMMIT` 은 그대로 둔다 |

| 옵션 | 뜻 |
|---|---|
| `--env-file PATH` | compose env 파일. 없으면 env `ENV_FILE` |
| `--base COMMIT` | `changed` 의 기준을 이 커밋으로 바꾼다 |
| `--dry-run` | 고른 대상과 실행할 명령만 출력한다 |
| `--files-from PATH` | git diff 대신 이 파일의 경로 목록으로 고른다 (`--dry-run` 과 함께, 매핑 확인용) |

| env | 기본값 | 뜻 |
|---|---|---|
| `DEPLOYED_COMMIT_FILE` | checkout 루트의 `DEPLOYED_COMMIT` | 지난 배포 커밋을 적는 파일 (미추적) |
| `GRADLE_CACHE_VOLUME` | `trading-gradle-cache` | Gradle 사용자 홈을 담는 named volume |
| `GRADLE_WORKERS` | `2` | `org.gradle.workers.max` |
| `GRADLE_MEMORY` | `6g` | Gradle 컨테이너 메모리 상한 |
| `GRADLE_IMAGE` | `eclipse-temurin:25-jdk` | jar 를 빌드하는 이미지 |

## 하는 일 (순서)

1. **토픽**: 대상에 토픽이 있으면 `infra/kafka/create-topics.sh`.
2. **jar**: 백엔드 대상의 `:bootJar` 를 Gradle 한 번으로 빌드한다. `eclipse-temurin:25-jdk` 컨테이너에 `git archive HEAD` 를 `docker cp` 로 넣고, `/root/.gradle` 은 `trading-gradle-cache` 볼륨이다. jar 는 `deploy/jars/<서비스>.jar` 로 꺼낸다. 커밋하지 않은 변경은 들어가지 않는다.
3. **이미지**: 대상마다 `docker compose build <서비스>` 를 하나씩. 백엔드 이미지는 jar 만 담는다 (루트 `Dockerfile`). 콘솔은 `client/Dockerfile` 로 빌드하고 `APP_VERSION` 은 HEAD 의 짧은 해시다.
4. **기동**: `config-server` · `discovery-server` 가 대상이거나 설정 재기동이 있으면 먼저 `up -d --no-build --wait`. 그다음 나머지 대상만 `up -d --no-build`. `deploy/docker-compose.yml` 이 바뀌었거나 `all` 이면 전체에 `up -d --no-build` 를 걸고 compose 가 바뀐 것만 다시 만든다.
5. **재기동**: 설정(`config-repo/<svc>.yml`)만 바뀐 서비스는 `restart` 한다.
6. **기록**: `changed` · `all` 이 성공하면 `DEPLOYED_COMMIT` 에 HEAD 를 적는다.

## 바뀐 파일 → 대상

정본은 `deploy/deploy.sh` 의 `classify` 다. 매핑은 `bash deploy/deploy-test.sh` 로 확인한다.

| 바뀐 경로 | 대상 |
|---|---|
| `docs/**`, `*.md` | 없음 |
| `services/<svc>/**`, `platform/<x>/**` | 그 모듈 |
| `platform/config-server/src/main/resources/config-repo/<svc>.yml` | `config-server` 빌드 + `<svc>` 재기동 |
| `.../config-repo/application.yml` | `config-server` 빌드 + gateway · 서비스 7개 재기동 |
| `libs/**`, `build-logic/**`, `gradle/**`, 루트 `*.gradle.kts`, `gradle.properties`, `gradlew`, `Dockerfile`, `.dockerignore` | 백엔드 9개 전부 |
| `client/**` | `console` |
| `infra/kafka/**` | 토픽 스크립트 |
| `infra/db/**` | 없음. 마이그레이션은 `infra/db/migrate.sh` 로 따로 적용하라고 알린다 ([infra/db/README.md](../infra/db/README.md)) |
| `dev`, `.env.dev.example`, `infra/dev/**` | 없음 (로컬 개발 환경) |
| `deploy/docker-compose.yml` | 정의가 바뀐 서비스 (compose 가 판단) |
| `deploy/**` 나머지, `Jenkinsfile`, `.gitignore` 등 | 없음 |
| 그 밖 | 없음. 경고를 남긴다. 필요하면 대상을 직접 골라 다시 배포한다 |

빌드하는 서비스는 다시 만들어지며 설정을 새로 받으므로 재기동 목록에서 빠진다.

## Jenkins

파라미터 `SERVICE` (기본 `changed`) 를 그대로 `deploy.sh` 에 넘긴다. env 파일은 Secret file `trading-server-env`.
`DEPLOYED_COMMIT` 은 잡 작업 공간에 남는다. 작업 공간을 지우면 다음 `changed` 는 전부 배포한다.

## 수동 배포 (홈서버)

수동 배포 폴더는 git clone 이다. 변경 목록을 서버가 자기 checkout 에서 계산한다.

```
cd ~/deploy-src/trading-server
git fetch origin && git checkout --detach origin/master
bash deploy/deploy.sh --env-file ~/deploy-src/trading.env --dry-run   # 대상 확인
bash deploy/deploy.sh --env-file ~/deploy-src/trading.env
```

`git archive` 를 풀어 둔 예전 폴더에서 옮길 때는 한 번만 다음을 한다.

```
cd ~/deploy-src
mv trading-server trading-server.prev-<날짜>
git clone <저장소 주소> trading-server
cp trading-server.prev-<날짜>/DEPLOYED_COMMIT trading-server/DEPLOYED_COMMIT
```

## 주의

- 동시 빌드는 홈서버를 멈춘다 (2026-11-28, load ~700 · swap 소진 · SSH 불통). `docker compose build` 를 대상 없이 부르지 않는다.
- 루트 `Dockerfile` 은 `deploy/jars/` 의 jar 만 담는다. jar 없이 `docker compose build <백엔드>` 를 부르면 실패한다.
- `DEPLOYED_COMMIT` 은 checkout 마다 따로 있다. 다른 경로로 배포한 뒤에는 더 많이 다시 빌드할 뿐 덜 빌드하지 않는다. 옛 커밋으로 되돌렸다면 다음 배포는 `all` 로 한다.
- 캐시 볼륨을 비우려면 `docker volume rm trading-gradle-cache`. 다음 배포가 의존성부터 다시 받는다.
