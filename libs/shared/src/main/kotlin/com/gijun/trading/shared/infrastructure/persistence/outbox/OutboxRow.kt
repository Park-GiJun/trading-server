package com.gijun.trading.shared.infrastructure.persistence.outbox

data class OutboxRow(
    val id: OutboxId,
    val topic: String,
    val key: String,
    val payload: String,
)
