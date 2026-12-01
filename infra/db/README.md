# infra/db

서비스별 스키마 마이그레이션. **서비스는 스키마를 올리지 않는다.** 앱 바깥의 Flyway 컨테이너(`flyway/flyway`)가 `infra/db/migrate.sh`로 적용한다 ([ADR-0015](../../docs/adr/0015-flyway-container-outside-apps.md)). 서비스에는 JDBC 드라이버가 들어가지 않는다 (`r2dbc-postgresql`만).

로컬은 저장소 루트의 `./dev up`이 DB 생성 · 마이그레이션 · 토픽까지 한 번에 한다. 아래는 홈서버(공유 `infra-postgres`) 기준이다.

## 적용 순서

1. DB·롤 생성 (admin superuser로 한 번):

   ```
   psql -h <host> -p 5432 -U "$DB_ADMIN_USER" -d <기존 database> \
        -v app_password="$DB_PASSWORD" -f infra/init-databases.sql
   ```

2. 마이그레이션 (다섯 database에 **`trading_app`으로**, 아직 적용하지 않은 `V*.sql`만 번호 순으로):

   ```
   bash infra/db/migrate.sh --env-file deploy/.env --network infra-net migrate          # 다섯 database 모두
   bash infra/db/migrate.sh --env-file deploy/.env --network infra-net migrate stock    # 하나만
   bash infra/db/migrate.sh --env-file deploy/.env --network infra-net info             # 이력 · 대기 중
   ```

   주소와 자격증명은 앱과 같은 env(`DB_USERNAME` · `DB_PASSWORD` · `USER_DB` … `STOCK_DB`, `host:port/database`)에서 읽는다. `--network`는 그 host에 닿는 docker 망이다. admin으로 적용하면 표 소유자가 admin이 되어 앱이 `permission denied`로 실패하므로 `DB_USERNAME`은 `trading_app`이어야 한다.

## Flyway 이전에 손으로 적용한 database (홈서버, 한 번만)

홈서버 database에는 `flyway_schema_history`가 없다. 그 상태로 `migrate`를 하면 Flyway가 `Found non-empty schema(s) … but no schema history table`로 멈춘다. 의도한 것이다. **`baselineOnMigrate`는 쓰지 않는다.** 켜면 기준 버전이 1로 잡혀 이미 있는 V2부터 다시 적용하려다 실패하거나, 버전을 잘못 잡으면 빠진 파일을 건너뛴다.

대신 database마다 **실제로 적용된 마지막 버전**을 확인해 한 번만 `baseline`으로 적는다. 그 버전까지는 적용된 것으로 기록되고, 다음 `migrate`부터 그 뒤 파일만 적용된다.

| database | 확인 (`trading_app`으로 `psql`) | 있으면 |
|---|---|---|
| `trading_user` | `\dt app_user` | 2 |
| `trading_account` | `\dt account` | 2 |
| `trading_order` | `\dt orders` | 2 |
| `trading_engine` | `\dt book_order` | 2 |
| `trading_stock` | `\dt quote` → 6. 없으면 `listing`에 `tick_size` 컬럼이 없으면 5, `count(*) = 50`이면 4, `image_path` 컬럼이 있으면 3 | 6 |

표가 없으면 그 database는 V1까지(`processed_event` · `outbox`)다.

```
bash infra/db/migrate.sh --env-file deploy/.env --network infra-net baseline user 2
bash infra/db/migrate.sh --env-file deploy/.env --network infra-net baseline stock 6
...
bash infra/db/migrate.sh --env-file deploy/.env --network infra-net migrate          # 남은 파일만 적용, 없으면 up to date
```

## 규칙

- 한 database 안에서는 번호 순으로 적용한다. database 사이에는 순서가 없다. 번호를 건너뛴 늦은 파일은 받지 않는다 (`outOfOrder=false`).
- 파일 하나는 한 트랜잭션으로 적용된다 (Flyway 기본). 중간에 실패하면 그 파일은 아무것도 남지 않는다. 운영 데이터가 있는 database는 적용 전에 `pg_dump`를 먼저 받는다.
- 적용된 `V*.sql`은 고치지 않는다. 바꾸려면 `V{N+1}__*.sql`을 더한다. 고치면 Flyway가 checksum 불일치로 멈춘다 (`validate`).
- 파일 이름은 `V{N}__{설명}.sql`이다. 테스트의 `TestDatabase.migrated(<svc>)`도 이 이름을 번호 순으로 읽는다.
- 도메인 불변식은 DB 제약(PK · NOT NULL · CHECK · UNIQUE)으로 강제한다.
- `clean`은 쓰지 않는다 (Flyway 기본값으로 막혀 있다). 로컬을 지우려면 `./dev reset`.

| database | 서비스 | 마이그레이션 |
|---|---|---|
| `trading_user` | user-service | `user/V*.sql` |
| `trading_account` | account-service | `account/V*.sql` |
| `trading_order` | order-service | `order/V*.sql` |
| `trading_engine` | engine-service | `engine/V*.sql` |
| `trading_stock` | stock-service | `stock/V*.sql` |

`bot-service`는 DB가 없다.
