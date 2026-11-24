-- 주문 · 주문 전이 기록 · 종목 사본 (docs/design/F001-core-trading-loop.md §5.3 · §8.2 · §8.3 · §9).
-- 종료는 상태가 아니라 수량으로 판단한다: filled + cancelled = quantity 일 때만 FILLED · CANCELLED 다.
-- M1 은 지정가(LIMIT)뿐이라 price 는 NOT NULL 이다. 시장가(M3)를 넣을 때 다시 정한다.

CREATE TABLE orders (
    order_id           VARCHAR(36) NOT NULL,
    user_id            VARCHAR(36) NOT NULL,
    idempotency_key    VARCHAR(64) NOT NULL,
    symbol             VARCHAR(8)  NOT NULL,
    side               VARCHAR(8)  NOT NULL,
    type               VARCHAR(8)  NOT NULL,
    price              BIGINT      NOT NULL,
    quantity           BIGINT      NOT NULL,
    filled_quantity    BIGINT      NOT NULL,
    cancelled_quantity BIGINT      NOT NULL,
    status             VARCHAR(24) NOT NULL,
    reject_reason      VARCHAR(32),
    created_at         TIMESTAMPTZ NOT NULL,
    updated_at         TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_orders PRIMARY KEY (order_id),
    CONSTRAINT uq_orders_idempotency_key UNIQUE (user_id, idempotency_key),
    CONSTRAINT chk_orders_order_id CHECK (order_id ~ '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'),
    CONSTRAINT chk_orders_user_id CHECK (btrim(user_id) <> ''),
    CONSTRAINT chk_orders_idempotency_key CHECK (btrim(idempotency_key) <> ''),
    CONSTRAINT chk_orders_symbol CHECK (symbol ~ '^[A-Z0-9]{2,8}$'),
    CONSTRAINT chk_orders_side CHECK (side IN ('BUY', 'SELL')),
    CONSTRAINT chk_orders_type CHECK (type IN ('LIMIT', 'MARKET')),
    CONSTRAINT chk_orders_price CHECK (price > 0),
    CONSTRAINT chk_orders_quantity CHECK (quantity > 0),
    CONSTRAINT chk_orders_filled_quantity CHECK (filled_quantity >= 0),
    CONSTRAINT chk_orders_cancelled_quantity CHECK (cancelled_quantity >= 0),
    CONSTRAINT chk_orders_quantity_sum CHECK (filled_quantity + cancelled_quantity <= quantity),
    CONSTRAINT chk_orders_status CHECK (
        CASE status
            WHEN 'PENDING' THEN filled_quantity = 0 AND cancelled_quantity = 0
            WHEN 'REJECTED' THEN filled_quantity = 0 AND cancelled_quantity = 0
            WHEN 'OPEN' THEN filled_quantity = 0 AND cancelled_quantity = 0
            WHEN 'PARTIALLY_FILLED' THEN filled_quantity > 0 AND filled_quantity < quantity AND cancelled_quantity = 0
            WHEN 'FILLED' THEN filled_quantity = quantity
            WHEN 'CANCEL_REQUESTED' THEN filled_quantity + cancelled_quantity < quantity
            WHEN 'CANCELLED' THEN filled_quantity + cancelled_quantity = quantity AND cancelled_quantity > 0
            ELSE FALSE
        END
    ),
    CONSTRAINT chk_orders_reject_reason CHECK (
        (status = 'REJECTED') = (reject_reason IS NOT NULL)
        AND (reject_reason IS NULL OR reject_reason IN ('INSUFFICIENT_CASH', 'INSUFFICIENT_QUANTITY', 'ACCOUNT_NOT_OPENED'))
    ),
    CONSTRAINT chk_orders_updated_at CHECK (updated_at >= created_at)
);

-- 내 주문 목록(GET /api/orders)의 최신순 조회용.
CREATE INDEX idx_orders_user_created ON orders (user_id, created_at DESC, order_id);

-- append-only 상태 전이 로그. seq 는 주문마다 1부터 증가한다.
-- ref_id: TRADE_EXECUTED 는 trade_id, 나머지는 order_id. UNIQUE 가 같은 이벤트의 재처리를 막는다.
CREATE TABLE order_event (
    order_id    VARCHAR(36) NOT NULL,
    seq         BIGINT      NOT NULL,
    event_type  VARCHAR(24) NOT NULL,
    ref_id      VARCHAR(64) NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_order_event PRIMARY KEY (order_id, seq),
    CONSTRAINT fk_order_event_orders FOREIGN KEY (order_id) REFERENCES orders (order_id),
    CONSTRAINT uq_order_event_ref UNIQUE (order_id, event_type, ref_id),
    CONSTRAINT chk_order_event_seq CHECK (seq >= 1),
    CONSTRAINT chk_order_event_type CHECK (
        event_type IN ('PLACED', 'HOLD_PLACED', 'HOLD_REJECTED', 'TRADE_EXECUTED', 'CANCEL_REQUESTED', 'ORDER_CANCELLED')
    ),
    CONSTRAINT chk_order_event_ref_id CHECK (
        CASE event_type WHEN 'TRADE_EXECUTED' THEN ref_id ~ '^[A-Z0-9]{2,8}-[1-9][0-9]{0,18}$' ELSE ref_id = order_id END
    )
);

-- stock.listing.listed.v1 로 받은 사본. 주문을 받을 때 상장 여부만 본다.
CREATE TABLE listing_copy (
    symbol VARCHAR(8)  NOT NULL,
    status VARCHAR(16) NOT NULL,
    CONSTRAINT pk_listing_copy PRIMARY KEY (symbol),
    CONSTRAINT chk_listing_copy_symbol CHECK (symbol ~ '^[A-Z0-9]{2,8}$'),
    CONSTRAINT chk_listing_copy_status CHECK (status IN ('LISTED', 'DELISTED'))
);
