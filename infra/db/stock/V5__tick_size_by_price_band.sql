-- 호가 단위는 종목이 아니라 가격대가 정한다 (docs/adr/0010-tick-size-by-price-band.md, F001 §2).
-- 새 stock-service 를 먼저 배포한 뒤 적용한다. 옛 코드는 tick_size 를 읽는다.

ALTER TABLE listing
    DROP CONSTRAINT chk_listing_reference_price,
    DROP CONSTRAINT chk_listing_tick_size,
    DROP COLUMN tick_size,
    ADD CONSTRAINT chk_listing_reference_price CHECK (
        reference_price > 0
        AND reference_price % CASE
            WHEN reference_price < 2000 THEN 1
            WHEN reference_price < 5000 THEN 5
            WHEN reference_price < 20000 THEN 10
            WHEN reference_price < 50000 THEN 50
            WHEN reference_price < 200000 THEN 100
            WHEN reference_price < 500000 THEN 500
            ELSE 1000
        END = 0
    );
