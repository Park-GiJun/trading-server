-- 계좌 · 보유 종목 · 대금 묶기 · 종목 사본 · 원장 (docs/design/F001-core-trading-loop.md §5.2 · §8.1 · §8.2 · §9).
-- 잔고는 음수가 되지 않는다. 조건부 UPDATE 가 놓친 경우를 CHECK 가 막는다.

CREATE TABLE account (
    user_id        VARCHAR(36) NOT NULL,
    available_cash BIGINT      NOT NULL,
    reserved_cash  BIGINT      NOT NULL,
    opened_at      TIMESTAMPTZ NOT NULL,
    version        BIGINT      NOT NULL,
    CONSTRAINT pk_account PRIMARY KEY (user_id),
    CONSTRAINT chk_account_user_id CHECK (btrim(user_id) <> ''),
    CONSTRAINT chk_account_available_cash CHECK (available_cash >= 0),
    CONSTRAINT chk_account_reserved_cash CHECK (reserved_cash >= 0),
    CONSTRAINT chk_account_version CHECK (version >= 0)
);

-- 수량 합이 0이면 매입 원가도 0이다. 평균 단가는 저장하지 않는다 (cost_basis / 수량 합, 내림).
CREATE TABLE holding (
    user_id            VARCHAR(36) NOT NULL,
    symbol             VARCHAR(8)  NOT NULL,
    available_quantity BIGINT      NOT NULL,
    reserved_quantity  BIGINT      NOT NULL,
    cost_basis         BIGINT      NOT NULL,
    CONSTRAINT pk_holding PRIMARY KEY (user_id, symbol),
    CONSTRAINT fk_holding_account FOREIGN KEY (user_id) REFERENCES account (user_id),
    CONSTRAINT chk_holding_symbol CHECK (symbol ~ '^[A-Z0-9]{2,8}$'),
    CONSTRAINT chk_holding_available_quantity CHECK (available_quantity >= 0),
    CONSTRAINT chk_holding_reserved_quantity CHECK (reserved_quantity >= 0),
    CONSTRAINT chk_holding_cost_basis CHECK (cost_basis >= 0),
    CONSTRAINT chk_holding_empty_cost_basis CHECK (available_quantity + reserved_quantity > 0 OR cost_basis = 0)
);

-- 주문 하나에 묶인 현금(매수) 또는 주식(매도).
-- remaining_quantity 가 0이 될 때만 HELD 를 떠나고, 끝 상태는 취소분이 있으면 RELEASED, 없으면 SETTLED 다.
-- 매수의 held_amount 는 늘 limit_price * remaining_quantity 이고 매도는 0이다.
CREATE TABLE order_hold (
    order_id           VARCHAR(36) NOT NULL,
    user_id            VARCHAR(36) NOT NULL,
    symbol             VARCHAR(8)  NOT NULL,
    side               VARCHAR(8)  NOT NULL,
    limit_price        BIGINT      NOT NULL,
    held_quantity      BIGINT      NOT NULL,
    remaining_quantity BIGINT      NOT NULL,
    cancelled_quantity BIGINT      NOT NULL,
    held_amount        BIGINT      NOT NULL,
    status             VARCHAR(16) NOT NULL,
    CONSTRAINT pk_order_hold PRIMARY KEY (order_id),
    CONSTRAINT fk_order_hold_account FOREIGN KEY (user_id) REFERENCES account (user_id),
    CONSTRAINT chk_order_hold_order_id CHECK (order_id ~ '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'),
    CONSTRAINT chk_order_hold_symbol CHECK (symbol ~ '^[A-Z0-9]{2,8}$'),
    CONSTRAINT chk_order_hold_side CHECK (side IN ('BUY', 'SELL')),
    CONSTRAINT chk_order_hold_limit_price CHECK (limit_price > 0),
    CONSTRAINT chk_order_hold_held_quantity CHECK (held_quantity > 0),
    CONSTRAINT chk_order_hold_remaining_quantity CHECK (remaining_quantity >= 0),
    CONSTRAINT chk_order_hold_cancelled_quantity CHECK (cancelled_quantity >= 0),
    CONSTRAINT chk_order_hold_quantity_sum CHECK (remaining_quantity + cancelled_quantity <= held_quantity),
    CONSTRAINT chk_order_hold_held_amount CHECK (
        held_amount = CASE side WHEN 'BUY' THEN limit_price * remaining_quantity ELSE 0 END
    ),
    CONSTRAINT chk_order_hold_status CHECK (
        status = CASE
            WHEN remaining_quantity > 0 THEN 'HELD'
            WHEN cancelled_quantity > 0 THEN 'RELEASED'
            ELSE 'SETTLED'
        END
    )
);

CREATE INDEX idx_order_hold_user ON order_hold (user_id);

-- stock.listing.listed.v1 로 받은 사본. 시작 주식 지급에만 쓴다.
CREATE TABLE listing_copy (
    symbol          VARCHAR(8)  NOT NULL,
    reference_price BIGINT      NOT NULL,
    listed_at       TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_listing_copy PRIMARY KEY (symbol),
    CONSTRAINT chk_listing_copy_symbol CHECK (symbol ~ '^[A-Z0-9]{2,8}$'),
    CONSTRAINT chk_listing_copy_reference_price CHECK (reference_price > 0)
);

-- append-only 원장. seq 는 계좌마다 1부터 증가한다.
-- cash_delta · quantity_delta 는 총량(가능 + 묶임)의 변화다. 가능과 묶임 사이를 옮기는 HOLD · RELEASE 는 0이다.
-- ref_id: GRANT 현금 줄은 user_id, GRANT 주식 줄은 symbol, HOLD · RELEASE 는 order_id, BUY · SELL 은 trade_id.
CREATE TABLE account_event (
    user_id        VARCHAR(36) NOT NULL,
    seq            BIGINT      NOT NULL,
    event_type     VARCHAR(16) NOT NULL,
    cash_delta     BIGINT      NOT NULL,
    symbol         VARCHAR(8),
    quantity_delta BIGINT      NOT NULL,
    ref_id         VARCHAR(64) NOT NULL,
    occurred_at    TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_account_event PRIMARY KEY (user_id, seq),
    CONSTRAINT fk_account_event_account FOREIGN KEY (user_id) REFERENCES account (user_id),
    CONSTRAINT uq_account_event_ref UNIQUE (event_type, ref_id, user_id),
    CONSTRAINT chk_account_event_seq CHECK (seq >= 1),
    CONSTRAINT chk_account_event_symbol CHECK (symbol IS NULL OR symbol ~ '^[A-Z0-9]{2,8}$'),
    CONSTRAINT chk_account_event_ref_id CHECK (btrim(ref_id) <> ''),
    CONSTRAINT chk_account_event_delta CHECK (
        CASE event_type
            WHEN 'GRANT' THEN (symbol IS NULL AND cash_delta > 0 AND quantity_delta = 0)
                           OR (symbol IS NOT NULL AND cash_delta = 0 AND quantity_delta > 0)
            WHEN 'HOLD' THEN symbol IS NOT NULL AND cash_delta = 0 AND quantity_delta = 0
            WHEN 'RELEASE' THEN symbol IS NOT NULL AND cash_delta = 0 AND quantity_delta = 0
            WHEN 'BUY' THEN symbol IS NOT NULL AND cash_delta < 0 AND quantity_delta > 0
            WHEN 'SELL' THEN symbol IS NOT NULL AND cash_delta > 0 AND quantity_delta < 0
            ELSE FALSE
        END
    )
);
