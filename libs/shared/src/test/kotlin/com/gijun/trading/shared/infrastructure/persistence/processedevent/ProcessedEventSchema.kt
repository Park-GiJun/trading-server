package com.gijun.trading.shared.infrastructure.persistence.processedevent

internal const val PROCESSED_EVENT_SCHEMA =
    "CREATE TABLE processed_event (" +
        "consumer VARCHAR(128) NOT NULL, " +
        "event_id VARCHAR(64) NOT NULL, " +
        "processed_at TIMESTAMPTZ NOT NULL DEFAULT now(), " +
        "PRIMARY KEY (consumer, event_id))"
