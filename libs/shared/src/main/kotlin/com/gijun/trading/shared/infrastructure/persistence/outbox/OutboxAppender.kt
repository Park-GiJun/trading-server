package com.gijun.trading.shared.infrastructure.persistence.outbox

import org.jetbrains.exposed.v1.r2dbc.insert

class OutboxAppender {
    suspend fun append(
        topic: String,
        key: String,
        payload: String,
    ) {
        require(topic.isNotBlank()) { "outbox 의 topic 은 비어 있을 수 없다" }
        require(key.isNotBlank()) { "outbox 의 key 는 비어 있을 수 없다: topic=$topic" }
        OutboxTable.insert {
            it[OutboxTable.topic] = topic
            it[msgKey] = key
            it[OutboxTable.payload] = payload
        }
    }
}
