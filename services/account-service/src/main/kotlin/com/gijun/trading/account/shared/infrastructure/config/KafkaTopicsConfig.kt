package com.gijun.trading.account.shared.infrastructure.config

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
                TradingTopics.USER_REGISTERED_V1,
                TradingTopics.LISTING_LISTED_V1,
                TradingTopics.ORDER_PLACED_V1,
                TradingTopics.TRADE_EXECUTED_V1,
                TradingTopics.ORDER_CANCELLED_V1,
            ),
        )
}
