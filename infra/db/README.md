# infra/db

서비스별 스키마 마이그레이션. **서비스는 스키마를 올리지 않는다.** 사람이 순서대로 적용한다.

## 적용 순서

1. DB·롤 생성 (admin superuser로 한 번):

   ```
   psql -h <host> -p 5432 -U "$DB_ADMIN_USER" -d <기존 database> \
        -v app_password="$DB_PASSWORD" -f infra/init-databases.sql
   ```

2. 서비스별 마이그레이션 (각 database에 **`trading_app`으로**. admin으로 적용하면 표 소유자가 admin이 되어 앱이 `permission denied`로 실패한다):

   ```
   psql -h <host> -p 5432 -U trading_app -d trading_user    -f infra/db/user/V1__init.sql
   psql -h <host> -p 5432 -U trading_app -d trading_account -f infra/db/account/V1__init.sql
   psql -h <host> -p 5432 -U trading_app -d trading_order   -f infra/db/order/V1__init.sql
   psql -h <host> -p 5432 -U trading_app -d trading_engine  -f infra/db/engine/V1__init.sql
   psql -h <host> -p 5432 -U trading_app -d trading_stock   -f infra/db/stock/V1__init.sql
   psql -h <host> -p 5432 -U trading_app -d trading_stock   -f infra/db/stock/V2__listing.sql
   psql -h <host> -p 5432 -U trading_app -d trading_stock   -f infra/db/stock/V3__listing_image.sql
   psql -h <host> -p 5432 -U trading_app -d trading_stock   -f infra/db/stock/V4__more_listings.sql
   psql -h <host> -p 5432 -U trading_app -d trading_stock   -f infra/db/stock/V5__tick_size_by_price_band.sql
   ```

## 규칙

- 적용된 `V*.sql`은 고치지 않는다. 바꾸려면 `V{N+1}__*.sql`을 더한다.
- 도메인 불변식은 DB 제약(PK · NOT NULL · CHECK · UNIQUE)으로 강제한다.
- 서비스에 JDBC 드라이버를 넣지 않는다 (`r2dbc-postgresql`만). 마이그레이션은 사람이 `psql`로 적용한다.

| database | 서비스 | 마이그레이션 |
|---|---|---|
| `trading_user` | user-service | `user/V*.sql` |
| `trading_account` | account-service | `account/V*.sql` |
| `trading_order` | order-service | `order/V*.sql` |
| `trading_engine` | engine-service | `engine/V*.sql` |
| `trading_stock` | stock-service | `stock/V*.sql` |

`bot-service`는 DB가 없다.
