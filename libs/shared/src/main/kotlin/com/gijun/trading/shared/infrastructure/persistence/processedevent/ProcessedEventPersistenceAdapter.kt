package com.gijun.trading.shared.infrastructure.persistence.processedevent

import com.gijun.trading.shared.application.port.outbound.ProcessedEventPersistencePort
import org.jetbrains.exposed.v1.r2dbc.insertIgnore

class ProcessedEventPersistenceAdapter : ProcessedEventPersistencePort {
    override suspend fun markProcessed(
        consumer: String,
        eventId: String,
    ): Boolean {
        require(consumer.isNotBlank()) { "consumer 는 비어 있을 수 없다" }
        require(eventId.isNotBlank()) { "eventId 는 비어 있을 수 없다: consumer=$consumer" }
        return ProcessedEventTable
            .insertIgnore {
                it[ProcessedEventTable.consumer] = consumer
                it[ProcessedEventTable.eventId] = eventId
            }.insertedCount > 0
    }
}
