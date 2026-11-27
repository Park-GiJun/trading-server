package com.gijun.trading.shared.infrastructure.kafka

import com.gijun.trading.contracts.TradingTopics
import io.r2dbc.spi.R2dbcNonTransientResourceException
import io.r2dbc.spi.R2dbcTransientException
import java.net.ConnectException
import java.util.concurrent.TimeoutException
import org.apache.kafka.clients.consumer.ConsumerRecord
import org.apache.kafka.common.TopicPartition

object KafkaRecordFailures {
    private val infrastructureTypes =
        listOf(
            InfrastructureUnavailableException::class.java,
            R2dbcTransientException::class.java,
            R2dbcNonTransientResourceException::class.java,
            ConnectException::class.java,
            TimeoutException::class.java,
        )

    fun deadLetterOf(record: ConsumerRecord<*, *>): TopicPartition = TopicPartition(TradingTopics.dltOf(record.topic()), record.partition())

    fun isInfrastructure(exception: Throwable): Boolean =
        generateSequence(exception) { current -> current.cause.takeIf { it !== current } }
            .any { failure -> infrastructureTypes.any { it.isInstance(failure) } }
}
