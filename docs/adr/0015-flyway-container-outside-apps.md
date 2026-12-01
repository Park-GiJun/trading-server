# ADR-0015. 마이그레이션은 앱 바깥의 Flyway 컨테이너가 앱 롤로 적용한다

- 상태: Accepted · 2026-12-01
- 관련: [ADR-0001](0001-inherit-reserve-server-skeleton.md), [ADR-0013](0013-deploy-jars-outside-image-changed-only.md), `infra/db/README.md`, `CLAUDE.md` "리액티브 스택에서 지키는 것"

## 맥락
- 스키마는 `infra/db/<svc>/V{N}__*.sql`이고, 사람이 database 다섯 개에 `psql`로 하나씩 적용했다. 무엇이 어디까지 적용됐는지는 기록이 없어 계획 파일의 메모로만 알았다.
- 서비스는 스키마를 올리지 않고 JDBC 드라이버도 넣지 않는다 (`r2dbc-postgresql`만). Flyway · Liquibase를 앱에 넣으면 이 두 규칙이 함께 깨진다.
- 표 소유자가 앱 롤(`trading_app`)이어야 한다. admin으로 적용하면 앱이 `permission denied`로 실패한다.

## 결정
- **Flyway를 앱 밖의 일회성 컨테이너(`flyway/flyway`, 버전 고정)로 돌린다.** 진입점은 `infra/db/migrate.sh` 하나이고, database마다 `infra/db/<svc>`를 마운트해 `migrate` · `info` · `validate` · `baseline`을 한다. 앱 이미지 · 의존성은 바뀌지 않는다.
- **앱 롤로, 앱과 같은 env로 적용한다.** `DB_USERNAME` · `DB_PASSWORD` · `<SVC>_DB`(`host:port/database`)를 그대로 읽는다. 주소를 따로 적지 않는다.
- **적용 이력은 database마다 `flyway_schema_history`에 남는다.** 적용된 파일을 고치면 checksum 불일치로 멈춘다. 번호를 건너뛴 늦은 파일은 받지 않는다(`outOfOrder=false`). `clean`은 막아 둔다.
- **`baselineOnMigrate`는 쓰지 않는다.** 손으로 적용한 홈서버 database는 실제 적용 버전을 확인해 한 번만 `baseline <svc> <버전>`으로 적는다. 이력 없는 비어 있지 않은 database에 `migrate`가 오면 Flyway가 멈추는 것이 안전장치다.
- **배포(`deploy.sh`)는 마이그레이션을 돌리지 않는다.** `infra/db/**`가 바뀌면 알리기만 하고, 사람이 `migrate.sh`를 실행한다. 로컬은 `./dev up`이 매번 돌린다.
- 테스트(`TestDatabase`)는 그대로 embedded-postgres에 `V*.sql`을 번호 순으로 직접 적용한다. 같은 파일 · 같은 순서다.

## 대안
- **앱 기동 때 Flyway(Spring Boot 통합)**: 가장 흔하다. 대신 JDBC 드라이버가 들어오고, 서비스 9개가 기동마다 스키마 권한을 갖는다. 앱이 스키마를 올리지 않는다는 규칙과 어긋난다.
- **`psql` 스크립트를 자동화**: 이력 표와 checksum을 직접 만들게 된다. Flyway가 이미 하는 일이다.
- **배포 때 자동 적용**: 손이 덜 간다. 마이그레이션은 되돌리기 어렵고 홈서버 Postgres는 공유 인스턴스라, 적용 시점은 사람이 고른다. 필요해지면 `deploy.sh` 한 단계로 더하기 쉽다.

## 결과
- 새 마이그레이션은 파일을 더하고 `./dev migrate`(로컬) · `migrate.sh migrate`(홈서버)로 끝난다. database 목록은 `migrate.sh`의 `SERVICES`에 있다.
- 홈서버에는 한 번 `baseline`이 필요하다 (`infra/db/README.md`).
- docker가 있어야 적용할 수 있다. 홈서버 · 로컬 모두 이미 docker를 쓴다.
