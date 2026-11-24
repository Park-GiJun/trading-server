-- 호가 주문 · 체결 · 엔진 시퀀스 · 먼저 온 취소
-- (docs/design/F001-core-trading-loop.md §5.4 · §8.2 · §8.3, docs/adr/0005-matching-engine-state.md).
-- 엔진에 도착한 주문은 모두 book_order 에 한 행을 남긴다. 메모리 호가창은 OPEN 행과 같다.

CREATE TABLE symbol_sequence (
    symbol        VARCHAR(8) NOT NULL,
    last_sequence BIGINT     NOT NULL,
    CONSTRAINT pk_symbol_sequence PRIMARY KEY (symbol),
    CONSTRAINT chk_symbol_sequence_symbol CHECK (symbol ~ '^[A-Z0-9]{2,8}$'),
    CONSTRAINT chk_symbol_sequence_last_sequence CHECK (last_sequence >= 1)
);

-- remaining > 0 이면 OPEN 이다. 취소는 남은 수량 전부를 cancelled_quantity 로 옮긴다.
-- 체결 수량 = quantity - remaining_quantity - cancelled_quantity.
CREATE TABLE book_order (
    order_id           VARCHAR(36) NOT NULL,
    symbol             VARCHAR(8)  NOT NULL,
    user_id            VARCHAR(36) NOT NULL,
    side               VARCHAR(8)  NOT NULL,
    price              BIGINT      NOT NULL,
    quantity           BIGINT      NOT NULL,
    remaining_quantity BIGINT      NOT NULL,
    cancelled_quantity BIGINT      NOT NULL,
    sequence           BIGINT      NOT NULL,
    status             VARCHAR(16) NOT NULL,
    CONSTRAINT pk_book_order PRIMARY KEY (order_id),
    CONSTRAINT uq_book_order_sequence UNIQUE (symbol, sequence),
    CONSTRAINT chk_book_order_order_id CHECK (order_id ~ '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'),
    CONSTRAINT chk_book_order_symbol CHECK (symbol ~ '^[A-Z0-9]{2,8}$'),
    CONSTRAINT chk_book_order_user_id CHECK (btrim(user_id) <> ''),
    CONSTRAINT chk_book_order_side CHECK (side IN ('BUY', 'SELL')),
    CONSTRAINT chk_book_order_price CHECK (price > 0),
    CONSTRAINT chk_book_order_quantity CHECK (quantity > 0),
    CONSTRAINT chk_book_order_remaining_quantity CHECK (remaining_quantity >= 0),
    CONSTRAINT chk_book_order_cancelled_quantity CHECK (cancelled_quantity >= 0),
    CONSTRAINT chk_book_order_quantity_sum CHECK (remaining_quantity + cancelled_quantity <= quantity),
    CONSTRAINT chk_book_order_sequence CHECK (sequence >= 1),
    CONSTRAINT chk_book_order_status CHECK (
        status = CASE
            WHEN remaining_quantity > 0 THEN 'OPEN'
            WHEN cancelled_quantity > 0 THEN 'CANCELLED'
            ELSE 'FILLED'
        END
        AND (remaining_quantity = 0 OR cancelled_quantity = 0)
    )
);

-- 기동 때와 트랜잭션 실패 때 호가창을 다시 만드는 조회용 (종목마다 OPEN 행을 sequence 순으로).
CREATE INDEX idx_book_order_open ON book_order (symbol, sequence) WHERE status = 'OPEN';

-- append-only. trade_id 는 <symbol>-<sequence> 다.
CREATE TABLE trade (
    trade_id       VARCHAR(32) NOT NULL,
    symbol         VARCHAR(8)  NOT NULL,
    sequence       BIGINT      NOT NULL,
    price          BIGINT      NOT NULL,
    quantity       BIGINT      NOT NULL,
    buy_order_id   VARCHAR(36) NOT NULL,
    sell_order_id  VARCHAR(36) NOT NULL,
    buyer_user_id  VARCHAR(36) NOT NULL,
    seller_user_id VARCHAR(36) NOT NULL,
    maker_side     VARCHAR(8)  NOT NULL,
    executed_at    TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_trade PRIMARY KEY (trade_id),
    CONSTRAINT uq_trade_sequence UNIQUE (symbol, sequence),
    CONSTRAINT fk_trade_buy_order FOREIGN KEY (buy_order_id) REFERENCES book_order (order_id),
    CONSTRAINT fk_trade_sell_order FOREIGN KEY (sell_order_id) REFERENCES book_order (order_id),
    CONSTRAINT chk_trade_trade_id CHECK (trade_id = symbol || '-' || sequence),
    CONSTRAINT chk_trade_symbol CHECK (symbol ~ '^[A-Z0-9]{2,8}$'),
    CONSTRAINT chk_trade_sequence CHECK (sequence >= 1),
    CONSTRAINT chk_trade_price CHECK (price > 0),
    CONSTRAINT chk_trade_quantity CHECK (quantity > 0),
    CONSTRAINT chk_trade_orders CHECK (buy_order_id <> sell_order_id),
    CONSTRAINT chk_trade_maker_side CHECK (maker_side IN ('BUY', 'SELL'))
);

-- 주문보다 먼저 도착한 취소 요청. 그 주문이 오면 호가창에 올리지 않고 곧바로 취소한다.
CREATE TABLE cancel_request (
    order_id     VARCHAR(36) NOT NULL,
    symbol       VARCHAR(8)  NOT NULL,
    requested_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_cancel_request PRIMARY KEY (order_id),
    CONSTRAINT chk_cancel_request_order_id CHECK (order_id ~ '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'),
    CONSTRAINT chk_cancel_request_symbol CHECK (symbol ~ '^[A-Z0-9]{2,8}$')
);
