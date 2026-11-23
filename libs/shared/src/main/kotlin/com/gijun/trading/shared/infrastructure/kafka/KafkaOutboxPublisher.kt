package com.gijun.trading.shared.infrastructure.kafka

import com.gijun.trading.shared.infrastructure.persistence.outbox.OutboxPublisher
import com.gijun.trading.shared.infrastructure.persistence.outbox.OutboxRow
import kotlinx.coroutines.future.await
import org.springframework.kafka.core.KafkaOperations

class KafkaOutboxPublisher(
    private val kafka: KafkaOperations<String, String>,
) : OutboxPublisher {
    override suspend fun publish(row: OutboxRow) {
        kafka.send(row.topic, row.key, row.payload).await()
    }
}
