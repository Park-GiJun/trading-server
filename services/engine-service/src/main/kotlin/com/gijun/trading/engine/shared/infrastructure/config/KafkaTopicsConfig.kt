package com.gijun.trading.engine.shared.infrastructure.config

import com.gijun.trading.contracts.TradingTopics
import com.gijun.trading.shared.infrastructure.kafka.RequiredTopics
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class KafkaTopicsConfig {
    @Bean
    fun requiredTopics(): RequiredTopics =
        RequiredTopics(
            TradingTopics.withDlt(
                TradingTopics.ORDER_SUBMITTED_V1,
                TradingTopics.CANCEL_REQUESTED_V1,
            ),
        )
}
