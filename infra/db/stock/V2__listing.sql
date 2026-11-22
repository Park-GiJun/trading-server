-- M1-03: 종목 마스터와 시드 종목 (docs/design/F001-core-trading-loop.md §2 · §5.5 · §8.1).
-- 시드는 REGISTERED 로만 넣는다. LISTED 전이와 stock.listing.listed.v1 발행은 stock-service 가 한다.

CREATE TABLE listing (
    symbol          VARCHAR(8)   NOT NULL,
    name            VARCHAR(100) NOT NULL,
    tick_size       BIGINT       NOT NULL,
    reference_price BIGINT       NOT NULL,
    status          VARCHAR(16)  NOT NULL,
    listed_at       TIMESTAMPTZ,
    CONSTRAINT pk_listing PRIMARY KEY (symbol),
    CONSTRAINT chk_listing_symbol CHECK (symbol ~ '^[A-Z0-9]{2,8}$'),
    CONSTRAINT chk_listing_name CHECK (btrim(name) <> ''),
    CONSTRAINT chk_listing_tick_size CHECK (tick_size > 0),
    CONSTRAINT chk_listing_reference_price CHECK (reference_price > 0 AND reference_price % tick_size = 0),
    CONSTRAINT chk_listing_status CHECK (status IN ('REGISTERED', 'LISTED', 'DELISTED')),
    CONSTRAINT chk_listing_listed_at CHECK ((status = 'REGISTERED') = (listed_at IS NULL))
);

-- 가상 종목 10개. 실제 회사 · 실제 종목 코드가 아니다.
INSERT INTO listing (symbol, name, tick_size, reference_price, status) VALUES
    ('WHAL', '구름고래해운',   10,   2340, 'REGISTERED'),
    ('DLPN', '돌고래건설',     10,   4870, 'REGISTERED'),
    ('STAR', '별사탕식품',     10,   8910, 'REGISTERED'),
    ('GLOW', '반딧불에너지',   50,  15600, 'REGISTERED'),
    ('CTTN', '솜사탕바이오',   50,  28450, 'REGISTERED'),
    ('GLXY', '은하수통신',     50,  41250, 'REGISTERED'),
    ('MOON', '달토끼전자',    100,  72300, 'REGISTERED'),
    ('RAIN', '무지개화학',    100,  96800, 'REGISTERED'),
    ('BOLT', '번개모빌리티',  100, 184500, 'REGISTERED'),
    ('DKBI', '도깨비소프트',  100, 312000, 'REGISTERED');
