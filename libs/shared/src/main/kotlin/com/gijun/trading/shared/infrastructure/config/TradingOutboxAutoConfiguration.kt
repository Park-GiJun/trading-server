package com.gijun.trading.shared.infrastructure.config

import com.gijun.trading.shared.application.port.outbound.TransactionPort
import com.gijun.trading.shared.infrastructure.kafka.KafkaOutboxPublisher
import com.gijun.trading.shared.infrastructure.metrics.MeteredOutboxPublisher
import com.gijun.trading.shared.infrastructure.persistence.outbox.OutboxPublisher
import com.gijun.trading.shared.infrastructure.persistence.outbox.OutboxQueue
import com.gijun.trading.shared.infrastructure.persistence.outbox.OutboxRelay
import com.gijun.trading.shared.infrastructure.persistence.outbox.OutboxRelayRunner
import io.micrometer.core.instrument.binder.MeterBinder
import java.time.Clock
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.kafka.core.KafkaOperations

@AutoConfiguration(after = [TradingPersistenceAutoConfiguration::class, KafkaAutoConfiguration::class])
@ConditionalOnClass(KafkaOperations::class)
@ConditionalOnBean(TransactionPort::class, KafkaOperations::class)
@EnableConfigurationProperties(OutboxProperties::class)
class TradingOutboxAutoConfiguration {
    @Bean
    @ConditionalOnMissingBean
    fun tradingClock(): Clock = Clock.systemUTC()

    @Bean
    fun outboxQueue(): OutboxQueue = OutboxQueue()

    @Bean
    @ConditionalOnMissingBean(OutboxPublisher::class)
    fun outboxPublisher(kafka: KafkaOperations<String, String>): OutboxPublisher = KafkaOutboxPublisher(kafka)

    @Bean
    fun outboxRelay(
        transactions: TransactionPort,
        queue: OutboxQueue,
        publisher: OutboxPublisher,
        clock: Clock,
        properties: OutboxProperties,
    ): OutboxRelay = OutboxRelay(transactions, queue, publisher, clock, properties.batchSize)

    @Bean
    fun outboxRelayRunner(
        relay: OutboxRelay,
        properties: OutboxProperties,
    ): OutboxRelayRunner = OutboxRelayRunner(relay::relayOnce, properties.pollInterval)

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(MeterBinder::class)
    class OutboxMetrics {
        @Bean
        fun meteredOutboxPublisher(
            kafka: KafkaOperations<String, String>,
            clock: Clock,
        ): MeteredOutboxPublisher = MeteredOutboxPublisher(KafkaOutboxPublisher(kafka), clock)
    }
}
