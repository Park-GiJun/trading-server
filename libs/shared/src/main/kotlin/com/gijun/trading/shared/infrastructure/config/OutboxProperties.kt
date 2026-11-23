package com.gijun.trading.shared.infrastructure.config

import java.time.Duration
import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("trading.outbox")
data class OutboxProperties(
    val pollInterval: Duration,
    val batchSize: Int,
) {
    init {
        require(!pollInterval.isNegative && !pollInterval.isZero) { "trading.outbox.poll-interval 은 0보다 커야 한다: $pollInterval" }
        require(batchSize in 1..MAX_BATCH_SIZE) { "trading.outbox.batch-size 는 1 이상 $MAX_BATCH_SIZE 이하여야 한다: $batchSize" }
    }

    private companion object {
        const val MAX_BATCH_SIZE = 1_000
    }
}
