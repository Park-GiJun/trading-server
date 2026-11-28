package com.gijun.trading.shared.infrastructure.persistence.outbox

import java.time.Instant

data class OutboxRow(
    val id: OutboxId,
    val topic: String,
    val key: String,
    val payload: String,
    val createdAt: Instant,
)
