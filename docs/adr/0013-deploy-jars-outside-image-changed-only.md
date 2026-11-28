# ADR-0013. jar 는 Gradle 한 번으로 이미지 밖에서 만들고, 배포는 바뀐 것만 고른다

- 상태: Accepted · 2026-11-28
- 관련: [ADR-0001](0001-inherit-reserve-server-skeleton.md), [ADR-0002](0002-discovery-and-config-server.md), [ADR-0008](0008-console-frontend-kmp-compose-html.md), [deploy/README.md](../../deploy/README.md)

## 맥락
- 백엔드 이미지 9개는 공용 `Dockerfile` 하나로 빌드된다. 이 Dockerfile 은 이미지마다 `COPY . .` 뒤 `./gradlew :<MODULE>:bootJar` 를 돌렸다. 이미지마다 Gradle 배포판 · 의존성 내려받기 · `libs` · `build-logic` 컴파일을 처음부터 반복했다.
- 홈서버 Docker 에는 buildx 가 없어 classic builder 로 빌드된다. BuildKit 의 `RUN --mount=type=cache` 를 못 써서 `~/.gradle` 이 빌드 사이에 남지 않는다.
- 2026-11-28 배포에서 `docker compose build`(전체)가 9개를 동시에 빌드해 N100(4코어, RAM 32GB)의 load 가 ~700 까지 오르고 swap 이 바닥나 SSH 가 끊겼다. 하나씩 빌드하면 서비스당 150~310초, 전체 31분이었다.
- Jenkinsfile 의 `SERVICE` 는 하나 또는 `all` 만 골랐다. 서비스 둘이 바뀌면 둘을 따로 돌리거나 전부 빌드해야 했다.
- Jenkins 는 컨테이너 안에서 호스트 Docker 를 부른다. 작업 공간 경로가 호스트 경로와 달라 소스를 bind mount 하면 엉뚱한 폴더가 붙는다.
- 수동 배포 경로(`~/deploy-src/trading-server`)는 `git archive` 를 풀어 둔 폴더라 `.git` 이 없다.

## 결정
- **jar 는 이미지 밖에서 Gradle 한 번으로 만든다.** `deploy/deploy.sh` 가 `eclipse-temurin:25-jdk` 컨테이너 하나에서 필요한 모듈의 `:bootJar` 를 한 번에 돌린다.
  - Gradle 사용자 홈(`/root/.gradle`)은 named volume `trading-gradle-cache` 에 둔다. 배포판 · 의존성 · 빌드 캐시(`org.gradle.caching=true`)가 배포 사이에 남는다.
  - 소스는 bind mount 하지 않는다. `git archive HEAD` 를 `docker cp -` 로 넣고, 만든 jar 를 `docker cp` 로 `deploy/jars/<APP>.jar` 에 꺼낸다. Jenkins 가 컨테이너 안에 있어도 같은 명령이 돈다.
  - 커밋한 것만 배포된다. 작업 트리의 미커밋 변경은 들어가지 않는다.
  - Gradle 은 `org.gradle.workers.max=2`(env `GRADLE_WORKERS`)와 컨테이너 메모리 6g(env `GRADLE_MEMORY`)로 묶는다. 개발 PC 의 빌드를 느리게 하지 않도록 `gradle.properties` 가 아니라 배포 스크립트에서만 건다.
- **백엔드 Dockerfile 은 런타임 단계만 둔다.** `eclipse-temurin:25-jre` 에 `deploy/jars/${APP}.jar` 를 담고 `USER 65534`, 기존 `ENTRYPOINT` 를 유지한다. 루트 `.dockerignore` 는 `deploy/jars/*.jar` 만 context 로 보낸다. compose 의 build arg 는 `APP` 하나다.
- **이미지는 하나씩 빌드한다.** `docker compose build` 를 대상마다 따로 부른다. 동시 빌드는 쓰지 않는다.
- **콘솔(`client/`)은 자기 Dockerfile 로 따로 빌드하고, `client/` 가 바뀌었을 때만 빌드한다.**
- **배포 대상은 지난 배포 커밋과 HEAD 의 차이로 고른다.** 기준은 checkout 루트의 `DEPLOYED_COMMIT` 파일(미추적)이고, `changed` · `all` 배포가 성공하면 HEAD 로 갱신한다. 쉼표 목록 배포는 갱신하지 않는다 (고르지 않은 바뀐 서비스가 다음 `changed` 에서 빠지지 않게).
  - 경로 → 대상 매핑의 정본은 `deploy/deploy.sh` 의 `classify` 이고, 표는 `deploy/README.md` 에 있다. `config-repo/<svc>.yml` 은 config-server 를 다시 빌드하고 그 서비스만 재기동한다 (서비스는 기동 때 설정을 받는다).
  - 기동은 플랫폼(`config-server` · `discovery-server`)을 `--wait` 로 먼저 올린 뒤 대상만 `up -d --no-build` 한다. `deploy/docker-compose.yml` 이 바뀌면 전체에 `up -d --no-build` 를 걸어 compose 가 정의가 바뀐 서비스만 다시 만들게 한다.
