-- 시세 · 1분 캔들 · 호가 스냅샷 (docs/design/F001-core-trading-loop.md §5.5). 소비는 M2 다.
-- 셋 다 엔진 이벤트로만 갱신한다. 첫 체결 · 첫 호가 변경 전에는 행이 없다.

-- last_trade_id 보다 오래된 체결은 무시한다. 당일 값은 trading_date(Asia/Seoul)가 바뀌면 새로 시작한다.
CREATE TABLE quote (
    symbol        VARCHAR(8)  NOT NULL,
    last_price    BIGINT      NOT NULL,
    last_trade_id VARCHAR(32) NOT NULL,
    day_open      BIGINT      NOT NULL,
    day_high      BIGINT      NOT NULL,
    day_low       BIGINT      NOT NULL,
    day_volume    BIGINT      NOT NULL,
    trading_date  DATE        NOT NULL,
    CONSTRAINT pk_quote PRIMARY KEY (symbol),
    CONSTRAINT fk_quote_listing FOREIGN KEY (symbol) REFERENCES listing (symbol),
    CONSTRAINT chk_quote_last_trade_id CHECK (last_trade_id ~ ('^' || symbol || '-[1-9][0-9]{0,18}$')),
    CONSTRAINT chk_quote_day_low CHECK (day_low > 0),
    CONSTRAINT chk_quote_day_range CHECK (
        day_low <= day_open AND day_open <= day_high
        AND day_low <= last_price AND last_price <= day_high
    ),
    CONSTRAINT chk_quote_day_volume CHECK (day_volume > 0)
);

CREATE TABLE candle_1m (
    symbol       VARCHAR(8)  NOT NULL,
    bucket_start TIMESTAMPTZ NOT NULL,
    open         BIGINT      NOT NULL,
    high         BIGINT      NOT NULL,
    low          BIGINT      NOT NULL,
    close        BIGINT      NOT NULL,
    volume       BIGINT      NOT NULL,
    CONSTRAINT pk_candle_1m PRIMARY KEY (symbol, bucket_start),
    CONSTRAINT fk_candle_1m_listing FOREIGN KEY (symbol) REFERENCES listing (symbol),
    CONSTRAINT chk_candle_1m_bucket_start CHECK (bucket_start = date_trunc('minute', bucket_start)),
    CONSTRAINT chk_candle_1m_low CHECK (low > 0),
    CONSTRAINT chk_candle_1m_range CHECK (low <= open AND open <= high AND low <= close AND close <= high),
    CONSTRAINT chk_candle_1m_volume CHECK (volume > 0)
);

-- 매수 · 매도 상위 10호가. 한 줄은 {"price": 원, "quantity": 주}. 더 큰 sequence 만 덮어쓴다.
CREATE TABLE book_snapshot (
    symbol   VARCHAR(8) NOT NULL,
    sequence BIGINT     NOT NULL,
    bids     JSONB      NOT NULL,
    asks     JSONB      NOT NULL,
    CONSTRAINT pk_book_snapshot PRIMARY KEY (symbol),
    CONSTRAINT fk_book_snapshot_listing FOREIGN KEY (symbol) REFERENCES listing (symbol),
    CONSTRAINT chk_book_snapshot_sequence CHECK (sequence >= 1),
    CONSTRAINT chk_book_snapshot_bids CHECK (jsonb_typeof(bids) = 'array' AND jsonb_array_length(bids) <= 10),
    CONSTRAINT chk_book_snapshot_asks CHECK (jsonb_typeof(asks) = 'array' AND jsonb_array_length(asks) <= 10)
);
