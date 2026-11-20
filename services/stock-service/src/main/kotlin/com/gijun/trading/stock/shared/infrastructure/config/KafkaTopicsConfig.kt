package com.gijun.trading.stock.shared.infrastructure.config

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
                TradingTopics.TRADE_EXECUTED_V1,
                TradingTopics.BOOK_CHANGED_V1,
            ),
        )
}
