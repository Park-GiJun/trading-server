package com.gijun.trading.shared.infrastructure.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("trading.db")
data class TradingDbProperties(
    val url: String,
    val username: String,
    val password: String,
    val poolSize: Int = 10,
) {
    init {
        require(url.startsWith("r2dbc:postgresql://")) { "trading.db.url 은 r2dbc:postgresql:// 로 시작해야 한다 (JDBC 금지, ADR-0006)" }
        require(poolSize > 0) { "trading.db.pool-size 는 1 이상이어야 한다: $poolSize" }
    }
}
