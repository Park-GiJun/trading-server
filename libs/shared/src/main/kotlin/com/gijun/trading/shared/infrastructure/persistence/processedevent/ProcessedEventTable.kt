package com.gijun.trading.shared.infrastructure.persistence.processedevent

import com.gijun.trading.shared.infrastructure.persistence.instant
import org.jetbrains.exposed.v1.core.Table

object ProcessedEventTable : Table("processed_event") {
    val consumer = varchar("consumer", 128)
    val eventId = varchar("event_id", 64)
    val processedAt = instant("processed_at").databaseGenerated()

    override val primaryKey = PrimaryKey(consumer, eventId)
}
