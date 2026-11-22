package com.gijun.trading.shared.infrastructure.persistence.outbox

import com.gijun.trading.shared.infrastructure.persistence.instant
import org.jetbrains.exposed.v1.core.Table

object OutboxTable : Table("outbox") {
    val id = long("id").databaseGenerated()
    val topic = varchar("topic", 128)
    val msgKey = varchar("msg_key", 128)
    val payload = text("payload")
    val createdAt = instant("created_at").databaseGenerated()
    val sentAt = instant("sent_at").nullable()

    override val primaryKey = PrimaryKey(id)
}
