-- 베이스라인: 멱등 소비 기록과 outbox. 도메인 표는 각 마일스톤에서 더한다.

CREATE TABLE processed_event (
    consumer     VARCHAR(128) NOT NULL,
    event_id     VARCHAR(64)  NOT NULL,
    processed_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    PRIMARY KEY (consumer, event_id)
);

CREATE TABLE outbox (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    topic      VARCHAR(128) NOT NULL,
    msg_key    VARCHAR(128) NOT NULL,
    payload    TEXT         NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    sent_at    TIMESTAMPTZ
);

CREATE INDEX idx_outbox_unsent ON outbox (id) WHERE sent_at IS NULL;