- **배포는 git checkout 에서 한다.** 수동 배포 폴더 `~/deploy-src/trading-server` 를 `git archive` 풀이에서 `git clone` 으로 바꾼다. 변경 목록은 서버가 자기 checkout 에서 계산한다. Jenkins 와 수동 배포는 같은 `deploy/deploy.sh` 를 쓴다.
- **Jenkinsfile `SERVICE` 는 문자열 파라미터다.** 기본 `changed`, 그 밖에 `all` 과 쉼표 목록.

## 대안
- **BuildKit 캐시 마운트(`RUN --mount=type=cache`)**: Dockerfile 만 고치면 된다. 홈서버 Docker 에 buildx 가 없어 쓸 수 없다. buildx 를 깔면 lab-server 등 같은 홈서버의 다른 저장소 빌드에도 영향이 있다.
- **의존성 레이어를 먼저 복사하는 Dockerfile(콘솔의 방식)**: 의존성 내려받기는 레이어 캐시로 줄지만 이미지 9개가 `libs` · `build-logic` 컴파일을 각자 반복하고, `libs` 가 바뀌면 9번 다시 컴파일한다.
- **멀티 스테이지에서 한 이미지가 jar 를 모두 만들고 나머지가 `COPY --from` 으로 가져간다**: classic builder 에서 이미지 사이 의존을 compose 로 표현하기 어렵고, 소스가 바뀔 때마다 그 큰 이미지 하나를 처음부터 다시 빌드한다.
- **호스트에 JDK 를 깔고 Gradle 을 직접 돌린다**: 가장 빠르다. 대신 Jenkins 컨테이너와 호스트에 JDK 25 를 따로 맞춰야 하고, 홈서버의 다른 프로젝트와 JDK 버전이 엮인다.
- **변경 목록을 로컬에서 계산해 서버에 넘긴다**: 서버 폴더를 `git archive` 로 둘 수 있다. 대신 Jenkins 경로와 계산하는 곳이 달라지고, 사람이 넘기는 목록이 틀려도 막을 방법이 없다.
- **지난 성공 빌드 커밋(`GIT_PREVIOUS_SUCCESSFUL_COMMIT`)을 기준으로 한다 (lab-server 방식)**: Jenkins 에서만 쓸 수 있고, 일부만 고른 성공 빌드가 기준을 앞당긴다.

## 결과
- 이미지 빌드는 jar 하나를 복사하는 일이 되어 몇 초로 준다. 시간은 Gradle 한 번에 몰리고, 캐시 볼륨이 남아 있으면 바뀐 모듈만 컴파일한다.
- 이미지 안에 빌드 단계가 없어, `docker compose build` 를 바로 부르면 `deploy/jars/` 에 jar 가 없어 실패한다. 백엔드는 늘 `deploy/deploy.sh` 로 배포한다.
- 캐시 볼륨 `trading-gradle-cache` 가 홈서버 디스크를 쓴다. 지워도 다음 배포가 느려질 뿐 결과는 같다.
- `DEPLOYED_COMMIT` 은 checkout 마다 따로 있다. Jenkins 작업 공간과 `~/deploy-src/trading-server` 는 각자 자기 배포만 기록하므로, 다른 경로로 배포한 뒤에는 이 경로가 더 많이 다시 빌드할 뿐 덜 빌드하지 않는다. 옛 커밋으로 되돌린 뒤에는 `all` 로 배포한다.
- 매핑에 없는 경로가 바뀌면 경고만 하고 배포하지 않는다. 새 최상위 폴더를 만들면 `classify` 와 `deploy/README.md` 의 표를 함께 고친다.

## 되돌리는 조건
- 홈서버 Docker 에 buildx 가 들어와 캐시 마운트를 쓸 수 있을 때 (Dockerfile 안의 빌드로 돌아갈지 다시 본다)
- 이미지를 레지스트리에 올리고 서버는 받기만 하는 배포로 바꿀 때 (변경 선택은 CI 쪽으로 옮긴다)
