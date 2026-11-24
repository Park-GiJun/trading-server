package com.gijun.trading.shared.application.port.outbound

interface ProcessedEventPersistencePort {
    suspend fun markProcessed(
        consumer: String,
        eventId: String,
    ): Boolean
}
