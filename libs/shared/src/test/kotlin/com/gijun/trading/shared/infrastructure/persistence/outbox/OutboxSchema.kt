package com.gijun.trading.shared.infrastructure.persistence.outbox

internal const val OUTBOX_SCHEMA =
    "CREATE TABLE outbox (" +
        "id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, " +
        "topic VARCHAR(128) NOT NULL, " +
        "msg_key VARCHAR(128) NOT NULL, " +
        "payload TEXT NOT NULL, " +
        "created_at TIMESTAMPTZ NOT NULL DEFAULT now(), " +
        "sent_at TIMESTAMPTZ)"
