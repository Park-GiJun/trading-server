package com.gijun.trading.shared.infrastructure.persistence.outbox

fun interface OutboxPublisher {
    suspend fun publish(row: OutboxRow)
}
